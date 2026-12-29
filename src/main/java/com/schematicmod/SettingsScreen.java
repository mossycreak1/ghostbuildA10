package com.schematicmod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Menu colors and keybinds. */
public class SettingsScreen extends Screen {
	private final Screen parent;
	private int px, py, pw, ph;
	/** The keybind waiting for a key press, or null. */
	private KeyBinding listening;

	public SettingsScreen(Screen parent) {
		super(Text.literal("Settings"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		pw = Math.min(this.width - 16, 320);
		ph = Math.min(this.height - 8, 236);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;

		int n = Theme.PRESET_NAMES.length;
		int w = (pw - 20 - (n - 1) * 4) / n;
		for (int i = 0; i < n; i++) {
			int preset = i;
			btn(Theme.PRESET_NAMES[i], px + 10 + i * (w + 4), py + 42, w, 16, 0, () -> {
				Theme.preset(preset);
				clearAndInit();
			});
		}

		for (int i = 0; i < Theme.NAMES.length; i++) {
			int slot = i;
			btn(Theme.NAMES[i], colorX(i), colorY(i), colorW(), 16, 0,
					() -> this.client.setScreen(new ColorPickerScreen(this, slot)));
		}

		keyButton(SchematicModClient.openKey, py + 162);
		keyButton(SchematicModClient.toggleKey, py + 180);

		btn("Back", px + pw - 80, py + ph - 24, 70, 18, 1, this::close);
	}

	private int colorW() { return (pw - 24) / 2; }
	private int colorX(int i) { return px + 10 + (i % 2) * (colorW() + 4); }
	private int colorY(int i) { return py + 64 + (i / 2) * 20; }

	private void btn(String label, int x, int y, int w, int h, int style, Runnable action) {
		addDrawableChild(new FancyButton(x, y, w, h, Text.literal(label), b -> action.run(), style));
	}

	private void keyButton(KeyBinding key, int y) {
		String label = key == listening ? "> press a key <" : key.getBoundKeyLocalizedText().getString();
		btn(label, px + pw - 130, y, 120, 16, key == listening ? 2 : 0, () -> {
			listening = key;
			clearAndInit();
		});
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (listening == null) return super.keyPressed(input);
		if (!input.isEscape()) { // Esc cancels, Delete / Backspace unbinds
			InputUtil.Key key = InputUtil.fromKeyCode(input);
			if (key.getCode() == GLFW.GLFW_KEY_DELETE || key.getCode() == GLFW.GLFW_KEY_BACKSPACE) {
				key = InputUtil.UNKNOWN_KEY;
			}
			listening.setBoundKey(key);
			KeyBinding.updateKeysByCode();
			this.client.options.write();
		}
		listening = null;
		clearAndInit();
		return true;
	}

	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
		c.fill(0, 0, this.width, this.height, Theme.dim());
		c.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, Theme.edge());
		c.fill(px, py, px + pw, py + ph, Theme.panel());
		c.fill(px, py + 24, px + pw, py + 25, Theme.accent());
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		super.render(c, mouseX, mouseY, delta);
		c.drawTextWithShadow(this.textRenderer, Text.literal("SETTINGS"), px + 12, py + 8, Theme.title());
		c.drawTextWithShadow(this.textRenderer, Text.literal("PRESETS AND COLORS"), px + 10, py + 30, Theme.dimText());
		for (int i = 0; i < Theme.NAMES.length; i++) {
			int x = colorX(i) + colorW() - 18, y = colorY(i) + 2;
			c.fill(x, y, x + 14, y + 12, Theme.edge());
			c.fill(x + 1, y + 1, x + 13, y + 11, 0xFF000000 | Theme.get(i));
		}
		c.drawTextWithShadow(this.textRenderer, Text.literal("KEYBINDS"), px + 10, py + 148, Theme.dimText());
		c.drawTextWithShadow(this.textRenderer, Text.literal("Open menu"), px + 10, py + 166, Theme.text());
		c.drawTextWithShadow(this.textRenderer, Text.literal("Hide / show"), px + 10, py + 184, Theme.text());
		c.drawTextWithShadow(this.textRenderer, Text.literal("Esc: cancel, Del: unbind"), px + 10, py + ph - 19, Theme.dimText());
	}

	@Override
	public void close() {
		this.client.setScreen(parent);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
