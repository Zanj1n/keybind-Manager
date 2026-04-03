package com.keybindmanager.ui.conflict;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KeybindConflictServiceTest {

	@Test
	void levelForGroupCounts_singleBinding_ok() {
		assertEquals(KeybindConflictService.Level.OK, KeybindConflictService.levelForGroupCounts(1, 1, 0));
	}

	@Test
	void levelForGroupCounts_vanillaAndModded_warning() {
		assertEquals(KeybindConflictService.Level.WARNING, KeybindConflictService.levelForGroupCounts(2, 1, 1));
	}

	@Test
	void levelForGroupCounts_duplicateVanilla_conflict() {
		assertEquals(KeybindConflictService.Level.CONFLICT, KeybindConflictService.levelForGroupCounts(2, 2, 0));
	}

	@Test
	void levelForGroupCounts_duplicateMod_conflict() {
		assertEquals(KeybindConflictService.Level.CONFLICT, KeybindConflictService.levelForGroupCounts(3, 0, 3));
	}
}
