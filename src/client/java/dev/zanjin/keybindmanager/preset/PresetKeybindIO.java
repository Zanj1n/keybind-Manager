package dev.zanjin.keybindmanager.preset;

import com.google.gson.*;
import dev.zanjin.keybindmanager.keybinds.KeyBindingAccess;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Handles preset serialization to/from disk (JSON primary, TXT fallback).
 */
public final class PresetKeybindIO {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private PresetKeybindIO() {}

	public static KeybindPreset captureAllKeybindsPreset(String name, Minecraft client) {
		long now = Instant.now().toEpochMilli();
		String mcVersion = currentMinecraftVersionName();

		KeyMapping[] all = KeyBindingAccess.getAllKeyBindings(client.options);
		List<PresetKeybindEntry> entries = new ArrayList<>(all.length);

		for (KeyMapping kb : all) {
			PresetKeybindEntry.tryFromKeyBinding(kb).ifPresent(entries::add);
		}

		entries.sort(Comparator.comparing(PresetKeybindEntry::category).thenComparing(PresetKeybindEntry::translationKey));
		return new KeybindPreset(name, PresetFormat.CURRENT_SCHEMA, mcVersion, now, now, entries);
	}

	public static void writeJson(Path path, KeybindPreset preset) throws IOException {
		JsonObject root = new JsonObject();
		root.addProperty("type", PresetFormat.TYPE);
		root.addProperty("schema", preset.schemaVersion());
		root.addProperty("name", preset.name());
		root.addProperty("minecraftVersion", preset.minecraftVersion());
		root.addProperty("createdAtEpochMs", preset.createdAtEpochMs());
		root.addProperty("updatedAtEpochMs", preset.updatedAtEpochMs());

		JsonArray arr = new JsonArray();
		for (PresetKeybindEntry e : preset.keybinds()) {
			JsonObject o = new JsonObject();
			o.addProperty("translationKey", e.translationKey());
			o.addProperty("category", e.category());
			o.addProperty("keyCode", e.keyCode());
			o.addProperty("ctrl", e.ctrl());
			o.addProperty("shift", e.shift());
			o.addProperty("alt", e.alt());
			arr.add(o);
		}
		root.add("keybinds", arr);

		try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
			GSON.toJson(root, w);
		}
	}

	public static KeybindPreset readJson(Path path) throws IOException {
		try (BufferedReader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			JsonElement el = JsonParser.parseReader(r);
			if (!el.isJsonObject()) throw new IOException("Root is not an object");
			JsonObject root = el.getAsJsonObject();

			String type = optString(root, "type", "");
			if (!PresetFormat.TYPE.equals(type)) {
				throw new IOException("Unsupported preset type: " + type);
			}

			int schema = optInt(root, "schema", 0);
			String name = optString(root, "name", "Unnamed");
			String mcVersion = optString(root, "minecraftVersion", "unknown");
			long created = optLong(root, "createdAtEpochMs", 0L);
			long updated = optLong(root, "updatedAtEpochMs", created);

			List<PresetKeybindEntry> entries = new ArrayList<>();
			JsonArray arr;
			if (schema >= 2) {
				arr = root.has("keybinds") && root.get("keybinds").isJsonArray()
					? root.getAsJsonArray("keybinds")
					: new JsonArray();
			} else {
				// Back-compat for old vanilla-only presets.
				arr = root.has("vanillaKeybinds") && root.get("vanillaKeybinds").isJsonArray()
					? root.getAsJsonArray("vanillaKeybinds")
					: new JsonArray();
			}

			for (JsonElement entryEl : arr) {
				if (!entryEl.isJsonObject()) continue;
				JsonObject o = entryEl.getAsJsonObject();
				String translationKey = optString(o, "translationKey", null);
				if (translationKey == null || translationKey.isBlank()) {
					translationKey = optString(o, "action", null);
				}
				String keyCode = optString(o, "keyCode", null);
				if (keyCode == null || keyCode.isBlank()) {
					keyCode = optString(o, "boundKey", null);
				}
				String category = optString(o, "category", "minecraft:misc");
				if (category == null || category.isBlank()) {
					category = "minecraft:misc";
				}
				boolean ctrl = optBoolean(o, "ctrl", false);
				boolean shift = optBoolean(o, "shift", false);
				boolean alt = optBoolean(o, "alt", false);

				if (translationKey == null || translationKey.isBlank() || keyCode == null || keyCode.isBlank()) continue;
				entries.add(new PresetKeybindEntry(translationKey.trim(), category, keyCode.trim(), ctrl, shift, alt));
			}

			return new KeybindPreset(name, schema, mcVersion, created, updated, entries);
		} catch (JsonParseException e) {
			throw new IOException("Invalid JSON", e);
		}
	}

	/**
	 * TXT fallback format:
	 * one entry per line: {@code translationKey|category|keyCode|ctrl|shift|alt}
	 */
	public static void writeTxt(Path path, KeybindPreset preset) throws IOException {
		try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
			w.write("# " + PresetFormat.TYPE + " schema=" + preset.schemaVersion());
			w.newLine();
			w.write("# name=" + preset.name());
			w.newLine();
			for (PresetKeybindEntry e : preset.keybinds()) {
				w.write(e.translationKey() + "|" + e.category() + "|" + e.keyCode() + "|" + e.ctrl() + "|" + e.shift() + "|" + e.alt());
				w.newLine();
			}
		}
	}

	public static KeybindPreset readTxt(Path path, String nameHint) throws IOException {
		long now = Instant.now().toEpochMilli();
		String mcVersion = currentMinecraftVersionName();
		List<PresetKeybindEntry> entries = new ArrayList<>();
		try (BufferedReader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			String line;
			while ((line = r.readLine()) != null) {
				if (line.isBlank() || line.startsWith("#")) continue;
				String[] parts = line.split("\\|", -1);
				if (parts.length < 6) continue;
				entries.add(new PresetKeybindEntry(
					parts[0],
					parts[1],
					parts[2],
					Boolean.parseBoolean(parts[3]),
					Boolean.parseBoolean(parts[4]),
					Boolean.parseBoolean(parts[5])
				));
			}
		}
		return new KeybindPreset(nameHint, PresetFormat.CURRENT_SCHEMA, mcVersion, now, now, entries);
	}

	private static String optString(JsonObject o, String key, String def) {
		JsonElement el = o.get(key);
		return el != null && el.isJsonPrimitive() ? el.getAsString() : def;
	}

	private static int optInt(JsonObject o, String key, int def) {
		JsonElement el = o.get(key);
		return el != null && el.isJsonPrimitive() ? el.getAsInt() : def;
	}

	private static long optLong(JsonObject o, String key, long def) {
		JsonElement el = o.get(key);
		return el != null && el.isJsonPrimitive() ? el.getAsLong() : def;
	}

	private static boolean optBoolean(JsonObject o, String key, boolean def) {
		JsonElement el = o.get(key);
		return el != null && el.isJsonPrimitive() ? el.getAsBoolean() : def;
	}

	private static String currentMinecraftVersionName() {
		try {
			Method m = SharedConstants.class.getMethod("getCurrentVersion");
			Object v = m.invoke(null);
			if (v != null) {
				Method name = v.getClass().getMethod("getName");
				Object n = name.invoke(v);
				if (n != null) return String.valueOf(n);
			}
		} catch (Throwable ignored) {
		}
		return "unknown";
	}
}

