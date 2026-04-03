package com.keybindmanager.ui.screens;

import com.keybindmanager.KeybindManagerMod;
import com.keybindmanager.core.PresetSession;
import com.keybindmanager.ui.notify.PresetNotifications;
import dev.zanjin.keybindmanager.preset.KeybindPreset;
import dev.zanjin.keybindmanager.preset.PresetKeybindIO;
import dev.zanjin.keybindmanager.preset.PresetRepository;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.uku3lig.ukulib.config.screen.CloseableScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Scrollable preset list, details panel, and load / import / export actions.
 */
public final class PresetBrowserScreen extends CloseableScreen {
	private static final int ROW_H = 16;
	private static final int TOP = 36;
	private static final int FOOTER = 56;

	private final PresetRepository repo;
	private List<PresetRepository.PresetMeta> rows = List.of();
	private int scroll;
	private String selectedName;
	private KeybindPreset cachedDetail;
	private String cacheName;
	private Component status = Component.empty();

	private EditBox nameEdit;

	public PresetBrowserScreen(Screen parent) {
		super(Component.literal("Keybind presets"), parent);
		this.repo = KeybindManagerMod.presets();
	}

	@Override
	protected void init() {
		super.init();
		refreshList();

		int split = width / 2;
		int rightX = split + 8;
		int rightW = width - rightX - 12;

		nameEdit = new EditBox(font, rightX, TOP + 72, rightW, 20, Component.literal("Name"));
		nameEdit.setMaxLength(64);
		if (selectedName != null) {
			nameEdit.setValue(selectedName);
			loadDetail();
		}
		addRenderableWidget(nameEdit);

		int bx = Math.max(12, width / 2 - 200);
		int by = height - FOOTER;
		int bw = 78;
		int gap = 4;
		addRenderableWidget(Button.builder(Component.literal("Load"), b -> onLoad()).pos(bx, by).size(bw, 20).build());
		bx += bw + gap;
		addRenderableWidget(Button.builder(Component.literal("Delete"), b -> onDelete()).pos(bx, by).size(bw, 20).build());
		bx += bw + gap;
		addRenderableWidget(Button.builder(Component.literal("Import"), b -> onImport()).pos(bx, by).size(bw, 20).build());
		bx += bw + gap;
		addRenderableWidget(Button.builder(Component.literal("Export"), b -> onExport()).pos(bx, by).size(bw + 12, 20).build());
		bx += bw + 12 + gap;
		addRenderableWidget(Button.builder(Component.literal("Duplicate"), b -> onDuplicate()).pos(bx, by).size(bw + 10, 20).build());

		bx = Math.max(12, width / 2 - 200);
		by += 24;
		addRenderableWidget(Button.builder(Component.literal("Rename"), b -> onRename()).pos(bx, by).size(bw, 20).build());
		bx += bw + gap;
		addRenderableWidget(Button.builder(Component.literal("Refresh"), b -> {
			refreshList();
			status = Component.literal(rows.size() + " presets");
		}).pos(bx, by).size(bw, 20).build());
		bx += bw + gap;
		addRenderableWidget(Button.builder(Component.literal("Advanced…"), b ->
			minecraft.setScreen(new com.keybindmanager.ui.screens.MainKeybindScreen(this))).pos(bx, by).size(bw + 24, 20).build());
		bx += bw + 24 + gap;
		addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).pos(width - 12 - 70, height - FOOTER + 12).size(70, 20).build());
	}

	private void refreshList() {
		try {
			repo.rescanFromDisk();
			repo.persistIndex();
		} catch (IOException ignored) {
		}
		rows = new ArrayList<>(repo.listPresets());
		if (selectedName != null && rows.stream().noneMatch(m -> m.name().equals(selectedName))) {
			selectedName = null;
			cachedDetail = null;
			cacheName = null;
		}
		clampScroll();
	}

	private int listHeight() {
		return height - TOP - FOOTER;
	}

	private int listLeft() {
		return 12;
	}

	private int listWidth() {
		return width / 2 - 24;
	}

	private void clampScroll() {
		int maxScroll = Math.max(0, rows.size() * ROW_H - listHeight());
		if (scroll > maxScroll) scroll = maxScroll;
		if (scroll < 0) scroll = 0;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
		int lx = listLeft();
		int ly = TOP;
		int lw = listWidth();
		int lh = listHeight();
		if (mouseX >= lx && mouseX < lx + lw && mouseY >= ly && mouseY < ly + lh) {
			scroll -= (int) (deltaY * ROW_H);
			clampScroll();
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		double mouseX = event.x();
		double mouseY = event.y();
		int lx = listLeft();
		int ly = TOP;
		int lw = listWidth();
		int lh = listHeight();
		if (event.button() == 0 && mouseX >= lx && mouseX < lx + lw && mouseY >= ly && mouseY < ly + lh) {
			int idx = (int) ((mouseY - ly + scroll) / ROW_H);
			if (idx >= 0 && idx < rows.size()) {
				selectedName = rows.get(idx).name();
				nameEdit.setValue(selectedName);
				loadDetail();
			}
			return true;
		}
		return super.mouseClicked(event, doubled);
	}

	private void loadDetail() {
		if (selectedName == null) {
			cachedDetail = null;
			cacheName = null;
			return;
		}
		if (selectedName.equals(cacheName) && cachedDetail != null) return;
		try {
			cachedDetail = repo.loadPreset(selectedName);
			cacheName = selectedName;
		} catch (IOException e) {
			cachedDetail = null;
			cacheName = selectedName;
			status = Component.literal("Could not read preset: " + e.getMessage());
		}
	}

	private void onLoad() {
		Minecraft c = Minecraft.getInstance();
		if (selectedName == null) {
			status = Component.literal("Select a preset first");
			return;
		}
		PresetSession.applyByName(c, repo, selectedName);
		status = Component.literal("Applied \"" + selectedName + "\"");
	}

	private void onDelete() {
		if (selectedName == null) {
			status = Component.literal("Select a preset first");
			return;
		}
		String n = selectedName;
		try {
			repo.deletePreset(n);
			selectedName = null;
			cachedDetail = null;
			cacheName = null;
			refreshList();
			PresetNotifications.info(Minecraft.getInstance(), "Deleted preset", n);
			status = Component.literal("Deleted \"" + n + "\"");
		} catch (IOException e) {
			status = Component.literal("Delete failed: " + e.getMessage());
		}
	}

	private void onImport() {
		refreshList();
		PresetNotifications.info(Minecraft.getInstance(), "Imported presets", rows.size() + " files in folder");
		status = Component.literal("Scanned folder — " + rows.size() + " presets");
	}

	private void onExport() {
		if (selectedName == null) {
			status = Component.literal("Select a preset to overwrite");
			return;
		}
		Minecraft client = Minecraft.getInstance();
		try {
			var preset = PresetKeybindIO.captureAllKeybindsPreset(selectedName, client);
			repo.savePreset(preset, true);
			loadDetail();
			PresetNotifications.info(client, "Exported controls", "Saved to preset \"" + selectedName + "\"");
			status = Component.literal("Saved current keybinds to \"" + selectedName + "\"");
		} catch (IOException e) {
			status = Component.literal("Export failed: " + e.getMessage());
		}
	}

	private void onDuplicate() {
		if (selectedName == null) {
			status = Component.literal("Select a preset first");
			return;
		}
		String target = nameEdit.getValue().trim();
		if (target.isBlank()) {
			target = repo.uniquePresetName(selectedName + " copy");
		}
		try {
			repo.duplicatePreset(selectedName, target, false);
			refreshList();
			selectedName = target;
			nameEdit.setValue(target);
			loadDetail();
			PresetNotifications.info(Minecraft.getInstance(), "Duplicated preset", target);
			status = Component.literal("Created \"" + target + "\"");
		} catch (IOException e) {
			status = Component.literal("Duplicate failed: " + e.getMessage());
		}
	}

	private void onRename() {
		if (selectedName == null) {
			status = Component.literal("Select a preset first");
			return;
		}
		String newName = nameEdit.getValue().trim();
		if (newName.isBlank() || newName.equals(selectedName)) {
			status = Component.literal("Enter a new name in the box");
			return;
		}
		try {
			repo.renamePreset(selectedName, newName);
			selectedName = newName;
			nameEdit.setValue(newName);
			refreshList();
			loadDetail();
			PresetNotifications.info(Minecraft.getInstance(), "Renamed preset", newName);
			status = Component.literal("Renamed to \"" + newName + "\"");
		} catch (IOException e) {
			status = Component.literal("Rename failed: " + e.getMessage());
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		renderBackground(g, mouseX, mouseY, delta);
		g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
		g.drawCenteredString(font, "Left: preset list  ·  Bottom: Load", width / 2, 22, 0x888888);

		int lx = listLeft();
		int ly = TOP;
		int lw = listWidth();
		int lh = listHeight();
		g.drawString(font, "Your presets (click one)", lx, ly - 12, 0xE0E0E0);
		g.fill(lx - 2, ly - 2, lx + lw + 2, ly + lh + 2, 0x66000000);

		if (rows.isEmpty()) {
			int ty = ly + 8;
			g.drawString(font, "No presets in the folder yet.", lx + 6, ty, 0xAAAAAA);
			ty += 12;
			String folder = repo.presetsDir().toAbsolutePath().toString();
			if (font.width(folder) > lw - 12) {
				folder = folder.substring(0, Math.max(0, Math.min(folder.length(), 48))) + "…";
			}
			g.drawString(font, "Folder:", lx + 6, ty, 0x888888);
			ty += 12;
			g.drawString(font, folder, lx + 6, ty, 0x888888);
			ty += 14;
			g.drawString(font, "Use Legacy UI → Save, or drop", lx + 6, ty, 0x888888);
			ty += 12;
			g.drawString(font, ".json files here, then Import.", lx + 6, ty, 0x888888);
		} else {
			g.enableScissor(lx, ly, lx + lw, ly + lh);
			int first = scroll / ROW_H;
			int y = ly - (scroll % ROW_H);
			for (int i = first; i < rows.size() && y < ly + lh; i++) {
				PresetRepository.PresetMeta m = rows.get(i);
				boolean sel = m.name().equals(selectedName);
				if (sel) {
					g.fill(lx, y, lx + lw, y + ROW_H, 0x44FFFFFF);
				}
				g.drawString(font, m.name(), lx + 4, y + 4, sel ? 0xFFFFA0 : 0xE0E0E0);
				y += ROW_H;
			}
			g.disableScissor();
		}

		int split = width / 2;
		int rx = split + 8;
		g.drawString(font, "Details", rx, TOP, 0xA0A0A0);
		if (selectedName == null) {
			g.drawString(font, "Select a preset on the left.", rx, TOP + 16, 0x808080);
		} else {
			g.drawString(font, "Name: " + selectedName, rx, TOP + 16, 0xE0E0E0);
			if (cachedDetail != null) {
				g.drawString(font, "Keybinds: " + cachedDetail.keybinds().size(), rx, TOP + 30, 0xC0C0C0);
				g.drawString(font, "MC version: " + cachedDetail.minecraftVersion(), rx, TOP + 44, 0x909090);
			} else {
				g.drawString(font, "(Could not load file)", rx, TOP + 30, 0xFF8080);
			}
			g.drawString(font, "Rename / duplicate as:", rx, TOP + 58, 0x909090);
		}

		g.drawCenteredString(font, status, width / 2, height - 18, 0xAAAAAA);
		super.render(g, mouseX, mouseY, delta);
	}
}
