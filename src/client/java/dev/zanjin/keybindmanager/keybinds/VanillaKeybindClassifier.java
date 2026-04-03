package dev.zanjin.keybindmanager.keybinds;

import net.minecraft.client.KeyMapping;

import java.util.Set;

/**
 * Classifies keybinds into vanilla-owned vs modded according to the project definition.
 */
public final class VanillaKeybindClassifier {
	private static final Set<String> VANILLA_CATEGORIES = Set.of(
		"minecraft:movement",
		"minecraft:gameplay",
		"minecraft:inventory",
		"minecraft:creative",
		"minecraft:multiplayer",
		"minecraft:ui",
		"minecraft:misc",
		"minecraft:debug"
	);

	private VanillaKeybindClassifier() {}

	/**
	 * Returns true if the provided keymapping is considered "vanilla-owned" and therefore eligible
	 * for save/load operations.
	 *
	 * <p>Definition:
	 * - namespace is {@code minecraft}, OR
	 * - category belongs to a vanilla category.
	 *
	 * @param keyBinding keymapping
	 * @return whether the keymapping is vanilla-owned
	 */
	public static boolean isVanillaOwned(KeyMapping keyBinding) {
		if (keyBinding == null) return false;

		var category = keyBinding.getCategory();
		if (category != null && VANILLA_CATEGORIES.contains(String.valueOf(category.id()))) {
			return true;
		}

		String ns = namespaceFromTranslationKey(KeyMappingCompat.id(keyBinding));
		return "minecraft".equals(ns);
	}

	/**
	 * Attempts to infer a namespace from a keymapping id/translation key.
	 *
	 * @param translationKey id / translation key
	 * @return inferred namespace, defaulting to {@code minecraft}
	 */
	public static String namespaceFromTranslationKey(String translationKey) {
		if (translationKey == null) return "minecraft";
		if (!translationKey.startsWith("key.")) return "minecraft";
		String rest = translationKey.substring("key.".length());
		int firstDot = rest.indexOf('.');
		if (firstDot < 0) return "minecraft";
		return rest.substring(0, firstDot);
	}
}

