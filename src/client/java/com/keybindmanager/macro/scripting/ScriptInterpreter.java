package com.keybindmanager.macro.scripting;

/**
 * Minimal scripting interpreter stub; full lexer/parser can extend this class.
 * <p>
 * Safe evaluation hook for conditions used by macros (MVP returns conservative defaults).
 */
public final class ScriptInterpreter {
	/**
	 * Evaluates a boolean condition string (MVP: always false).
	 *
	 * @param expr expression
	 * @return result
	 */
	public boolean evalBoolean(String expr) {
		return false;
	}
}
