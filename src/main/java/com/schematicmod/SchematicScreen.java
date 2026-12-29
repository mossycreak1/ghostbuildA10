package com.schematicmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public class SchematicScreen extends Screen {

	private static String selected = null;

	public static String getSelected() { return selected; }
	public static void setSelected(String f) { selected = f; }

	private final Screen parent;
	private int px, py, pw, ph, lx, rx, rw, y0;

	public SchematicScreen(Screen parent) {
		super(Text.literal("Schematics"));
		this.parent = parent;
	}

	private void btn(String label, int x, int y, int w, int h, int style, ButtonWidget.PressAction action) {
		addDrawableChild(new FancyButton(x, y, w, h, Text.literal(label), action, style));
	}

	private void reopen() {
		this.client.setScreen(new SchematicScreen(parent));
	}

	@Override
	protected void init() {
		pw = Math.min(this.width - 16, 460);
		ph = Math.min(this.height - 8, 276);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		lx = px + 10;
		rx = px + 222;
		rw = pw - 232;
		y0 = py + 34;

		// ----- library (left) -----
		int ly = y0 + 16;
		btn("Choose schematic...", lx, ly, 200, 20, 1, b -> this.client.setScreen(new SchematicPickerScreen(this)));

		// ----- placement (right) -----
		int ry = y0 + 12;
		int half = (rw - 4) / 2;
		btn("Load at my position", rx, ry, rw, 18, 1, b -> {
			if (selected == null) SchematicManager.status = "Pick a schematic from the list first.";
			else SchematicManager.loadAtPlayer(selected);
			reopen();
		});
		btn("Unload", rx, ry + 22, half, 16, 0, b -> { SchematicManager.unload(); reopen(); });
		btn(SchematicManager.visible ? "Hide" : "Show", rx + half + 4, ry + 22, half, 16, 0, b -> { SchematicManager.toggleVisible(); reopen(); });

		btn("X -", rx, ry + 44, half, 16, 0, b -> { SchematicManager.move(-step(), 0, 0); reopen(); });
		btn("X +", rx + half + 4, ry + 44, half, 16, 0, b -> { SchematicManager.move(step(), 0, 0); reopen(); });
		btn("Y -", rx, ry + 62, half, 16, 0, b -> { SchematicManager.move(0, -step(), 0); reopen(); });
		btn("Y +", rx + half + 4, ry + 62, half, 16, 0, b -> { SchematicManager.move(0, step(), 0); reopen(); });
		btn("Z -", rx, ry + 80, half, 16, 0, b -> { SchematicManager.move(0, 0, -step()); reopen(); });
		btn("Z +", rx + half + 4, ry + 80, half, 16, 0, b -> { SchematicManager.move(0, 0, step()); reopen(); });

		btn("Move to me", rx, ry + 102, half, 16, 0, b -> { SchematicManager.moveToPlayer(); reopen(); });
		btn("Rotate 90\u00b0", rx + half + 4, ry + 102, half, 16, 0, b -> { SchematicManager.rotate(); reopen(); });

		// ----- display -----
		int dy = ry + 136;
		btn("Dist: " + SchematicManager.renderDistance, rx, dy, half, 16, 0, b -> { SchematicManager.cycleDistance(); reopen(); });
		btn("Quality: " + SchematicManager.QUALITY_NAMES[SchematicManager.quality], rx + half + 4, dy, half, 16, 0, b -> { SchematicManager.cycleQuality(); reopen(); });
		btn("Light: " + SchematicManager.lightLabel(), rx, dy + 18, half, 16, 0, b -> { SchematicManager.cycleLight(); reopen(); });
		btn("Hide terrain: " + (SchematicManager.hideTerrain ? "ON" : "OFF"), rx + half + 4, dy + 18, half, 16, 0, b -> { SchematicManager.toggleHideTerrain(); reopen(); });

		btn("Settings", px + pw - 70, py + 4, 62, 16, 0, b -> this.client.setScreen(new SettingsScreen(this)));
		btn(Theme.showCoords() ? "Hide coords" : "Show coords", px + pw - 174, py + ph - 30, 80, 18, 0,
				b -> { Theme.toggleCoords(); reopen(); });
		btn("Done", px + pw - 90, py + ph - 30, 80, 18, 1, b -> close());
	}

	private static int step() {
		long w = GLFW.glfwGetCurrentContext();
		boolean shift = w != 0 && (GLFW.glfwGetKey(w, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
				|| GLFW.glfwGetKey(w, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS);
		return shift ? 10 : 1;
	}

	/** Replaces the vanilla blurred background with our own panel. */
	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
		c.fill(0, 0, this.width, this.height, Theme.dim());
		// panel
		c.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, Theme.edge());
		c.fill(px, py, px + pw, py + ph, Theme.panel());
		// header
		c.fillGradient(px, py, px + pw, py + 24, Theme.mix(Theme.panel(), Theme.accent(), 0.18f) | 0xFF000000, Theme.panel() | 0xFF000000);
		c.fill(px, py + 24, px + pw, py + 25, Theme.accent());
		// column cards
		c.fill(lx - 4, y0 - 4, lx + 204, py + ph - 38, 0x55000000);
		c.fill(rx - 4, y0 - 4, rx + rw + 4, py + ph - 38, 0x55000000);
		// footer divider
		c.fill(px + 8, py + ph - 36, px + pw - 8, py + ph - 35, Theme.edge());
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		super.render(c, mouseX, mouseY, delta);

		// header
		c.drawTextWithShadow(this.textRenderer, Text.literal("SCHEMATICS").formatted(Formatting.BOLD), px + 12, py + 8, Theme.title());

		// section labels
		c.drawTextWithShadow(this.textRenderer, Text.literal("LIBRARY"), lx, y0, Theme.dimText());
		c.drawTextWithShadow(this.textRenderer, Text.literal("PLACEMENT"), rx, y0, Theme.dimText());
		String sh = "Shift = x10";
		c.drawTextWithShadow(this.textRenderer, Text.literal(sh), rx + rw - this.textRenderer.getWidth(sh), y0, Theme.dimText());
		c.drawTextWithShadow(this.textRenderer, Text.literal("DISPLAY"), rx, y0 + 12 + 124, Theme.dimText());

		String sel = selected == null ? "Nothing chosen yet" : selected;
		Marquee.draw(c, sel, lx, y0 + 40, 200, Theme.text());

		// footer
		int maxW = pw - 196;
		String active = SchematicManager.activeFile == null
				? "Nothing loaded"
				: "Active: " + SchematicManager.activeFile
				+ (Theme.showCoords() ? "  @ " + SchematicManager.ox + ", " + SchematicManager.oy + ", " + SchematicManager.oz : "")
				+ (SchematicManager.rotation != 0 ? "  rot " + SchematicManager.rotation * 90 + "\u00b0" : "")
				+ (SchematicManager.visible ? "" : "  (hidden)");
		Marquee.draw(c, active, px + 12, py + ph - 30, maxW, Theme.text());
		String st = SchematicManager.status;
		if (st != null && !st.isEmpty()) {
			Marquee.draw(c, st, px + 12, py + ph - 18, maxW, Theme.accent());
		}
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
