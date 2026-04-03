package com.keybindmanager.profile;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.keybindmanager.backup.BackupManager;
import com.keybindmanager.compat.VersionAdapter;
import com.keybindmanager.profile.json.ProfileConditionsJson;
import com.keybindmanager.profile.json.ProfileDocumentV2;
import com.keybindmanager.profile.json.ProfileJson;

import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Profile CRUD, active profile id, and default templates.
 */
public final class ProfileManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path profilesDir;
	private final BackupManager backupManager;
	private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

	private volatile String activeProfileId = "default";

	public ProfileManager(Path profilesDir, BackupManager backupManager) {
		this.profilesDir = profilesDir;
		this.backupManager = backupManager;
	}

	public Path profilesDir() {
		return profilesDir;
	}

	/**
	 * Creates built-in profile templates if missing: Default, PvP, Building.
	 */
	public void ensureDefaultProfiles() throws Exception {
		lock.writeLock().lock();
		try {
			Files.createDirectories(profilesDir);
			writeIfMissing("default.json", template("default", "Default", 10));
			writeIfMissing("pvp.json", template("pvp", "PvP", 20));
			writeIfMissing("building.json", template("building", "Building", 5));
		} finally {
			lock.writeLock().unlock();
		}
	}

	private static ProfileDocumentV2 template(String id, String name, int priority) {
		ProfileDocumentV2 doc = new ProfileDocumentV2();
		doc.version = "2.0";
		doc.minecraft_version = VersionAdapter.getMinecraftVersionName();
		ProfileJson p = new ProfileJson();
		p.id = id;
		p.name = name;
		p.priority = priority;
		p.conditions = new ProfileConditionsJson();
		doc.profiles.add(p);
		return doc;
	}

	private void writeIfMissing(String file, ProfileDocumentV2 doc) throws Exception {
		Path path = profilesDir.resolve(file);
		if (Files.exists(path)) return;
		try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
			GSON.toJson(doc, w);
		}
	}

	/**
	 * @return active profile id
	 */
	public String getActiveProfileId() {
		return activeProfileId;
	}

	/**
	 * Sets the active profile id (in-memory).
	 *
	 * @param id profile id
	 */
	public void setActiveProfileId(String id) {
		this.activeProfileId = id != null ? id : "default";
	}

	public Optional<Path> findProfilePath(String id) {
		if (id == null) return Optional.empty();
		Path p = profilesDir.resolve(id + ".json");
		if (Files.exists(p)) return Optional.of(p);
		return Optional.empty();
	}

	public BackupManager backupManager() {
		return backupManager;
	}
}
