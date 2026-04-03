package dev.zanjin.keybindmanager.config;

import com.keybindmanager.KeybindManagerMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Centralizes all config paths for the mod.
 */
public final class KeybindManagerPaths {
	private KeybindManagerPaths() {}

	/**
	 * Base config directory: {@code /config/keybindmanager/}
	 *
	 * @return base config dir
	 */
	public static Path baseConfigDir() {
		return FabricLoader.getInstance().getConfigDir().resolve(KeybindManagerMod.MODID);
	}

	/**
	 * Presets directory: {@code /config/keybindmanager/presets/}
	 *
	 * @return presets dir
	 */
	public static Path presetsDir() {
		return baseConfigDir().resolve("presets");
	}

	/**
	 * Settings directory: {@code /config/keybindmanager/settings/}
	 *
	 * @return settings dir
	 */
	public static Path settingsDir() {
		return baseConfigDir().resolve("settings");
	}

	/**
	 * Ensures all required directories exist.
	 */
	public static void ensureDirectories() {
		try {
			Files.createDirectories(presetsDir());
			Files.createDirectories(settingsDir());
		} catch (IOException e) {
			throw new RuntimeException("Failed to create keybindmanager config directories", e);
		}
	}
}

