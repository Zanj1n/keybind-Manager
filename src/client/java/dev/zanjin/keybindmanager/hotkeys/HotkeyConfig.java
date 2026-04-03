package dev.zanjin.keybindmanager.hotkeys;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import com.keybindmanager.util.IoUtil;
import java.util.HashMap;
import java.util.Map;

/**
 * Persists preset hotkey slot assignments.
 */
public final class HotkeyConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private HotkeyConfig() {}

	public static Map<Integer, String> load(Path path) throws IOException {
		if (!Files.exists(path)) return new HashMap<>();
		try (BufferedReader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			var rootEl = JsonParser.parseReader(r);
			if (!rootEl.isJsonObject()) return new HashMap<>();
			JsonObject root = rootEl.getAsJsonObject();
			JsonObject slots = root.has("slots") && root.get("slots").isJsonObject() ? root.getAsJsonObject("slots") : new JsonObject();
			Map<Integer, String> out = new HashMap<>();
			for (String k : slots.keySet()) {
				try {
					int slot = Integer.parseInt(k);
					String preset = slots.get(k).getAsString();
					if (preset != null && !preset.isBlank()) out.put(slot, preset);
				} catch (Exception ignored) {
				}
			}
			return out;
		} catch (Exception e) {
			throw new IOException("Invalid hotkey config", e);
		}
	}

	public static void save(Path path, Map<Integer, String> slotsMap) throws IOException {
		Files.createDirectories(path.getParent());

		JsonObject root = new JsonObject();
		root.addProperty("schema", 1);
		JsonObject slots = new JsonObject();
		for (var e : slotsMap.entrySet()) {
			slots.addProperty(String.valueOf(e.getKey()), e.getValue());
		}
		root.add("slots", slots);

		Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
		try (BufferedWriter w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
			GSON.toJson(root, w);
		}
		IoUtil.moveReplacing(tmp, path);
	}
}

