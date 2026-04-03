package com.keybindmanager.macro.engine;

import com.keybindmanager.profile.json.MacroJson;
import com.keybindmanager.profile.json.MacroStepJson;
import dev.zanjin.keybindmanager.keybinds.KeyMappingCompat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;

/**
 * Executes one macro using tick-based timing (no {@code Thread.sleep}).
 */
final class MacroRunner {
	private static final long MAX_DURATION_MS = 30_000L;
	private static final int MAX_STEP_INDEX = 10_000;

	private final MacroJson macro;
	private final long startTimeMs;
	private int stepIndex;
	private int pendingWaitTicks;
	private KeyMapping pendingRelease;
	private double lastX;
	private double lastY;
	private double lastZ;
	private float lastHealth;
	private boolean initialized;

	MacroRunner(MacroJson macro, Minecraft client) {
		this.macro = macro;
		this.startTimeMs = System.currentTimeMillis();
		Player p = client.player;
		if (p != null) {
			lastX = p.getX();
			lastY = p.getY();
			lastZ = p.getZ();
			lastHealth = p.getHealth();
			initialized = true;
		}
	}

	/**
	 * @return true when macro finished or aborted
	 */
	boolean tick(Minecraft client) {
		if (System.currentTimeMillis() - startTimeMs > MAX_DURATION_MS) {
			releaseIfNeeded();
			return true;
		}
		if (stepIndex > MAX_STEP_INDEX) {
			releaseIfNeeded();
			return true;
		}

		Player player = client.player;
		if (player != null && macro != null) {
			if (macro.interrupt_on_move && initialized) {
				double dx = player.getX() - lastX;
				double dy = player.getY() - lastY;
				double dz = player.getZ() - lastZ;
				if (dx * dx + dy * dy + dz * dz > 1e-4) {
					releaseIfNeeded();
					return true;
				}
			}
			if (macro.interrupt_on_damage && player.getHealth() < lastHealth - 1e-3f) {
				releaseIfNeeded();
				return true;
			}
			lastHealth = player.getHealth();
		}

		if (pendingRelease != null) {
			KeyMappingCompat.setDown(pendingRelease, false);
			pendingRelease = null;
			stepIndex++;
			return isDone();
		}

		if (pendingWaitTicks > 0) {
			pendingWaitTicks--;
			return false;
		}

		if (macro == null || macro.steps == null || stepIndex >= macro.steps.size()) {
			return true;
		}

		MacroStepJson s = macro.steps.get(stepIndex);
		String t = s.type == null ? "key" : s.type.toLowerCase(Locale.ROOT);

		if ("delay".equals(t) || "wait".equals(t)) {
			pendingWaitTicks = MacroTiming.msToTicks(s.delay_ms);
			stepIndex++;
			return false;
		}

		if ("key".equals(t) || "press".equals(t)) {
			KeyMapping km = MacroKeyHelper.find(client, s.action);
			if (km != null) {
				KeyMappingCompat.setDown(km, true);
				pendingRelease = km;
			} else {
				stepIndex++;
			}
			return false;
		}

		stepIndex++;
		return isDone();
	}

	/** Clears any held key (e.g. when macro is stopped manually). */
	void abort() {
		releaseIfNeeded();
	}

	private void releaseIfNeeded() {
		if (pendingRelease != null) {
			KeyMappingCompat.setDown(pendingRelease, false);
			pendingRelease = null;
		}
	}

	private boolean isDone() {
		return macro == null || macro.steps == null || stepIndex >= macro.steps.size();
	}
}
