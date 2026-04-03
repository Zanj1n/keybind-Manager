package dev.zanjin.keybindmanager.keybinds;

import com.keybindmanager.input.KeyCodeResolver;
import com.mojang.blaze3d.platform.InputConstants;
import dev.zanjin.keybindmanager.preset.PresetKeybindEntry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Applies a preset to the current client key mappings with safety rules:
 * - Skips invalid entries
 * - Partial load allowed
 *
 * <p>Vanilla {@link net.minecraft.client.KeyMapping} has no per-binding modifier field; {@code ctrl}/{@code shift}/{@code alt}
 * in preset JSON are stored for compatibility and future use but are not applied by this class.
 */
public final class PresetApplier {
	private PresetApplier() {}

	public record ApplyResult(int applied, int skippedInvalid, int skippedMissing) {}

	public static ApplyResult apply(Minecraft client, List<PresetKeybindEntry> entries) {
		KeyMapping[] all = KeyBindingAccess.getAllKeyBindings(client.options);
		Map<String, KeyMapping> byName = new HashMap<>();
		for (KeyMapping kb : all) {
			String name = kb.getName();
			if (name != null && !name.isBlank()) {
				byName.putIfAbsent(name, kb);
			}
			String legacy = KeyMappingCompat.id(kb);
			if (legacy != null && !legacy.isBlank() && !legacy.equals(name)) {
				byName.putIfAbsent(legacy, kb);
			}
		}

		int applied = 0;
		int skippedInvalid = 0;
		int skippedMissing = 0;

		for (PresetKeybindEntry e : entries) {
			KeyMapping target = resolveTarget(e.translationKey(), byName, all);
			if (target == null) {
				skippedMissing++;
				continue;
			}

			String type = e.keyCode() != null && e.keyCode().startsWith("key.mouse") ? "mouse" : "keyboard";
			InputConstants.Key key = KeyCodeResolver.resolve(e.keyCode(), type);
			if (key == null || key == InputConstants.UNKNOWN) {
				skippedInvalid++;
				continue;
			}

			target.setKey(key);
			applied++;
		}

		KeyMapping.resetMapping();
		client.options.save();
		return new ApplyResult(applied, skippedInvalid, skippedMissing);
	}

	private static KeyMapping resolveTarget(String translationKey, Map<String, KeyMapping> byName, KeyMapping[] all) {
		if (translationKey == null || translationKey.isBlank()) return null;
		KeyMapping found = KeyMapping.get(translationKey);
		if (found != null) return found;
		found = byName.get(translationKey);
		if (found != null) return found;
		for (KeyMapping kb : all) {
			if (translationKey.equals(kb.getName())) return kb;
		}
		return null;
	}
}

