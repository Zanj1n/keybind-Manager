package dev.zanjin.keybindmanager.preset;

import java.util.List;
import java.util.Objects;

/**
 * In-memory representation of a keybind preset.
 */
public final class KeybindPreset {
	private final String name;
	private final int schemaVersion;
	private final String minecraftVersion;
	private final long createdAtEpochMs;
	private final long updatedAtEpochMs;
	private final List<PresetKeybindEntry> keybinds;

	public KeybindPreset(
		String name,
		int schemaVersion,
		String minecraftVersion,
		long createdAtEpochMs,
		long updatedAtEpochMs,
		List<PresetKeybindEntry> keybinds
	) {
		this.name = name;
		this.schemaVersion = schemaVersion;
		this.minecraftVersion = minecraftVersion;
		this.createdAtEpochMs = createdAtEpochMs;
		this.updatedAtEpochMs = updatedAtEpochMs;
		this.keybinds = List.copyOf(keybinds);
	}

	public String name() {
		return name;
	}

	public int schemaVersion() {
		return schemaVersion;
	}

	public String minecraftVersion() {
		return minecraftVersion;
	}

	public long createdAtEpochMs() {
		return createdAtEpochMs;
	}

	public long updatedAtEpochMs() {
		return updatedAtEpochMs;
	}

	/**
	 * Returns all keybind entries included in this preset (vanilla + modded).
	 *
	 * @return keybind entries
	 */
	public List<PresetKeybindEntry> keybinds() {
		return keybinds;
	}

	public KeybindPreset withUpdatedBinds(List<PresetKeybindEntry> newBinds, long nowMs, String minecraftVersion) {
		return new KeybindPreset(this.name, PresetFormat.CURRENT_SCHEMA, minecraftVersion, this.createdAtEpochMs, nowMs, newBinds);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof KeybindPreset that)) return false;
		return schemaVersion == that.schemaVersion
			&& createdAtEpochMs == that.createdAtEpochMs
			&& updatedAtEpochMs == that.updatedAtEpochMs
			&& Objects.equals(name, that.name)
			&& Objects.equals(minecraftVersion, that.minecraftVersion)
			&& Objects.equals(keybinds, that.keybinds);
	}

	@Override
	public int hashCode() {
		return Objects.hash(name, schemaVersion, minecraftVersion, createdAtEpochMs, updatedAtEpochMs, keybinds);
	}
}

