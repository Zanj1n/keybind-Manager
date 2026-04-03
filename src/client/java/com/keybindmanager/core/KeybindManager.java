package com.keybindmanager.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.keybindmanager.backup.BackupManager;
import com.keybindmanager.input.KeyCodeResolver;
import com.keybindmanager.profile.ProfileImportValidator;
import com.keybindmanager.profile.json.KeybindEntryJson;
import com.keybindmanager.profile.json.ProfileDocumentV2;
import com.keybindmanager.profile.json.ProfileJson;
import dev.zanjin.keybindmanager.keybinds.PresetApplier;
import dev.zanjin.keybindmanager.preset.KeybindPreset;
import dev.zanjin.keybindmanager.preset.PresetKeybindEntry;
import dev.zanjin.keybindmanager.preset.PresetKeybindIO;
import dev.zanjin.keybindmanager.preset.PresetRepository;
import net.minecraft.client.Minecraft;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Central coordinator: v2 JSON import/export, dry-run, backup-before-import, apply to game key mappings.
 */
public final class KeybindManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final BackupManager backupManager;
	private final com.keybindmanager.profile.ProfileManager profileManager;
	private final PresetRepository legacyPresetRepository;

	public KeybindManager(BackupManager backupManager, com.keybindmanager.profile.ProfileManager profileManager, PresetRepository legacyPresetRepository) {
		this.backupManager = backupManager;
		this.profileManager = profileManager;
		this.legacyPresetRepository = legacyPresetRepository;
	}

	/**
	 * Parses and validates a v2 JSON file without modifying the game.
	 *
	 * @param path file path
	 * @return validation result
	 */
	public ProfileImportValidator.ValidationResult dryRun(Path path) {
		try {
			ProfileDocumentV2 doc = parseDocument(path);
			return dryRun(doc);
		} catch (Exception e) {
			return new ProfileImportValidator.ValidationResult(false, List.of("Parse error: " + e.getMessage()));
		}
	}

	/**
	 * Validates an in-memory document (e.g. decoded from a share code).
	 */
	public ProfileImportValidator.ValidationResult dryRun(ProfileDocumentV2 doc) {
		return ProfileImportValidator.validate(doc);
	}

	/**
	 * Imports a v2 document: optional backup, then applies the first profile's keybinds (highest priority first if sorted).
	 *
	 * @param path           json path
	 * @param createBackup   if true, snapshot current keybinds before apply
	 * @param profileId      profile id to apply, or null for first profile
	 * @return apply result summary
	 */
	public ApplySummary importV2(Path path, boolean createBackup, String profileId) throws Exception {
		return importV2(parseDocument(path), createBackup, profileId);
	}

	/**
	 * Imports a parsed v2 document (file, share code, etc.).
	 */
	public ApplySummary importV2(ProfileDocumentV2 doc, boolean createBackup, String profileId) throws Exception {
		var validation = ProfileImportValidator.validate(doc);
		if (!validation.ok()) {
			throw new IllegalArgumentException(String.join("; ", validation.errors()));
		}
		if (createBackup) {
			backupManager.createBackup("pre-import");
		}
		ProfileJson chosen = selectProfile(doc, profileId);
		if (chosen == null) {
			throw new IllegalArgumentException("No profile to apply");
		}
		List<PresetKeybindEntry> entries = toPresetEntries(chosen);
		Minecraft client = Minecraft.getInstance();
		var result = PresetApplier.apply(client, entries);
		return new ApplySummary(result.applied(), result.skippedInvalid(), result.skippedMissing(), chosen.id, entries.size());
	}

	public record ApplySummary(int applied, int skippedInvalid, int skippedMissing, String profileId, int totalEntries) {}

	private static ProfileJson selectProfile(ProfileDocumentV2 doc, String profileId) {
		if (doc.profiles == null || doc.profiles.isEmpty()) return null;
		if (profileId != null && !profileId.isBlank()) {
			for (ProfileJson p : doc.profiles) {
				if (p != null && profileId.equals(p.id)) return p;
			}
		}
		return doc.profiles.get(0);
	}

	/**
	 * Exports current keybinds as a v2-compatible JSON file (single profile wrapper).
	 *
	 * @param path output path
	 */
	/**
	 * Snapshot of current keybinds as a v2 document (same data as file export).
	 */
	public ProfileDocumentV2 buildCurrentDocument() throws Exception {
		Minecraft client = Minecraft.getInstance();
		KeybindPreset preset = PresetKeybindIO.captureAllKeybindsPreset("exported", client);
		ProfileDocumentV2 doc = new ProfileDocumentV2();
		doc.version = "2.0";
		doc.minecraft_version = com.keybindmanager.compat.VersionAdapter.getMinecraftVersionName();
		ProfileJson p = new ProfileJson();
		p.id = "exported";
		p.name = "Exported";
		p.priority = 0;
		p.conditions = new com.keybindmanager.profile.json.ProfileConditionsJson();
		for (PresetKeybindEntry e : preset.keybinds()) {
			KeybindEntryJson k = new KeybindEntryJson();
			k.action = e.translationKey();
			k.key = shortNameFromKeyCode(e.keyCode());
			k.type = e.keyCode().contains("mouse") ? "mouse" : "keyboard";
			k.modifiers = new ArrayList<>();
			if (e.ctrl()) k.modifiers.add("ctrl");
			if (e.shift()) k.modifiers.add("shift");
			if (e.alt()) k.modifiers.add("alt");
			k.behavior = "hold";
			p.keybinds.add(k);
		}
		doc.profiles.add(p);
		return doc;
	}

	public void exportCurrentV2(Path path) throws Exception {
		ProfileDocumentV2 doc = buildCurrentDocument();
		Files.createDirectories(path.getParent());
		try (var w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
			GSON.toJson(doc, w);
		}
	}

	private static String shortNameFromKeyCode(String keyCode) {
		if (keyCode == null) return "UNKNOWN";
		if (keyCode.startsWith("key.keyboard.")) {
			String rest = keyCode.substring("key.keyboard.".length());
			if (rest.length() == 1) return rest.toUpperCase(Locale.ROOT);
			return rest.toUpperCase(Locale.ROOT);
		}
		if (keyCode.startsWith("key.mouse.")) {
			return restMouse(keyCode);
		}
		return keyCode;
	}

	private static String restMouse(String keyCode) {
		String r = keyCode.substring("key.mouse.".length());
		return switch (r) {
			case "left" -> "MOUSE1";
			case "right" -> "MOUSE2";
			case "middle" -> "MOUSE3";
			default -> "MOUSE_" + r.toUpperCase(Locale.ROOT);
		};
	}

	public static ProfileDocumentV2 parseDocument(Path path) throws Exception {
		try (BufferedReader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			ProfileDocumentV2 doc = GSON.fromJson(r, ProfileDocumentV2.class);
			if (doc == null) throw new IllegalArgumentException("Empty document");
			return doc;
		}
	}

	public static ProfileDocumentV2 parseDocumentString(String json) throws Exception {
		if (json == null || json.isBlank()) {
			throw new IllegalArgumentException("Empty JSON");
		}
		ProfileDocumentV2 doc = GSON.fromJson(json, ProfileDocumentV2.class);
		if (doc == null) throw new IllegalArgumentException("Empty document");
		return doc;
	}

	public static List<PresetKeybindEntry> toPresetEntries(ProfileJson profile) {
		List<PresetKeybindEntry> out = new ArrayList<>();
		if (profile == null || profile.keybinds == null) return out;
		for (KeybindEntryJson kb : profile.keybinds) {
			if (kb == null || kb.action == null) continue;
			String keyCode = KeyCodeResolver.toKeyCodeString(kb.key != null ? kb.key : "", kb.type != null ? kb.type : "keyboard");
			boolean ctrl = kb.modifiers != null && kb.modifiers.stream().anyMatch(m -> m.equalsIgnoreCase("ctrl") || m.equalsIgnoreCase("control"));
			boolean shift = kb.modifiers != null && kb.modifiers.stream().anyMatch(m -> m.equalsIgnoreCase("shift"));
			boolean alt = kb.modifiers != null && kb.modifiers.stream().anyMatch(m -> m.equalsIgnoreCase("alt"));
			String category = "minecraft:misc";
			out.add(new PresetKeybindEntry(kb.action, category, keyCode, ctrl, shift, alt));
		}
		return out;
	}

	private static String kk(String k) {
		return k == null ? "" : k;
	}

	public PresetRepository legacyPresets() {
		return legacyPresetRepository;
	}
}
