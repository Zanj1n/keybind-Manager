package com.keybindmanager.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.keybindmanager.KeybindManagerMod;
import com.keybindmanager.core.KeybindManager;
import com.keybindmanager.profile.ProfileManager;
import com.keybindmanager.profile.json.ProfileDocumentV2;
import com.keybindmanager.sharing.ShareCodeGenerator;

import java.io.StringWriter;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Default {@link KeybindAPI} implementation.
 */
public final class KeybindAPIImpl implements KeybindAPI {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static KeybindAPIImpl instance;

	private final KeybindManager keybindManager;
	private final ProfileManager profileManager;

	private KeybindAPIImpl(KeybindManager keybindManager, ProfileManager profileManager) {
		this.keybindManager = keybindManager;
		this.profileManager = profileManager;
	}

	public static void init(KeybindManager km, ProfileManager pm) {
		instance = new KeybindAPIImpl(km, pm);
	}

	public static KeybindAPI instance() {
		return instance;
	}

	@Override
	public String getModId() {
		return KeybindManagerMod.MODID;
	}

	@Override
	public String getActiveProfileId() {
		return profileManager.getActiveProfileId();
	}

	@Override
	public void importProfileV2(Path path, String profileId, boolean createBackup) throws Exception {
		keybindManager.importV2(path, createBackup, profileId);
	}

	@Override
	public void exportCurrentV2(Path path) throws Exception {
		keybindManager.exportCurrentV2(path);
	}

	@Override
	public Optional<String> encodeShareCode() throws Exception {
		ProfileDocumentV2 doc = keybindManager.buildCurrentDocument();
		StringWriter sw = new StringWriter();
		GSON.toJson(doc, sw);
		return Optional.of(ShareCodeGenerator.encode(sw.toString()));
	}

	@Override
	public void importFromShareCode(String shareCode, String profileId, boolean createBackup) throws Exception {
		String json = ShareCodeGenerator.decode(shareCode.trim());
		ProfileDocumentV2 doc = KeybindManager.parseDocumentString(json);
		keybindManager.importV2(doc, createBackup, profileId);
	}
}
