package dev.zanjin.keybindmanager.ui;

import com.keybindmanager.KeybindManagerMod;
import com.keybindmanager.ui.notify.PresetNotifications;
import dev.zanjin.keybindmanager.keybinds.ConflictDetector;
import dev.zanjin.keybindmanager.keybinds.KeyBindingAccess;
import dev.zanjin.keybindmanager.keybinds.PresetApplier;
import dev.zanjin.keybindmanager.preset.KeybindPreset;
import dev.zanjin.keybindmanager.preset.PresetKeybindIO;
import dev.zanjin.keybindmanager.preset.PresetRepository;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.uku3lig.ukulib.config.screen.CloseableScreen;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * First-pass in-game GUI for managing presets.
 */
public final class KeybindManagerScreen extends CloseableScreen {
	private final PresetRepository repo;
	private EditBox presetName;
	private Component status = Component.empty();

	public KeybindManagerScreen(Screen parent) {
		super("keybindmanager.title", parent);
		this.repo = KeybindManagerMod.presets();
	}

	@Override
	protected void init() {
		super.init();

		int x = this.width / 2 - 100;
		int y = 40;

		this.presetName = new EditBox(this.font, x, y, 200, 20, Component.literal("Preset name"));
		this.presetName.setValue("My Preset");
		this.addRenderableWidget(this.presetName);

		y += 28;
		this.addRenderableWidget(Button.builder(Component.literal("Save (all keybinds)"), b -> onSave()).pos(x, y).size(200, 20).build());
		y += 24;
		this.addRenderableWidget(Button.builder(Component.literal("Load (safe apply)"), b -> onLoad()).pos(x, y).size(200, 20).build());
		y += 24;
		this.addRenderableWidget(Button.builder(Component.literal("Open presets folder"), b -> onOpenFolder()).pos(x, y).size(200, 20).build());
		y += 24;
		this.addRenderableWidget(Button.builder(Component.literal("Refresh / Import from folder"), b -> onRefresh()).pos(x, y).size(200, 20).build());
		y += 24;
		this.addRenderableWidget(Button.builder(Component.literal("Delete"), b -> onDelete()).pos(x, y).size(200, 20).build());
		y += 24;
		this.addRenderableWidget(Button.builder(Component.literal("List presets (chat)"), b -> onListToChat()).pos(x, y).size(200, 20).build());

		y += 28;
		this.addRenderableWidget(Button.builder(Component.literal("Preset browser…"), b ->
			Minecraft.getInstance().setScreen(new com.keybindmanager.ui.screens.PresetBrowserScreen(this))).pos(x, y).size(200, 20).build());

		y += 28;
		for (int row = 0; row < 4; row++) {
			int s1 = row * 2 + 1;
			int s2 = row * 2 + 2;
			this.addRenderableWidget(Button.builder(Component.literal("Slot " + s1), b -> onAssignHotkey(s1)).pos(x, y).size(98, 20).build());
			this.addRenderableWidget(Button.builder(Component.literal("Slot " + s2), b -> onAssignHotkey(s2)).pos(x + 102, y).size(98, 20).build());
			y += 24;
		}
	}

	@Override
	public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		this.renderBackground(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFFFF);
		graphics.drawCenteredString(this.font, status, this.width / 2, this.height - 30, 0xAAAAAA);
		super.render(graphics, mouseX, mouseY, delta);
	}

	private void onSave() {
		Minecraft client = Minecraft.getInstance();
		String name = presetName.getValue().trim();
		if (name.isBlank()) {
			status = Component.literal("Preset name is empty");
			return;
		}
		try {
			KeybindPreset preset = PresetKeybindIO.captureAllKeybindsPreset(name, client);
			repo.savePreset(preset, true);
			status = Component.literal("Saved \"" + name + "\" (" + preset.keybinds().size() + " keybinds)");
		} catch (IOException e) {
			status = Component.literal("Save failed: " + e.getMessage());
		}
	}

	private void onLoad() {
		Minecraft client = Minecraft.getInstance();
		String name = presetName.getValue().trim();
		if (name.isBlank()) {
			status = Component.literal("Preset name is empty");
			return;
		}
		try {
			KeybindPreset preset = repo.loadPreset(name);
			KeyMapping[] all = KeyBindingAccess.getAllKeyBindings(client.options);
			List<ConflictDetector.Conflict> conflicts = ConflictDetector.detectConflicts(preset.keybinds(), all);

			long vsModded = conflicts.stream().filter(c -> c.type() == ConflictDetector.ConflictType.VANILLA_VS_MODDED).count();
			long vsVanilla = conflicts.stream().filter(c -> c.type() == ConflictDetector.ConflictType.VANILLA_VS_VANILLA).count();

			PresetApplier.ApplyResult result = PresetApplier.apply(client, preset.keybinds());
			PresetNotifications.presetLoaded(client, name, result);
			status = Component.literal("Applied \"" + name + "\". Conflicts: " + vsVanilla + " vanilla-owned, " + vsModded + " modded. Applied=" + result.applied() + ", Missing=" + result.skippedMissing());
		} catch (IOException e) {
			status = Component.literal("Load failed: " + e.getMessage());
		}
	}

	private void onOpenFolder() {
		try {
			Path dir = repo.presetsDir();
			if (Desktop.isDesktopSupported()) {
				Desktop.getDesktop().open(dir.toFile());
				status = Component.literal("Opened presets folder");
			} else {
				status = Component.literal("Desktop integration not supported on this platform");
			}
		} catch (Exception e) {
			status = Component.literal("Failed to open folder (see logs)");
		}
	}

	private void onRefresh() {
		try {
			repo.rescanFromDisk();
			repo.persistIndex();
			status = Component.literal("Imported presets from folder (" + repo.listPresets().size() + " total)");
		} catch (IOException e) {
			status = Component.literal("Refresh failed: " + e.getMessage());
		}
	}

	private void onDelete() {
		String name = presetName.getValue().trim();
		if (name.isBlank()) {
			status = Component.literal("Preset name is empty");
			return;
		}
		try {
			repo.deletePreset(name);
			status = Component.literal("Deleted \"" + name + "\"");
		} catch (IOException e) {
			status = Component.literal("Delete failed: " + e.getMessage());
		}
	}

	private void onListToChat() {
		Minecraft client = Minecraft.getInstance();
		var presets = repo.listPresets();
		client.gui.getChat().addMessage(Component.literal("[KeybindManager] Presets: " + presets.size()));
		for (PresetRepository.PresetMeta meta : presets) {
			client.gui.getChat().addMessage(Component.literal("- " + meta.name()));
		}
		status = Component.literal("Listed " + presets.size() + " presets in chat");
	}

	private void onAssignHotkey(int slot) {
		String name = presetName.getValue().trim();
		if (name.isBlank()) {
			status = Component.literal("Preset name is empty");
			return;
		}
		KeybindManagerMod.hotkeys().setHotkeyPreset(slot, name);
		status = Component.literal("Assigned \"" + name + "\" to quick slot " + slot + " (bind a key in Controls)");
	}
}

