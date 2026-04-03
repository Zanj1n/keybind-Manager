package com.keybindmanager.backup;

import dev.zanjin.keybindmanager.preset.PresetKeybindIO;
import net.minecraft.client.Minecraft;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Timestamped backups before destructive operations; keeps the last {@value #MAX_BACKUPS} files.
 */
public final class BackupManager {
	public static final int MAX_BACKUPS = 50;

	private final Path backupsDir;

	public BackupManager(Path backupsDir) {
		this.backupsDir = backupsDir;
	}

	/**
	 * Creates a backup snapshot of the current keybind state (exported preset format).
	 *
	 * @param description short label for the backup filename
	 * @return path to the backup file
	 */
	public Path createBackup(String description) throws Exception {
		Files.createDirectories(backupsDir);
		String safe = description.replaceAll("[^a-zA-Z0-9._-]+", "_");
		if (safe.isBlank()) safe = "backup";
		String ts = DateTimeFormatter.ISO_INSTANT.format(Instant.now()).replace(':', '-');
		Path out = backupsDir.resolve("backup-" + ts + "-" + safe + ".json");

		Minecraft client = Minecraft.getInstance();
		var preset = PresetKeybindIO.captureAllKeybindsPreset("backup", client);
		PresetKeybindIO.writeJson(out, preset);
		pruneOldBackups();
		return out;
	}

	/**
	 * Lists backup files newest-first.
	 *
	 * @return backup paths
	 */
	public List<Path> listBackups() throws Exception {
		if (!Files.isDirectory(backupsDir)) return List.of();
		try (Stream<Path> s = Files.list(backupsDir)) {
			return s.filter(p -> p.getFileName().toString().startsWith("backup-") && p.toString().endsWith(".json"))
				.sorted(Comparator.comparingLong(p -> {
					try {
						return -Files.getLastModifiedTime(p).toMillis();
					} catch (Exception e) {
						return 0L;
					}
				}))
				.toList();
		}
	}

	private void pruneOldBackups() throws Exception {
		List<Path> all = listBackups();
		if (all.size() <= MAX_BACKUPS) return;
		for (int i = MAX_BACKUPS; i < all.size(); i++) {
			Files.deleteIfExists(all.get(i));
		}
	}

	public Path backupsDir() {
		return backupsDir;
	}
}
