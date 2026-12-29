package com.schematicmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** A color spectrum: drag in the square for shade, drag the bar for hue, or type a hex code. */
public class ColorPickerScreen extends Screen {
	private static final int SQ_W = 150, SQ_H = 100, BAR_W = 16;

	private final Screen parent;
	private final int slot, original;
	private float hue, sat, val;
	private int px, py, pw, ph, sqX, sqY, barX;
	private TextFieldWidget hex;
	private boolean syncing;
	/** Starts true so the click that opened this screen doesn't pick a color. */
	private boolean wasDown = true;
	private int dragging; // 0 nothing, 1 square, 2 hue bar

	public ColorPickerScreen(Screen parent, int slot) {
		super(Text.literal(Theme.NAMES[slot] + " color"));
		this.parent = parent;
		this.slot = slot;
		this.original = Theme.get(slot);
		fromRgb(original);
	}

	@Override
	protected void init() {
		pw = SQ_W + BAR_W + 28;
		ph = 184;
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		sqX = px + 10;
		sqY = py + 30;
		barX = sqX + SQ_W + 8;

		hex = new TextFieldWidget(this.textRenderer, sqX + 24, sqY + SQ_H + 8, 70, 16, Text.literal("Hex code"));
		hex.setMaxLength(7);
		hex.setText(toHex());
		hex.setChangedListener(s -> {
			String h = s.startsWith("#") ? s.substring(1) : s;
			if (!syncing && h.matches("[0-9a-fA-F]{6}")) {
				fromRgb(Integer.parseInt(h, 16));
				Theme.set(slot, rgb());
			}
		});
		addDrawableChild(hex);

		int bw = (pw - 24) / 2;
		addDrawableChild(new FancyButton(px + 10, py + ph - 24, bw, 18, Text.literal("Cancel"), b -> {
			Theme.set(slot, original);
			close();
		}, 0));
		addDrawableChild(new FancyButton(px + 14 + bw, py + ph - 24, bw, 18, Text.literal("Done"), b -> close(), 1));
	}

	private void pick(int mouseX, int mouseY) {
		long win = GLFW.glfwGetCurrentContext();
		boolean down = win != 0 && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		if (down && !wasDown) {
			if (inside(mouseX, mouseY, sqX, SQ_W)) dragging = 1;
			else if (inside(mouseX, mouseY, barX, BAR_W)) dragging = 2;
		}
		wasDown = down;
		if (!down) dragging = 0;
		if (dragging == 0) return;
		float fy = clamp((mouseY - sqY) / (float) (SQ_H - 1));
		if (dragging == 1) {
			sat = clamp((mouseX - sqX) / (float) (SQ_W - 1));
			val = 1 - fy;
		} else {
			hue = fy;
		}
		Theme.set(slot, rgb());
		syncing = true;
		hex.setText(toHex());
		syncing = false;
	}

	private boolean inside(int mx, int my, int x, int w) {
		return mx >= x && mx < x + w && my >= sqY && my < sqY + SQ_H;
	}

	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
		c.fill(0, 0, this.width, this.height, Theme.dim());
		// fixed dark frame, so the picker stays readable whatever colors are chosen
		c.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, 0xFF4A5568);
		c.fill(px, py, px + pw, py + ph, 0x80121820); // the color picker keeps its own panel colour, just more transparent
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		pick(mouseX, mouseY);
		super.render(c, mouseX, mouseY, delta);
		c.drawTextWithShadow(this.textRenderer, Text.literal(Theme.NAMES[slot] + " color"), px + 10, py + 11, 0xFFFFFFFF);

		for (int x = 0; x < SQ_W; x += 2) {
			int top = 0xFF000000 | hsv(hue, x / (float) (SQ_W - 2), 1);
			c.fillGradient(sqX + x, sqY, sqX + x + 2, sqY + SQ_H, top, 0xFF000000);
		}
		for (int y = 0; y < SQ_H; y++) {
			c.fill(barX, sqY + y, barX + BAR_W, sqY + y + 1, 0xFF000000 | hsv(y / (float) (SQ_H - 1), 1, 1));
		}

		// markers
		int mx = sqX + Math.round(sat * (SQ_W - 1)), my = sqY + Math.round((1 - val) * (SQ_H - 1));
		c.fill(mx - 3, my - 3, mx + 4, my + 4, 0xFF000000);
		c.fill(mx - 2, my - 2, mx + 3, my + 3, 0xFFFFFFFF);
		c.fill(mx - 1, my - 1, mx + 2, my + 2, 0xFF000000 | Theme.get(slot));
		int hy = sqY + Math.round(hue * (SQ_H - 1));
		c.fill(barX - 2, hy - 1, barX + BAR_W + 2, hy + 2, 0xFFFFFFFF);

		c.fill(sqX, sqY + SQ_H + 8, sqX + 16, sqY + SQ_H + 24, 0xFF000000 | Theme.get(slot));
	}

	@Override
	public void close() {
		Theme.save();
		this.client.setScreen(parent);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	private String toHex() {
		return String.format(Locale.ROOT, "#%06X", Theme.get(slot));
	}

	private static float clamp(float f) {
		return Math.max(0, Math.min(1, f));
	}

	private int rgb() {
		return hsv(hue, sat, val);
	}

	private static int hsv(float h, float s, float v) {
		float[] out = new float[3];
		for (int i = 0; i < 3; i++) {
			float k = (new int[]{5, 3, 1}[i] + h * 6) % 6;
			out[i] = v - v * s * Math.max(0, Math.min(1, Math.min(k, 4 - k)));
		}
		return (Math.round(out[0] * 255) << 16) | (Math.round(out[1] * 255) << 8) | Math.round(out[2] * 255);
	}

	private void fromRgb(int rgb) {
		float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
		float max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b));
		val = max;
		sat = max == 0 ? 0 : d / max;
		if (d == 0) return; // grays keep the current hue
		float h = max == r ? (g - b) / d : max == g ? 2 + (b - r) / d : 4 + (r - g) / d;
		hue = (h / 6 + 1) % 1;
	}
}
