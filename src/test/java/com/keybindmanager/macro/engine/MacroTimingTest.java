package com.keybindmanager.macro.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MacroTimingTest {

	@Test
	void msToTicks_neverNegative() {
		assertEquals(0, MacroTiming.msToTicks(0));
		assertEquals(0, MacroTiming.msToTicks(-10));
	}

	@Test
	void msToTicks_roundsToNearestTick() {
		assertEquals(0, MacroTiming.msToTicks(1));
		assertEquals(1, MacroTiming.msToTicks(26));
		assertEquals(1, MacroTiming.msToTicks(50));
		assertEquals(1, MacroTiming.msToTicks(51));
		assertEquals(2, MacroTiming.msToTicks(76));
		assertEquals(20, MacroTiming.msToTicks(1000));
	}
}
