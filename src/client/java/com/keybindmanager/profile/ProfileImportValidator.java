package com.keybindmanager.profile;

import com.keybindmanager.profile.json.KeybindEntryJson;
import com.keybindmanager.profile.json.ProfileDocumentV2;
import com.keybindmanager.profile.json.ProfileJson;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates v2 profile documents before apply.
 */
public final class ProfileImportValidator {
	private ProfileImportValidator() {}

	public record ValidationResult(boolean ok, List<String> errors) {}

	/**
	 * Validates the document structure and keybind entries (non-destructive).
	 *
	 * @param doc parsed document
	 * @return validation result
	 */
	public static ValidationResult validate(ProfileDocumentV2 doc) {
		List<String> errors = new ArrayList<>();
		if (doc == null) {
			return new ValidationResult(false, List.of("Document is null"));
		}
		if (!"2.0".equals(doc.version)) {
			errors.add("Expected version \"2.0\", got: " + doc.version);
		}
		if (doc.profiles == null) {
			errors.add("profiles array is required");
		} else {
			int i = 0;
			for (ProfileJson p : doc.profiles) {
				if (p == null || p.id == null || p.id.isBlank()) {
					errors.add("profiles[" + i + "].id is required");
				}
				if (p != null && p.keybinds != null) {
					int j = 0;
					for (KeybindEntryJson kb : p.keybinds) {
						if (kb == null) {
							errors.add("profiles[" + i + "].keybinds[" + j + "] is null");
						} else {
							if (kb.action == null || kb.action.isBlank()) {
								errors.add("profiles[" + i + "].keybinds[" + j + "].action required");
							}
							if (kb.key == null || kb.key.isBlank()) {
								errors.add("profiles[" + i + "].keybinds[" + j + "].key required");
							}
						}
						j++;
					}
				}
				i++;
			}
		}
		return new ValidationResult(errors.isEmpty(), errors);
	}
}
