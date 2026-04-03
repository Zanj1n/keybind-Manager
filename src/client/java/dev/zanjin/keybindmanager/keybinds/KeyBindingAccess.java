package dev.zanjin.keybindmanager.keybinds;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;

/**
 * Access to {@link Options#keyMappings} (Mojang mappings; Yarn name is {@code allKeys}).
 */
public final class KeyBindingAccess {
	private KeyBindingAccess() {}

	/**
	 * Returns all registered key mappings from the client's options (same array as the controls screen).
	 *
	 * @param options game options
	 * @return key mappings, or an empty array if unavailable
	 */
	public static KeyMapping[] getAllKeyBindings(Options options) {
		if (options == null) return new KeyMapping[0];
		return options.keyMappings;
	}
}

