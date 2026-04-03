package com.keybindmanager.ui.screens;

import com.keybindmanager.KeybindManagerMod;
import com.keybindmanager.core.ConfigPaths;
import com.keybindmanager.core.KeybindManager;
import dev.zanjin.keybindmanager.ui.KeybindManagerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.uku3lig.ukulib.config.screen.CloseableScreen;

import java.awt.Desktop;
import java.nio.file.Path;

/**
 * Primary Advanced Keybind Manager screen: import/export v2, backups, link to legacy preset UI.
 */
public final class MainKeybindScreen extends CloseableScreen {
	private EditBox importPath;
	private EditBox profileId;
	private EditBox exportPath;
	private Component status = Component.empty();

	public MainKeybindScreen(Screen parent) {
		super(Component.literal("Advanced Keybind Manager"), parent);
	}

	@Override
	protected void init() {
		super.init();
		int x = width / 2 - 160;
		int y = 36;
		importPath = new EditBox(font, x, y, 320, 20, Component.literal("Import path (.json)"));
		importPath.setMaxLength(1024);
		importPath.setValue(ConfigPaths.profilesDir().toAbsolutePath().toString() + "\\import.json");
		addRenderableWidget(importPath);

		y += 26;
		profileId = new EditBox(font, x, y, 320, 20, Component.literal("Profile id (blank = first)"));
		addRenderableWidget(profileId);

		y += 28;
		addRenderableWidget(Button.builder(Component.literal("Preset browser"), b ->
			Minecraft.getInstance().setScreen(new PresetBrowserScreen(this))).pos(x, y).size(155, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Dry-run validate"), b -> onDryRun()).pos(x + 165, y).size(155, 20).build());

		y += 24;
		addRenderableWidget(Button.builder(Component.literal("Import (backup + apply)"), b -> onImport()).pos(x, y).size(320, 20).build());

		y += 24;
		addRenderableWidget(Button.builder(Component.literal("Export current → v2 JSON"), b -> onExport()).pos(x, y).size(320, 20).build());

		y += 24;
		exportPath = new EditBox(font, x, y, 320, 20, Component.literal("v2 export file path"));
		exportPath.setMaxLength(2048);
		exportPath.setValue(ConfigPaths.profilesDir().resolve("export-current.json").toAbsolutePath().toString());
		addRenderableWidget(exportPath);

		y += 26;
		addRenderableWidget(Button.builder(Component.literal("Open profiles folder"), b -> onOpen(ConfigPaths.profilesDir())).pos(x, y).size(155, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Open backups folder"), b -> onOpen(KeybindManagerMod.backupManager().backupsDir())).pos(x + 165, y).size(155, 20).build());

		y += 28;
		addRenderableWidget(Button.builder(Component.literal("Browse keybinds (conflicts)"), b -> onKeybindList()).pos(x, y).size(155, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Macro editor"), b -> onMacro()).pos(x + 165, y).size(155, 20).build());

		y += 24;
		addRenderableWidget(Button.builder(Component.literal("Share code (copy / paste import)"), b -> onShareCode()).pos(x, y).size(320, 20).build());

		y += 24;
		addRenderableWidget(Button.builder(Component.literal("Legacy presets UI"), b -> onLegacy()).pos(x, y).size(320, 20).build());
	}

	private void onDryRun() {
		try {
			Path p = Path.of(importPath.getValue().trim());
			var r = KeybindManagerMod.keybindManager().dryRun(p);
			status = Component.literal(r.ok() ? "OK — validation passed" : "Invalid: " + String.join("; ", r.errors()));
		} catch (Exception e) {
			status = Component.literal("Dry-run error: " + e.getMessage());
		}
	}

	private void onImport() {
		try {
			Path p = Path.of(importPath.getValue().trim());
			String pid = profileId.getValue().trim();
			KeybindManager.ApplySummary s = KeybindManagerMod.keybindManager().importV2(p, true, pid.isBlank() ? null : pid);
			status = Component.literal("Applied profile " + s.profileId() + ": " + s.applied() + " / " + s.totalEntries() + " (missing " + s.skippedMissing() + ")");
		} catch (Exception e) {
			status = Component.literal("Import failed: " + e.getMessage());
		}
	}

	private void onExport() {
		try {
			Path out = Path.of(exportPath.getValue().trim());
			KeybindManagerMod.keybindManager().exportCurrentV2(out);
			status = Component.literal("Exported to " + out.toAbsolutePath());
		} catch (Exception e) {
			status = Component.literal("Export failed: " + e.getMessage());
		}
	}

	private void onOpen(Path dir) {
		try {
			if (Desktop.isDesktopSupported()) {
				Desktop.getDesktop().open(dir.toFile());
				status = Component.literal("Opened folder");
			} else {
				status = Component.literal("Desktop API not available");
			}
		} catch (Exception e) {
			status = Component.literal("Open failed: " + e.getMessage());
		}
	}

	private void onKeybindList() {
		Minecraft.getInstance().setScreen(new KeybindListScreen(this));
	}

	private void onLegacy() {
		Minecraft.getInstance().setScreen(new KeybindManagerScreen(this));
	}

	private void onMacro() {
		Minecraft.getInstance().setScreen(new MacroEditorScreen(this));
	}

	private void onShareCode() {
		Minecraft.getInstance().setScreen(new ShareCodeScreen(this));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		renderBackground(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
		graphics.drawString(font, Component.literal("Profile JSON (v2)"), width / 2 - 160, 24, 0xA0A0A0);
		graphics.drawCenteredString(font, status, width / 2, height - 28, 0xAAAAAA);
		super.render(graphics, mouseX, mouseY, delta);
	}
}
