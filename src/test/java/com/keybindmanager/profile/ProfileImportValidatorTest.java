package com.keybindmanager.profile;

import com.keybindmanager.profile.json.KeybindEntryJson;
import com.keybindmanager.profile.json.ProfileDocumentV2;
import com.keybindmanager.profile.json.ProfileJson;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileImportValidatorTest {

	@Test
	void nullDocument_invalid() {
		ProfileImportValidator.ValidationResult r = ProfileImportValidator.validate(null);
		assertFalse(r.ok());
	}

	@Test
	void validMinimal_ok() {
		ProfileDocumentV2 doc = new ProfileDocumentV2();
		doc.version = "2.0";
		ProfileJson p = new ProfileJson();
		p.id = "main";
		KeybindEntryJson kb = new KeybindEntryJson();
		kb.action = "key.forward";
		kb.key = "key.keyboard.w";
		p.keybinds = List.of(kb);
		doc.profiles = List.of(p);

		assertTrue(ProfileImportValidator.validate(doc).ok());
	}

	@Test
	void wrongVersion_errors() {
		ProfileDocumentV2 doc = new ProfileDocumentV2();
		doc.version = "1.0";
		doc.profiles = new ArrayList<>();
		assertFalse(ProfileImportValidator.validate(doc).ok());
	}

	@Test
	void missingKeybindFields_errors() {
		ProfileDocumentV2 doc = new ProfileDocumentV2();
		doc.version = "2.0";
		ProfileJson p = new ProfileJson();
		p.id = "x";
		KeybindEntryJson kb = new KeybindEntryJson();
		kb.action = "";
		kb.key = "";
		p.keybinds = List.of(kb);
		doc.profiles = List.of(p);

		assertFalse(ProfileImportValidator.validate(doc).ok());
	}
}
