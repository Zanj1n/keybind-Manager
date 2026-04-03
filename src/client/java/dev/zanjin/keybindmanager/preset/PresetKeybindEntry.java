package dev.zanjin.keybindmanager.preset;

import dev.zanjin.keybindmanager.keybinds.KeyMappingCompat;
import net.minecraft.client.KeyMapping;

import java.util.Objects;
import java.util.Optional;

/**
 * Serialized representation of a single keybind mapping in a preset.
 */
public final class PresetKeybindEntry {
	private final String translationKey;
	private final String category;
	private final String keyCode; // InputConstants.Key name (e.g. "key.keyboard.r")
	private final boolean ctrl;
	private final boolean shift;
	private final boolean alt;

	public PresetKeybindEntry(String translationKey, String category, String keyCode, boolean ctrl, boolean shift, boolean alt) {
		this.translationKey = translationKey;
		this.category = category;
		this.keyCode = keyCode;
		this.ctrl = ctrl;
		this.shift = shift;
		this.alt = alt;
	}

	public String translationKey() {
		return translationKey;
	}

	public String category() {
		return category;
	}

	public String keyCode() {
		return keyCode;
	}

	public boolean ctrl() {
		return ctrl;
	}

	public boolean shift() {
		return shift;
	}

	public boolean alt() {
		return alt;
	}

	/**
	 * Stable action id for matching on import ({@code key.forward}, mod {@code key.mybind}, etc.).
	 */
	public static Optional<String> translationKeyFor(KeyMapping kb) {
		if (kb == null) return Optional.empty();
		String id = kb.getName();
		if (id != null && !id.isBlank()) return Optional.of(id);
		id = KeyMappingCompat.id(kb);
		if (id != null && !id.isBlank()) return Optional.of(id);
		return Optional.empty();
	}

	/**
	 * Builds an entry for export, or empty if the mapping has no resolvable id (skip in presets).
	 */
	public static Optional<PresetKeybindEntry> tryFromKeyBinding(KeyMapping kb) {
		Optional<String> tid = translationKeyFor(kb);
		if (tid.isEmpty()) return Optional.empty();
		var key = KeyMappingCompat.boundKey(kb);
		String category = kb.getCategory() != null ? String.valueOf(kb.getCategory().id()) : "minecraft:misc";
		return Optional.of(new PresetKeybindEntry(
			tid.get(),
			category,
			key != null ? key.getName() : "key.keyboard.unknown",
			false,
			false,
			false
		));
	}

	public static PresetKeybindEntry fromKeyBinding(KeyMapping kb) {
		return tryFromKeyBinding(kb).orElseGet(() -> new PresetKeybindEntry(
			"",
			"minecraft:misc",
			"key.keyboard.unknown",
			false,
			false,
			false
		));
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof PresetKeybindEntry that)) return false;
		return ctrl == that.ctrl && shift == that.shift && alt == that.alt
			&& Objects.equals(translationKey, that.translationKey)
			&& Objects.equals(category, that.category)
			&& Objects.equals(keyCode, that.keyCode);
	}

	@Override
	public int hashCode() {
		return Objects.hash(translationKey, category, keyCode, ctrl, shift, alt);
	}
}

