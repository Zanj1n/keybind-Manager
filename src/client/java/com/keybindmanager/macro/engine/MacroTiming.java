package com.keybindmanager.macro.engine;

/**
 * Converts milliseconds to client ticks (20 ticks/s → 50ms per tick).
 */
public final class MacroTiming {
	private MacroTiming() {}

	/**
	 * Converts delay ms to tick count (never negative).
	 *
	 * @param ms milliseconds
	 * @return ticks to wait
	 */
	public static int msToTicks(int ms) {
		return Math.max(0, (ms + 24) / 50);
	}
}
