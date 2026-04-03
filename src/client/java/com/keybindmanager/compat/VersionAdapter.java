package com.keybindmanager.compat;

import net.minecraft.SharedConstants;

import java.lang.reflect.Method;

/**
 * Runtime Minecraft version detection for compatibility between 1.21.3–1.21.11.
 */
public final class VersionAdapter {
	private VersionAdapter() {}

	/**
	 * Returns the current Minecraft version name (e.g. {@code 1.21.11}), or {@code unknown}.
	 *
	 * @return version string
	 */
	public static String getMinecraftVersionName() {
		try {
			Method m = SharedConstants.class.getMethod("getCurrentVersion");
			Object v = m.invoke(null);
			if (v != null) {
				Method name = v.getClass().getMethod("getName");
				Object n = name.invoke(v);
				if (n != null) return String.valueOf(n);
			}
		} catch (Throwable ignored) {
		}
		return "unknown";
	}

	/**
	 * Returns true if the current game version is in the supported range (best-effort string compare).
	 *
	 * @return whether version appears supported
	 */
	public static boolean isSupportedRange() {
		String v = getMinecraftVersionName();
		if (v.equals("unknown")) return true;
		// 1.21.x line
		return v.startsWith("1.21.");
	}
}
