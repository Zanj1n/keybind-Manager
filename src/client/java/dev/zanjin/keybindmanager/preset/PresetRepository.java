package dev.zanjin.keybindmanager.preset;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.keybindmanager.util.IoUtil;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Manages storage and indexing of presets on disk.
 */
public final class PresetRepository {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path presetsDir;
	private final Path indexPath;
	private final Map<String, PresetMeta> index = new HashMap<>();

	public PresetRepository(Path presetsDir) {
		this.presetsDir = presetsDir;
		this.indexPath = presetsDir.resolve("index.json");
	}

	public Path presetsDir() {
		return presetsDir;
	}

	public List<PresetMeta> listPresets() {
		return index.values().stream()
			.sorted(Comparator.comparing(PresetMeta::name, String.CASE_INSENSITIVE_ORDER))
			.toList();
	}

	public Optional<PresetMeta> find(String name) {
		return Optional.ofNullable(index.get(name));
	}

	public void loadIndexSilently() {
		try {
			loadIndex();
		} catch (Exception ignored) {
			index.clear();
		}
	}

	public void loadIndex() throws IOException {
		index.clear();
		if (!Files.exists(indexPath)) {
			rescanFromDisk();
			return;
		}
		try (BufferedReader r = Files.newBufferedReader(indexPath, StandardCharsets.UTF_8)) {
			var root = JsonParser.parseReader(r).getAsJsonObject();
			JsonArray arr = root.has("presets") ? root.getAsJsonArray("presets") : new JsonArray();
			for (var el : arr) {
				if (!el.isJsonObject()) continue;
				var o = el.getAsJsonObject();
				String name = optString(o, "name", null);
				String file = optString(o, "file", null);
				long updated = optLong(o, "updatedAtEpochMs", 0L);
				if (name == null || file == null) continue;
				index.put(name, new PresetMeta(name, file, updated));
			}
		}

		// Also pick up any presets dropped into the folder manually.
		rescanFromDisk();
	}

	/**
	 * Scans the presets directory for JSON/TXT files and ensures they appear in the index.
	 *
	 * <p>This is the primary import mechanism: users can drop presets into the folder, hit refresh,
	 * and then load by name.
	 */
	public void rescanFromDisk() throws IOException {
		Files.createDirectories(presetsDir);

		try (DirectoryStream<Path> stream = Files.newDirectoryStream(presetsDir)) {
			for (Path p : stream) {
				String file = p.getFileName().toString();
				if (file.equalsIgnoreCase("index.json")) continue;
				if (file.endsWith(".json")) {
					// Import presets by filename so every file appears, even if JSON "name" fields collide.
					String name = file.substring(0, file.length() - ".json".length());
					index.put(name, new PresetMeta(name, file, safeLastModifiedMs(p)));
				} else if (file.endsWith(".txt")) {
					String name = file.substring(0, file.length() - ".txt".length());
					index.put(name, new PresetMeta(name, file, safeLastModifiedMs(p)));
				}
			}
		}
	}

	private static long safeLastModifiedMs(Path p) {
		try {
			return Files.getLastModifiedTime(p).toMillis();
		} catch (IOException ignored) {
			return 0L;
		}
	}

	public void persistIndex() throws IOException {
		Files.createDirectories(presetsDir);
		JsonObject root = new JsonObject();
		JsonArray arr = new JsonArray();
		for (PresetMeta meta : listPresets()) {
			JsonObject o = new JsonObject();
			o.addProperty("name", meta.name());
			o.addProperty("file", meta.file());
			o.addProperty("updatedAtEpochMs", meta.updatedAtEpochMs());
			arr.add(o);
		}
		root.add("presets", arr);

		Path tmp = presetsDir.resolve("index.json.tmp");
		try (BufferedWriter w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
			GSON.toJson(root, w);
		}
		IoUtil.moveReplacing(tmp, indexPath);
	}

	public Path presetFilePath(String presetName) {
		String safe = sanitizeFileComponent(presetName);
		return presetsDir.resolve(safe + ".json");
	}

	public void savePreset(KeybindPreset preset, boolean allowOverwrite) throws IOException {
		Files.createDirectories(presetsDir);
		Path path = presetFilePath(preset.name());
		if (!allowOverwrite && Files.exists(path)) {
			throw new IOException("Preset already exists: " + preset.name());
		}

		Path tmp = presetsDir.resolve(sanitizeFileComponent(preset.name()) + ".json.tmp");
		PresetKeybindIO.writeJson(tmp, preset);
		IoUtil.moveReplacing(tmp, path);

		index.put(preset.name(), new PresetMeta(preset.name(), path.getFileName().toString(), Instant.now().toEpochMilli()));
		persistIndex();
	}

	public KeybindPreset loadPreset(String name) throws IOException {
		PresetMeta meta = index.get(name);
		Path path = meta != null ? presetsDir.resolve(meta.file()) : presetFilePath(name);

		if (Files.exists(path) && path.toString().endsWith(".json")) {
			return PresetKeybindIO.readJson(path);
		}

		Path txt = presetsDir.resolve(sanitizeFileComponent(name) + ".txt");
		if (Files.exists(txt)) {
			return PresetKeybindIO.readTxt(txt, name);
		}

		throw new IOException("Preset not found: " + name);
	}

	public void deletePreset(String name) throws IOException {
		PresetMeta meta = index.remove(name);
		if (meta != null) {
			Files.deleteIfExists(presetsDir.resolve(meta.file()));
		} else {
			Files.deleteIfExists(presetFilePath(name));
			Files.deleteIfExists(presetsDir.resolve(sanitizeFileComponent(name) + ".txt"));
		}
		persistIndex();
	}

	/**
	 * Renames a preset on disk and in the index. The on-disk file becomes {@code <newName>.json}.
	 */
	public void renamePreset(String oldName, String newName) throws IOException {
		String o = oldName != null ? oldName.trim() : "";
		String n = newName != null ? newName.trim() : "";
		if (o.isBlank() || n.isBlank()) throw new IOException("Invalid preset name");
		if (o.equals(n)) return;
		PresetMeta meta = index.get(o);
		if (meta == null) throw new IOException("Preset not found: " + o);
		if (index.containsKey(n)) throw new IOException("A preset named \"" + n + "\" already exists");

		Path oldPath = presetsDir.resolve(meta.file());
		if (!Files.exists(oldPath)) throw new IOException("Preset file missing: " + meta.file());

		String safeNew = sanitizeFileComponent(n) + ".json";
		Path newPath = presetsDir.resolve(safeNew);
		Files.move(oldPath, newPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

		index.remove(o);
		index.put(n, new PresetMeta(n, safeNew, Instant.now().toEpochMilli()));
		persistIndex();
	}

	/**
	 * Copies a preset to a new name (new file). Fails if {@code newName} already exists.
	 */
	public void duplicatePreset(String sourceName, String newName, boolean allowOverwrite) throws IOException {
		String s = sourceName != null ? sourceName.trim() : "";
		String n = newName != null ? newName.trim() : "";
		if (s.isBlank() || n.isBlank()) throw new IOException("Invalid preset name");
		KeybindPreset preset = loadPreset(s);
		KeybindPreset copy = new KeybindPreset(
			n,
			preset.schemaVersion(),
			preset.minecraftVersion(),
			preset.createdAtEpochMs(),
			Instant.now().toEpochMilli(),
			preset.keybinds()
		);
		savePreset(copy, allowOverwrite);
	}

	/**
	 * Returns a name like {@code base}, or {@code base (2)}, {@code base (3)}, … that is not yet in the index.
	 */
	public String uniquePresetName(String base) {
		String b = sanitizeFileComponent(base);
		if (!index.containsKey(b)) return b;
		for (int i = 2; i < 1000; i++) {
			String candidate = b + " (" + i + ")";
			if (!index.containsKey(candidate)) return candidate;
		}
		return b + "_" + System.currentTimeMillis();
	}

	public static String sanitizeFileComponent(String s) {
		if (s == null || s.isBlank()) return "preset";
		String out = s.trim()
			.replaceAll("[\\\\/:*?\"<>|]+", "_")
			.replaceAll("\\s+", " ");
		if (out.length() > 64) out = out.substring(0, 64).trim();
		if (out.isBlank()) return "preset";
		return out;
	}

	private static String optString(JsonObject o, String key, String def) {
		var el = o.get(key);
		return el != null && el.isJsonPrimitive() ? el.getAsString() : def;
	}

	private static long optLong(JsonObject o, String key, long def) {
		var el = o.get(key);
		return el != null && el.isJsonPrimitive() ? el.getAsLong() : def;
	}

	/**
	 * Lightweight index record.
	 *
	 * @param name preset name
	 * @param file filename within the presets directory
	 * @param updatedAtEpochMs last update timestamp
	 */
	public record PresetMeta(String name, String file, long updatedAtEpochMs) {}
}

