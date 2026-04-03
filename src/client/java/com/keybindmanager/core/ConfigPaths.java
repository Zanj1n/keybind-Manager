package com.keybindmanager.core;

import com.keybindmanager.KeybindManagerMod;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Config directory layout under {@code /config/<modid>/}.
 */
public final class ConfigPaths {
	private ConfigPaths() {}

	public static Path baseDir() {
		return FabricLoader.getInstance().getConfigDir().resolve(KeybindManagerMod.MODID);
	}

	public static Path profilesDir() {
		return baseDir().resolve("profiles");
	}

	public static Path backupsDir() {
		return baseDir().resolve("backups");
	}

	public static Path macrosDir() {
		return baseDir().resolve("macros");
	}

	public static Path sharingDir() {
		return baseDir().resolve("sharing");
	}

	public static Path mainConfigFile() {
		return baseDir().resolve("advanced_keybind_manager.json");
	}

	public static void ensureAll() {
		try {
			Files.createDirectories(baseDir());
			Files.createDirectories(profilesDir());
			Files.createDirectories(backupsDir());
			Files.createDirectories(macrosDir());
			Files.createDirectories(sharingDir());
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}
}
