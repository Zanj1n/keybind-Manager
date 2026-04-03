package com.keybindmanager.ui.screens;

import com.keybindmanager.KeybindManagerMod;
import com.keybindmanager.core.ConfigPaths;
import com.keybindmanager.core.KeybindManager;
import com.keybindmanager.profile.json.ProfileDocumentV2;
import com.keybindmanager.sharing.ShareCodeGenerator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.uku3lig.ukulib.config.screen.CloseableScreen;

import java.awt.Desktop;

/**
 * Encode current keybinds to a share code, paste/import from a code, validate without applying.
 */
public final class ShareCodeScreen extends CloseableScreen {
	private MultiLineEditBox codeBox;
	private EditBox profileId;
	private Component status = Component.empty();

	public ShareCodeScreen(Screen parent) {
		super(Component.literal("Share code"), parent);
	}

	@Override
	protected void init() {
		super.init();
		int x = width / 2 - 160;
		int y = 32;
		codeBox = MultiLineEditBox.builder()
			.setX(x)
			.setY(y)
			.setPlaceholder(Component.literal("Paste a share code here (or use Copy)"))
			.build(font, 320, 96, Component.empty());
		codeBox.setCharacterLimit(65536);
		addRenderableWidget(codeBox);

		y += 102;
		profileId = new EditBox(font, x, y, 320, 20, Component.literal("Profile id (blank = first)"));
		addRenderableWidget(profileId);

		y += 28;
		addRenderableWidget(Button.builder(Component.literal("Copy current keybinds"), b -> onCopy()).pos(x, y).size(155, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Paste from clipboard"), b -> onPaste()).pos(x + 165, y).size(155, 20).build());

		y += 24;
		addRenderableWidget(Button.builder(Component.literal("Validate pasted code"), b -> onValidate()).pos(x, y).size(155, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Open sharing folder"), b -> onOpenSharing()).pos(x + 165, y).size(155, 20).build());

		y += 24;
		addRenderableWidget(Button.builder(Component.literal("Import (backup + apply)"), b -> onImport()).pos(x, y).size(320, 20).build());

		y += 28;
		addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).pos(x, y).size(320, 20).build());
	}

	private void onCopy() {
		try {
			var opt = KeybindManagerMod.api().encodeShareCode();
			if (opt.isEmpty()) {
				status = Component.literal("Nothing to export");
				return;
			}
			String code = opt.get();
			Minecraft.getInstance().keyboardHandler.setClipboard(code);
			codeBox.setValue(code);
			status = Component.literal("Copied " + code.length() + " characters to clipboard");
		} catch (Exception e) {
			status = Component.literal("Copy failed: " + e.getMessage());
		}
	}

	private void onPaste() {
		try {
			String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
			codeBox.setValue(clip != null ? clip : "");
			status = Component.literal("Pasted from clipboard");
		} catch (Exception e) {
			status = Component.literal("Paste failed: " + e.getMessage());
		}
	}

	private void onValidate() {
		try {
			String raw = codeBox.getValue().trim();
			if (raw.isEmpty()) {
				status = Component.literal("Paste a code first");
				return;
			}
			String json = ShareCodeGenerator.decode(raw);
			ProfileDocumentV2 doc = KeybindManager.parseDocumentString(json);
			var r = KeybindManagerMod.keybindManager().dryRun(doc);
			status = r.ok()
				? Component.literal("OK — document is valid")
				: Component.literal("Invalid: " + String.join("; ", r.errors()));
		} catch (Exception e) {
			status = Component.literal("Invalid: " + e.getMessage());
		}
	}

	private void onImport() {
		try {
			String raw = codeBox.getValue().trim();
			if (raw.isEmpty()) {
				status = Component.literal("Paste a code first");
				return;
			}
			String pid = profileId.getValue().trim();
			KeybindManagerMod.api().importFromShareCode(raw, pid.isBlank() ? null : pid, true);
			status = Component.literal("Imported successfully");
		} catch (Exception e) {
			status = Component.literal("Import failed: " + e.getMessage());
		}
	}

	private void onOpenSharing() {
		try {
			if (Desktop.isDesktopSupported()) {
				Desktop.getDesktop().open(ConfigPaths.sharingDir().toFile());
				status = Component.literal("Opened sharing folder");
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
		graphics.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
		graphics.drawString(font, Component.literal("Gzip + Base64 URL profile snapshot"), width / 2 - 160, 22, 0xA0A0A0);
		graphics.drawCenteredString(font, status, width / 2, height - 22, 0xAAAAAA);
		super.render(graphics, mouseX, mouseY, delta);
	}
}
