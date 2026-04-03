package dev.zanjin.keybindmanager.hotkeys;

import com.keybindmanager.core.PresetSession;
import com.keybindmanager.ui.notify.PresetNotifications;
import com.mojang.blaze3d.platform.InputConstants;
import dev.zanjin.keybindmanager.config.KeybindManagerPaths;
import dev.zanjin.keybindmanager.keybinds.KeyMappingCompat;
import dev.zanjin.keybindmanager.preset.PresetRepository;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Quick-load slots: bind any keys in Controls (defaults unbound). Assign presets in the legacy UI or hotkeys.json.
 */
public final class PresetHotkeyService {
	public static final int SLOT_COUNT = 8;

	private final PresetRepository repository;
	private final KeyMapping[] hotkeys;
	private final Map<Integer, String> hotkeyToPresetName = new HashMap<>();
	private final Path configPath;

	public PresetHotkeyService(PresetRepository repository) {
		this.repository = repository;
		this.configPath = KeybindManagerPaths.settingsDir().resolve("hotkeys.json");
		this.hotkeys = new KeyMapping[SLOT_COUNT];
		int defaultCode = InputConstants.UNKNOWN.getValue();
		for (int i = 0; i < SLOT_COUNT; i++) {
			hotkeys[i] = registerHotkey(i + 1, defaultCode);
		}

		try {
			hotkeyToPresetName.putAll(HotkeyConfig.load(configPath));
		} catch (IOException ignored) {
		}
	}

	public void setHotkeyPreset(int slot, String presetName) {
		hotkeyToPresetName.put(slot, presetName);
		try {
			HotkeyConfig.save(configPath, hotkeyToPresetName);
		} catch (IOException ignored) {
		}
	}

	public Optional<String> getHotkeyPreset(int slot) {
		return Optional.ofNullable(hotkeyToPresetName.get(slot));
	}

	public void tick(Minecraft client) {
		for (int i = 0; i < hotkeys.length; i++) {
			KeyMapping hk = hotkeys[i];
			int slot = i + 1;
			while (hk.consumeClick()) {
				String preset = hotkeyToPresetName.get(slot);
				if (preset == null || preset.isBlank()) {
					PresetNotifications.info(client, "Quick slot " + slot, "No preset assigned — use Legacy UI");
					continue;
				}
				PresetSession.applyByName(client, repository, preset);
			}
		}
	}

	private static KeyMapping registerHotkey(int slot, int defaultKey) {
		return KeyBindingHelper.registerKeyBinding(KeyMappingCompat.newKeyMapping(
			"key.keybindmanager.hotkey_" + slot,
			InputConstants.Type.KEYSYM,
			defaultKey
		));
	}
}

