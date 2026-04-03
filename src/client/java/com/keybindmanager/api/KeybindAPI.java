package com.keybindmanager.api;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Public API for other mods: profiles, import status, and hooks (extensible).
 */
public interface KeybindAPI {
	/**
	 * @return mod id string
	 */
	String getModId();

	/**
	 * @return active profile id
	 */
	String getActiveProfileId();

	/**
	 * Imports a v2 JSON file with backup.
	 *
	 * @param path         file
	 * @param profileId    profile id inside file, or null for first
	 * @param createBackup whether to snapshot first
	 */
	void importProfileV2(Path path, String profileId, boolean createBackup) throws Exception;

	/**
	 * Exports current keybinds to v2 JSON.
	 *
	 * @param path output
	 */
	void exportCurrentV2(Path path) throws Exception;

	/**
	 * @return optional share code for current exported state (expensive; builds json)
	 */
	Optional<String> encodeShareCode() throws Exception;

	/**
	 * Decodes a share code to v2 JSON and imports like {@link #importProfileV2}.
	 *
	 * @param shareCode    gzip+base64 from {@link #encodeShareCode()}
	 * @param profileId    profile id inside document, or null for first
	 * @param createBackup whether to snapshot before apply
	 */
	void importFromShareCode(String shareCode, String profileId, boolean createBackup) throws Exception;
}
