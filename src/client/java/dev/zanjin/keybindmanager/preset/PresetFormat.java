package dev.zanjin.keybindmanager.preset;

/**
 * Versioned on-disk format identifier for preset JSON.
 */
public final class PresetFormat {
	private PresetFormat() {}

	public static final int CURRENT_SCHEMA = 2;
	public static final String TYPE = "keybindmanager:preset";
}

