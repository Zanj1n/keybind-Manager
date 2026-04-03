package com.keybindmanager;

import com.keybindmanager.api.KeybindAPI;
import com.keybindmanager.api.KeybindAPIImpl;
import com.keybindmanager.backup.BackupManager;
import com.keybindmanager.core.ConfigPaths;
import com.keybindmanager.core.KeybindManager;
import com.keybindmanager.macro.engine.MacroEngine;
import com.keybindmanager.profile.ProfileManager;
import dev.zanjin.keybindmanager.config.KeybindManagerPaths;
import dev.zanjin.keybindmanager.keybinds.KeyMappingCompat;
import dev.zanjin.keybindmanager.hotkeys.PresetHotkeyService;
import dev.zanjin.keybindmanager.preset.PresetRepository;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Fabric client entrypoint for Advanced Keybind Manager.
 */
public final class KeybindManagerMod implements ClientModInitializer {
	public static final String MODID = "keybindmanager";

	private static PresetRepository legacyPresets;
	private static PresetHotkeyService hotkeyService;
	private static KeybindManager keybindManager;
	private static ProfileManager profileManager;
	private static BackupManager backupManager;
	private static MacroEngine macroEngine;
	private static KeyMapping openGuiKey;
	private static KeyMapping openPresetsKey;

	@Override
	public void onInitializeClient() {
		ConfigPaths.ensureAll();
		KeybindManagerPaths.ensureDirectories();

		backupManager = new BackupManager(ConfigPaths.backupsDir());
		profileManager = new ProfileManager(ConfigPaths.profilesDir(), backupManager);
		try {
			profileManager.ensureDefaultProfiles();
		} catch (Exception ignored) {
		}

		legacyPresets = new PresetRepository(KeybindManagerPaths.presetsDir());
		legacyPresets.loadIndexSilently();

		keybindManager = new KeybindManager(backupManager, profileManager, legacyPresets);
		hotkeyService = new PresetHotkeyService(legacyPresets);
		macroEngine = new MacroEngine();

		KeybindAPIImpl.init(keybindManager, profileManager);

		openGuiKey = KeyBindingHelper.registerKeyBinding(KeyMappingCompat.newKeyMapping(
			"key.keybindmanager.open_gui",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_F7
		));

		openPresetsKey = KeyBindingHelper.registerKeyBinding(KeyMappingCompat.newKeyMapping(
			"key.keybindmanager.open_presets",
			InputConstants.Type.KEYSYM,
			InputConstants.UNKNOWN.getValue()
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			macroEngine.tick(client);
			while (openGuiKey.consumeClick()) {
				if (client.screen == null || client.screen.isPauseScreen()) {
					client.setScreen(new com.keybindmanager.ui.screens.MainKeybindScreen(null));
				}
			}
			while (openPresetsKey.consumeClick()) {
				if (client.screen == null || client.screen.isPauseScreen()) {
					client.setScreen(new com.keybindmanager.ui.screens.PresetBrowserScreen(null));
				}
			}
			if (client.player != null && hotkeyService != null) {
				hotkeyService.tick(client);
			}
		});
	}

	public static KeybindManager keybindManager() {
		return keybindManager;
	}

	public static ProfileManager profileManager() {
		return profileManager;
	}

	public static BackupManager backupManager() {
		return backupManager;
	}

	public static MacroEngine macroEngine() {
		return macroEngine;
	}

	public static PresetRepository presets() {
		return legacyPresets;
	}

	public static PresetHotkeyService hotkeys() {
		return hotkeyService;
	}

	public static KeybindAPI api() {
		return KeybindAPIImpl.instance();
	}
}
