package com.keybindmanager.input;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.Locale;
import java.util.Map;

/**
 * Resolves short key names (e.g. {@code SPACE}) to {@link InputConstants.Key} translation names.
 */
public final class KeyCodeResolver {
	private static final Map<String, String> SHORT_TO_NAME = Map.ofEntries(
		Map.entry("SPACE", "key.keyboard.space"),
		Map.entry("ENTER", "key.keyboard.enter"),
		Map.entry("ESCAPE", "key.keyboard.escape"),
		Map.entry("TAB", "key.keyboard.tab"),
		Map.entry("BACKSPACE", "key.keyboard.backspace"),
		Map.entry("DELETE", "key.keyboard.delete"),
		Map.entry("UP", "key.keyboard.up"),
		Map.entry("DOWN", "key.keyboard.down"),
		Map.entry("LEFT", "key.keyboard.left"),
		Map.entry("RIGHT", "key.keyboard.right"),
		Map.entry("SHIFT", "key.keyboard.left.shift"),
		Map.entry("CONTROL", "key.keyboard.left.control"),
		Map.entry("ALT", "key.keyboard.left.alt"),
		Map.entry("MOUSE1", "key.mouse.left"),
		Map.entry("MOUSE2", "key.mouse.right"),
		Map.entry("MOUSE3", "key.mouse.middle")
	);

	private KeyCodeResolver() {}

	/**
	 * Returns an {@link InputConstants.Key} for the given descriptor, or null if invalid.
	 *
	 * @param key short name or full translation key
	 * @param type keyboard or mouse
	 * @return resolved key or null
	 */
	public static InputConstants.Key resolve(String key, String type) {
		if (key == null || key.isBlank()) return null;
		String k = key.trim();
		if (k.startsWith("key.")) {
			try {
				return InputConstants.getKey(k);
			} catch (Throwable t) {
				return null;
			}
		}
		String upper = k.toUpperCase(Locale.ROOT);
		String name = SHORT_TO_NAME.get(upper);
		if (name == null) {
			if ("mouse".equalsIgnoreCase(type)) {
				name = "key.mouse." + k.toLowerCase(Locale.ROOT);
			} else {
				if (k.length() == 1) {
					name = "key.keyboard." + k.toLowerCase(Locale.ROOT);
				} else {
					name = "key.keyboard." + k.toLowerCase(Locale.ROOT);
				}
			}
		}
		try {
			return InputConstants.getKey(name);
		} catch (Throwable t) {
			return null;
		}
	}

	/**
	 * Returns the stored key code string for presets (translation key name).
	 *
	 * @param key raw key from JSON
	 * @param type keyboard or mouse
	 * @return key name string
	 */
	public static String toKeyCodeString(String key, String type) {
		InputConstants.Key k = resolve(key, type);
		return k != null ? k.getName() : "key.keyboard.unknown";
	}
}
