package dev.zanjin.keybindmanager.keybinds;

import dev.zanjin.keybindmanager.preset.PresetKeybindEntry;
import net.minecraft.client.KeyMapping;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Detects key conflicts between a candidate preset and the current environment.
 */
public final class ConflictDetector {
	private ConflictDetector() {}

	public enum ConflictType {
		NONE,
		VANILLA_VS_VANILLA,
		VANILLA_VS_MODDED
	}

	public record Conflict(
		PresetKeybindEntry incoming,
		KeyMapping existing,
		ConflictType type
	) {}

	public static List<Conflict> detectConflicts(List<PresetKeybindEntry> incomingBinds, KeyMapping[] allKeyBindings) {
		Map<String, KeyMapping> byKeyCode = new HashMap<>();
		for (KeyMapping kb : allKeyBindings) {
			var key = KeyMappingCompat.boundKey(kb);
			if (key == null) continue;
			byKeyCode.put(key.getName(), kb);
		}

		List<Conflict> conflicts = new ArrayList<>();
		for (PresetKeybindEntry in : incomingBinds) {
			KeyMapping existing = byKeyCode.get(in.keyCode());
			if (existing == null) continue;

			if (in.translationKey().equals(KeyMappingCompat.id(existing))) continue;

			boolean existingVanillaOwned = VanillaKeybindClassifier.isVanillaOwned(existing);
			ConflictType type = existingVanillaOwned ? ConflictType.VANILLA_VS_VANILLA : ConflictType.VANILLA_VS_MODDED;
			conflicts.add(new Conflict(in, existing, type));
		}
		return conflicts;
	}
}

