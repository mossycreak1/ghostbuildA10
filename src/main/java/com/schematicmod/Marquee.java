package com.schematicmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Text that slides side to side when it is wider than its space. */
public final class Marquee {
	private Marquee() {}

	private static final double PAUSE = 1.2, SPEED = 30; // seconds held at each end, pixels per second

	public static void draw(DrawContext c, String s, int x, int y, int maxW, int color) {
		var tr = MinecraftClient.getInstance().textRenderer;
		int over = tr.getWidth(s) - maxW;
		if (over <= 0) {
			c.drawTextWithShadow(tr, Text.literal(s), x, y, color);
			return;
		}
		double travel = over / SPEED;
		double t = (System.currentTimeMillis() / 1000.0) % (2 * (travel + PAUSE));
		double off;
		if (t < PAUSE) off = 0;
		else if (t < PAUSE + travel) off = (t - PAUSE) * SPEED;
		else if (t < 2 * PAUSE + travel) off = over;
		else off = over - (t - 2 * PAUSE - travel) * SPEED;
		c.enableScissor(x, y - 1, x + maxW, y + 10);
		c.drawTextWithShadow(tr, Text.literal(s), x - (int) Math.round(off), y, color);
		c.disableScissor();
	}
}
