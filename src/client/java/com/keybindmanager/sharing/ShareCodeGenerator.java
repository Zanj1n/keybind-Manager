package com.keybindmanager.sharing;

import com.keybindmanager.profile.json.ProfileDocumentV2;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Compresses profile documents to URL-safe base64 share codes.
 */
public final class ShareCodeGenerator {
	private ShareCodeGenerator() {}

	/**
	 * Encodes a document to a compact share code.
	 *
	 * @param json utf-8 json text
	 * @return base64url string
	 */
	public static String encode(String json) throws IOException {
		byte[] raw = json.getBytes(StandardCharsets.UTF_8);
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (GZIPOutputStream gzip = new GZIPOutputStream(bos)) {
			gzip.write(raw);
		}
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bos.toByteArray());
	}

	/**
	 * Decodes a share code back to JSON text.
	 *
	 * @param code base64url string
	 * @return json text
	 */
	public static String decode(String code) throws IOException {
		byte[] gz = Base64.getUrlDecoder().decode(code.trim());
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (GZIPInputStream gis = new GZIPInputStream(new ByteArrayInputStream(gz))) {
			gis.transferTo(out);
		}
		return out.toString(StandardCharsets.UTF_8);
	}

	/**
	 * Round-trip helper for tests.
	 *
	 * @param doc document
	 * @param gson gson instance
	 * @return same structure
	 */
	public static ProfileDocumentV2 roundTrip(ProfileDocumentV2 doc, com.google.gson.Gson gson) throws IOException {
		String json = gson.toJson(doc);
		String code = encode(json);
		String back = decode(code);
		return gson.fromJson(back, ProfileDocumentV2.class);
	}
}
