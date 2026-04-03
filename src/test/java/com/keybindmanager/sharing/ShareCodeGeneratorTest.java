package com.keybindmanager.sharing;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.keybindmanager.profile.json.ProfileDocumentV2;
import com.keybindmanager.profile.json.ProfileJson;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ShareCodeGeneratorTest {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	@Test
	void encodeDecode_roundTrip() throws IOException {
		String json = "{\"version\":\"2.0\",\"profiles\":[]}";
		String code = ShareCodeGenerator.encode(json);
		assertNotNull(code);
		assertEquals(json, ShareCodeGenerator.decode(code));
	}

	@Test
	void roundTrip_document() throws IOException {
		ProfileDocumentV2 doc = new ProfileDocumentV2();
		doc.version = "2.0";
		ProfileJson p = new ProfileJson();
		p.id = "test";
		p.keybinds = List.of();
		doc.profiles = List.of(p);

		ProfileDocumentV2 back = ShareCodeGenerator.roundTrip(doc, GSON);
		assertEquals("2.0", back.version);
		assertEquals(1, back.profiles.size());
		assertEquals("test", back.profiles.get(0).id);
	}
}
