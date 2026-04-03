package com.keybindmanager.ui.conflict;

import com.mojang.blaze3d.platform.InputConstants;
import dev.zanjin.keybindmanager.keybinds.KeyBindingAccess;
import dev.zanjin.keybindmanager.keybinds.KeyMappingCompat;
import dev.zanjin.keybindmanager.keybinds.VanillaKeybindClassifier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Builds per-keybind conflict levels for UI coloring.
 */
public final class KeybindConflictService {
	private KeybindConflictService() {}

	public enum Level {
		/** Unique key assignment */
		OK,
		/** Vanilla vs modded share the same physical key */
		WARNING,
		/** Duplicate assignment (same key, multiple actions) within vanilla-only or mod-only groups */
		CONFLICT
	}

	public record Row(KeyMapping mapping, Level level, String keyCode, String label) {}

	/**
	 * Computes conflict level for each key mapping (real-time snapshot).
	 *
	 * @param client client
	 * @return sorted rows (by action id)
	 */
	public static List<Row> buildRows(Minecraft client) {
		KeyMapping[] all = KeyBindingAccess.getAllKeyBindings(client.options);
		Map<String, List<KeyMapping>> byPhysicalKey = new HashMap<>();
		for (KeyMapping km : all) {
			InputConstants.Key k = KeyMappingCompat.boundKey(km);
			if (k == null) continue;
			byPhysicalKey.computeIfAbsent(k.getName(), x -> new ArrayList<>()).add(km);
		}

		List<Row> out = new ArrayList<>();
		for (KeyMapping km : all) {
			InputConstants.Key k = KeyMappingCompat.boundKey(km);
			String code = k != null ? k.getName() : "unknown";
			List<KeyMapping> group = byPhysicalKey.getOrDefault(code, List.of(km));
			Level lvl = levelForGroup(group);
			String label = KeyMappingCompat.id(km);
			out.add(new Row(km, lvl, code, label));
		}
		out.sort(Comparator.comparing(Row::label, String.CASE_INSENSITIVE_ORDER));
		return out;
	}

	/**
	 * Pure logic for unit tests: given counts, returns the group level.
	 *
	 * @param total   bindings sharing one physical key
	 * @param vanilla how many are vanilla-owned
	 * @param modded  how many are modded
	 * @return level
	 */
	public static Level levelForGroupCounts(int total, int vanilla, int modded) {
		if (total <= 1) return Level.OK;
		if (vanilla >= 1 && modded >= 1) return Level.WARNING;
		return Level.CONFLICT;
	}

	static Level levelForGroup(List<KeyMapping> group) {
		if (group.size() <= 1) return Level.OK;
		int v = 0;
		int m = 0;
		for (KeyMapping km : group) {
			if (VanillaKeybindClassifier.isVanillaOwned(km)) v++;
			else m++;
		}
		return levelForGroupCounts(group.size(), v, m);
	}

	/**
	 * Filters rows by search string (action id, key code, category id string).
	 *
	 * @param rows   all rows
	 * @param search user text
	 * @return filtered
	 */
	public static List<Row> filter(List<Row> rows, String search) {
		if (search == null || search.isBlank()) return rows;
		String q = search.toLowerCase(Locale.ROOT);
		List<Row> out = new ArrayList<>();
		for (Row r : rows) {
			String cat = r.mapping().getCategory() != null ? String.valueOf(r.mapping().getCategory().id()) : "";
			if (r.label().toLowerCase(Locale.ROOT).contains(q)
				|| r.keyCode().toLowerCase(Locale.ROOT).contains(q)
				|| cat.toLowerCase(Locale.ROOT).contains(q)) {
				out.add(r);
			}
		}
		return out;
	}

	public static int argbForLevel(Level level) {
		return switch (level) {
			case OK -> 0xFF00AA55;
			case WARNING -> 0xFFFFCC00;
			case CONFLICT -> 0xFFFF3333;
		};
	}
}
