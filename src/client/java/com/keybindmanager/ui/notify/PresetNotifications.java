package com.keybindmanager.ui.notify;

import dev.zanjin.keybindmanager.keybinds.PresetApplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

/**
 * Vanilla toast feedback for preset operations (same system as recipe / system toasts).
 */
public final class PresetNotifications {
	private PresetNotifications() {}

	public static void presetLoaded(Minecraft client, String presetName, PresetApplier.ApplyResult result) {
		if (client == null) return;
		Component title = Component.literal("Loaded profile: " + presetName);
		String sub = result.applied() + " keybinds applied";
		if (result.skippedMissing() > 0) {
			sub += " (" + result.skippedMissing() + " unknown)";
		}
		if (result.skippedInvalid() > 0) {
			sub += " (" + result.skippedInvalid() + " invalid)";
		}
		SystemToast.add(
			client.getToastManager(),
			SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
			title,
			Component.literal(sub)
		);
	}

	public static void info(Minecraft client, String title, String subtitle) {
		if (client == null) return;
		SystemToast.add(
			client.getToastManager(),
			SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
			Component.literal(title),
			Component.literal(subtitle != null ? subtitle : "")
		);
	}

	public static void error(Minecraft client, String title, String subtitle) {
		info(client, title, subtitle);
	}
}
