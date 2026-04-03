package com.keybindmanager.macro.engine;

import dev.zanjin.keybindmanager.keybinds.KeyBindingAccess;
import dev.zanjin.keybindmanager.keybinds.KeyMappingCompat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Resolves {@link KeyMapping} instances by action id (e.g. {@code key.jump}).
 */
public final class MacroKeyHelper {
	private MacroKeyHelper() {}

	/**
	 * Finds a key mapping whose id matches {@code actionId}.
	 *
	 * @param client    client
	 * @param actionId  action / translation key id
	 * @return mapping or null
	 */
	public static KeyMapping find(Minecraft client, String actionId) {
		if (client == null || client.options == null || actionId == null) return null;
		for (KeyMapping km : KeyBindingAccess.getAllKeyBindings(client.options)) {
			if (actionId.equals(KeyMappingCompat.id(km))) {
				return km;
			}
		}
		return null;
	}
}
