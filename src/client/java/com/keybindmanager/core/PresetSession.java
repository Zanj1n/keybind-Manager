package com.keybindmanager.core;

import com.keybindmanager.ui.notify.PresetNotifications;
import dev.zanjin.keybindmanager.keybinds.PresetApplier;
import dev.zanjin.keybindmanager.preset.KeybindPreset;
import dev.zanjin.keybindmanager.preset.PresetRepository;
import net.minecraft.client.Minecraft;

import java.io.IOException;

/**
 * Load / apply presets with consistent in-game feedback.
 */
public final class PresetSession {
	private PresetSession() {}

	public static void applyByName(Minecraft client, PresetRepository repo, String presetName) {
		if (client == null || repo == null || presetName == null || presetName.isBlank()) return;
		try {
			KeybindPreset loaded = repo.loadPreset(presetName.trim());
			PresetApplier.ApplyResult result = PresetApplier.apply(client, loaded.keybinds());
			PresetNotifications.presetLoaded(client, presetName.trim(), result);
		} catch (IOException e) {
			PresetNotifications.error(client, "Could not load preset", e.getMessage());
		}
	}
}
