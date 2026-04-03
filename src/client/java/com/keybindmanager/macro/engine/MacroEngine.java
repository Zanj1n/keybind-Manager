package com.keybindmanager.macro.engine;

import com.keybindmanager.profile.json.MacroJson;
import net.minecraft.client.Minecraft;

/**
 * Tick-driven macro runner: delays use client ticks, never {@link Thread#sleep}.
 */
public final class MacroEngine {
	private MacroRunner runner;

	/**
	 * Starts a macro if none is running.
	 *
	 * @param macro  macro definition
	 * @param client client
	 */
	public void startMacro(MacroJson macro, Minecraft client) {
		if (macro == null || macro.steps == null || macro.steps.isEmpty()) return;
		if (runner != null) return;
		runner = new MacroRunner(macro, client);
	}

	/**
	 * Aborts the current macro.
	 */
	public void stopMacro() {
		if (runner != null) {
			runner.abort();
			runner = null;
		}
	}

	public boolean isRunning() {
		return runner != null;
	}

	/**
	 * Processes one tick of macro execution.
	 *
	 * @param client minecraft client
	 */
	public void tick(Minecraft client) {
		if (runner == null) return;
		boolean done = runner.tick(client);
		if (done) {
			runner = null;
		}
	}
}
