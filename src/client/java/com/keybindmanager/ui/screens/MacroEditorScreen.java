package com.keybindmanager.ui.screens;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.keybindmanager.KeybindManagerMod;
import com.keybindmanager.core.ConfigPaths;
import com.keybindmanager.profile.json.MacroJson;
import com.keybindmanager.profile.json.MacroStepJson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.uku3lig.ukulib.config.screen.CloseableScreen;

import java.awt.Desktop;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

/**
 * Edit macro JSON, load/save under {@link ConfigPaths#macrosDir()}, run via {@link com.keybindmanager.macro.engine.MacroEngine}.
 */
public final class MacroEditorScreen extends CloseableScreen {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private EditBox fileName;
	private MultiLineEditBox jsonBox;
	/** Survives {@link #init()} re-runs (resize, etc.); synced from the editor via listener. */
	private String macroDraft;
	private Component status = Component.literal("");

	public MacroEditorScreen(Screen parent) {
		super(Component.literal("Advanced Keybind Manager — Macros"), parent);
	}

	@Override
	protected void init() {
		super.init();
		int x = width / 2 - 160;
		int y = 28;
		fileName = new EditBox(font, x, y, 220, 20, Component.literal("file id (.json added)"));
		fileName.setMaxLength(128);
		fileName.setValue("my_macro");
		addRenderableWidget(fileName);
		addRenderableWidget(Button.builder(Component.literal("Load"), b -> onLoad()).pos(x + 225, y - 1).size(95, 20).build());

		y += 26;
		jsonBox = MultiLineEditBox.builder()
			.setX(x)
			.setY(y)
			.setPlaceholder(Component.literal("{ \"id\": \"...\", \"steps\": [ ... ] }"))
			.build(font, 320, 120, Component.empty());
		jsonBox.setCharacterLimit(32000);
		if (macroDraft == null) macroDraft = defaultMacroJson();
		jsonBox.setValue(macroDraft);
		jsonBox.setValueListener(s -> macroDraft = s);
		addRenderableWidget(jsonBox);

		y += 126;
		addRenderableWidget(Button.builder(Component.literal("Save to file"), b -> onSave()).pos(x, y).size(155, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Validate JSON"), b -> onValidate()).pos(x + 165, y).size(155, 20).build());

		y += 24;
		addRenderableWidget(Button.builder(Component.literal("Run macro"), b -> onRun()).pos(x, y).size(155, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Stop macro"), b -> onStop()).pos(x + 165, y).size(155, 20).build());

		y += 24;
		addRenderableWidget(Button.builder(Component.literal("Demo: jump x3"), b -> onRunDemo()).pos(x, y).size(155, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Open macros folder"), b -> onOpenFolder()).pos(x + 165, y).size(155, 20).build());

		y += 28;
		addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).pos(x, y).size(320, 20).build());
	}

	private static String defaultMacroJson() {
		MacroJson demo = new MacroJson();
		demo.id = "demo_jump";
		demo.name = "Demo jump x3";
		demo.interrupt_on_move = true;
		demo.interrupt_on_damage = true;
		demo.steps = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			MacroStepJson s = new MacroStepJson();
			s.type = "key";
			s.action = "key.jump";
			s.delay_ms = 0;
			demo.steps.add(s);
			MacroStepJson w = new MacroStepJson();
			w.type = "wait";
			w.delay_ms = 150;
			demo.steps.add(w);
		}
		return GSON.toJson(demo);
	}

	private Path macroPath() {
		String name = fileName.getValue().trim();
		if (name.isEmpty()) name = "macro";
		if (!name.endsWith(".json")) name = name + ".json";
		return ConfigPaths.macrosDir().resolve(name);
	}

	private void onLoad() {
		try {
			Path p = macroPath();
			if (!Files.isRegularFile(p)) {
				status = Component.literal("No file: " + p);
				return;
			}
			String text = Files.readString(p, StandardCharsets.UTF_8);
			macroDraft = text;
			jsonBox.setValue(text);
			status = Component.literal("Loaded " + p.getFileName());
		} catch (Exception e) {
			status = Component.literal("Load failed: " + e.getMessage());
		}
	}

	private void onSave() {
		try {
			macroDraft = jsonBox.getValue();
			Path p = macroPath();
			Files.createDirectories(p.getParent());
			Files.writeString(p, macroDraft, StandardCharsets.UTF_8);
			status = Component.literal("Saved " + p.toAbsolutePath());
		} catch (Exception e) {
			status = Component.literal("Save failed: " + e.getMessage());
		}
	}

	private void onValidate() {
		try {
			parseMacroOrThrow();
			status = Component.literal("JSON OK");
		} catch (Exception e) {
			status = Component.literal("Invalid: " + e.getMessage());
		}
	}

	private MacroJson parseMacroOrThrow() {
		macroDraft = jsonBox.getValue();
		MacroJson m = GSON.fromJson(macroDraft, MacroJson.class);
		if (m == null || m.steps == null || m.steps.isEmpty()) {
			throw new IllegalArgumentException("Macro needs at least one step");
		}
		return m;
	}

	private void onRun() {
		try {
			MacroJson m = parseMacroOrThrow();
			KeybindManagerMod.macroEngine().startMacro(m, Minecraft.getInstance());
			status = Component.literal("Running — Stop or wait for finish");
		} catch (Exception e) {
			status = Component.literal("Run failed: " + e.getMessage());
		}
	}

	private void onRunDemo() {
		macroDraft = defaultMacroJson();
		jsonBox.setValue(macroDraft);
		onRun();
	}

	private void onStop() {
		KeybindManagerMod.macroEngine().stopMacro();
		status = Component.literal("Stopped");
	}

	private void onOpenFolder() {
		try {
			if (Desktop.isDesktopSupported()) {
				Desktop.getDesktop().open(ConfigPaths.macrosDir().toFile());
				status = Component.literal("Opened macros folder");
			} else {
				status = Component.literal("Desktop API not available");
			}
		} catch (Exception e) {
			status = Component.literal("Open failed: " + e.getMessage());
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		renderBackground(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
		graphics.drawString(font, Component.literal("File (under config/keybindmanager/macros/)"), width / 2 - 160, 18, 0xA0A0A0);
		graphics.drawCenteredString(font, status, width / 2, height - 18, 0xAAAAAA);
		super.render(graphics, mouseX, mouseY, delta);
	}
}
