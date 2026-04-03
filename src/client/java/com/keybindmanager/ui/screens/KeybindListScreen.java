package com.keybindmanager.ui.screens;

import com.keybindmanager.ui.conflict.KeybindConflictService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.uku3lig.ukulib.config.screen.CloseableScreen;

import java.util.List;

/**
 * Searchable list of all keybinds with green / yellow / red conflict highlighting.
 */
public final class KeybindListScreen extends CloseableScreen {
	private static final int ROW_H = 14;
	private static final int LIST_TOP = 56;
	private static final int LIST_PAD = 20;

	private EditBox search;
	private List<KeybindConflictService.Row> allRows = List.of();
	private List<KeybindConflictService.Row> visibleRows = List.of();
	private int scrollPixels;
	private Component status = Component.empty();

	public KeybindListScreen(Screen parent) {
		super(Component.literal("Keybinds — conflicts"), parent);
	}

	@Override
	protected void init() {
		super.init();
		int w = Math.min(420, width - LIST_PAD * 2);
		int x = width / 2 - w / 2;
		search = new EditBox(font, x, 28, w, 20, Component.literal("Search"));
		search.setMaxLength(256);
		search.setResponder(s -> {
			visibleRows = KeybindConflictService.filter(allRows, s);
			clampScroll();
		});
		addRenderableWidget(search);

		addRenderableWidget(Button.builder(Component.literal("Refresh"), b -> refresh()).pos(x, height - 30).size(100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).pos(x + w - 100, height - 30).size(100, 20).build());

		refresh();
	}

	private void refresh() {
		allRows = KeybindConflictService.buildRows(Minecraft.getInstance());
		visibleRows = KeybindConflictService.filter(allRows, search != null ? search.getValue() : "");
		clampScroll();
		status = Component.literal(visibleRows.size() + " / " + allRows.size() + " shown");
	}

	private void clampScroll() {
		int listH = listHeight();
		int total = visibleRows.size() * ROW_H;
		int max = Math.max(0, total - listH);
		if (scrollPixels > max) scrollPixels = max;
		if (scrollPixels < 0) scrollPixels = 0;
	}

	private int listHeight() {
		return height - LIST_TOP - 40;
	}

	private int listLeft() {
		return width / 2 - Math.min(420, width - LIST_PAD * 2) / 2;
	}

	private int listWidth() {
		return Math.min(420, width - LIST_PAD * 2);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
		int listH = listHeight();
		int total = visibleRows.size() * ROW_H;
		int max = Math.max(0, total - listH);
		scrollPixels = (int) Math.max(0, Math.min(max, scrollPixels - deltaY * 12));
		return true;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		renderBackground(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
		graphics.drawString(font, Component.literal("Green = unique  ·  Yellow = vanilla vs modded  ·  Red = duplicate"), width / 2 - 200, 44, 0xA0A0A0);
		graphics.drawString(font, status, width / 2 + 120, 44, 0x808080);

		int lx = listLeft();
		int lw = listWidth();
		int ly = LIST_TOP;
		int lh = listHeight();

		graphics.fill(lx - 2, ly - 2, lx + lw + 2, ly + lh + 2, 0x66000000);

		graphics.enableScissor(lx, ly, lx + lw, ly + lh);

		int y = ly - scrollPixels;
		for (KeybindConflictService.Row row : visibleRows) {
			if (y + ROW_H < ly || y > ly + lh) {
				y += ROW_H;
				continue;
			}
			int argb = KeybindConflictService.argbForLevel(row.level());
			int border = (argb & 0x00FFFFFF) | 0xCC000000;
			graphics.fill(lx, y, lx + lw, y + ROW_H, (argb & 0x00FFFFFF) | 0x22000000);
			graphics.fill(lx, y, lx + 3, y + ROW_H, border);

			String action = row.label();
			if (action.length() > 42) action = action.substring(0, 39) + "...";
			String key = row.keyCode();
			if (key.length() > 28) key = key.substring(0, 25) + "...";
			String cat = row.mapping().getCategory() != null ? String.valueOf(row.mapping().getCategory().id()) : "";
			if (cat.length() > 22) cat = cat.substring(0, 19) + "...";

			graphics.drawString(font, Component.literal(action), lx + 8, y + 3, 0xFFFFFF);
			graphics.drawString(font, Component.literal(key), lx + 220, y + 3, 0xCCCCCC);
			graphics.drawString(font, Component.literal(cat), lx + 340, y + 3, 0x888888);
			y += ROW_H;
		}

		graphics.disableScissor();

		super.render(graphics, mouseX, mouseY, delta);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.renderBackground(graphics, mouseX, mouseY, delta);
	}
}
