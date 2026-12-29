package com.schematicmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.RotationAxis;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pick a schematic from the library. Whichever file is highlighted gets loaded in the background and
 * shown as a slowly-spinning 3D preview next to the list, so you can see what you're about to place.
 */
public class SchematicPickerScreen extends Screen {
	private static final int PER_PAGE = 7;
	private static final int FULL_BRIGHT = 0xF000F0;
	/** Blocks actually drawn in the preview; bigger builds get thinned out evenly so this stays smooth. */
	private static final int PREVIEW_CAP = 3000;

	private static int page = 0;
	private static String highlighted = null;

	// Previews are loaded once and kept for the rest of the session, so flipping back and forth is instant.
	private static final Map<String, LoadedSchematic> cache = new ConcurrentHashMap<>();
	private static final Set<String> loading = ConcurrentHashMap.newKeySet();
	private static final Set<String> failed = ConcurrentHashMap.newKeySet();

	private final Screen parent;
	private List<String> files;
	private int px, py, pw, ph, lx, rx, rw, y0;

	public SchematicPickerScreen(Screen parent) {
		super(Text.literal("Choose schematic"));
		this.parent = parent;
	}

	private void btn(String label, int x, int y, int w, int h, int style, ButtonWidget.PressAction action) {
		addDrawableChild(new FancyButton(x, y, w, h, Text.literal(label), action, style));
	}

	private void reopen() {
		this.client.setScreen(new SchematicPickerScreen(parent));
	}

	@Override
	protected void init() {
		files = SchematicManager.listFiles();
		int pages = Math.max(1, (files.size() + PER_PAGE - 1) / PER_PAGE);
		if (page >= pages) page = pages - 1;

		pw = Math.min(this.width - 16, 460);
		ph = Math.min(this.height - 8, 276);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		lx = px + 10;
		rx = px + 222;
		rw = pw - 232;
		y0 = py + 34;

		if (highlighted == null && !files.isEmpty()) {
			highlighted = files.get(0);
			requestPreview(highlighted);
		}

		// ----- library (left) -----
		int ly = y0 + 12;
		for (int i = 0; i < PER_PAGE; i++) {
			int idx = page * PER_PAGE + i;
			if (idx >= files.size()) break;
			String f = files.get(idx);
			btn(f, lx, ly + i * 20, 200, 18, f.equals(highlighted) ? 2 : 0, b -> {
				highlighted = f;
				requestPreview(f);
				reopen();
			});
		}
		int pagerY = ly + PER_PAGE * 20 + 2;
		btn("<", lx, pagerY, 24, 16, 0, b -> { if (page > 0) { page--; reopen(); } });
		btn(">", lx + 176, pagerY, 24, 16, 0, b -> { if (page < pages - 1) { page++; reopen(); } });
		btn("Upload file(s)...", lx, pagerY + 22, 200, 18, 0, b -> {
			for (String p : SchematicManager.browse()) importOne(Paths.get(p));
			reopen();
		});

		// ----- preview (right) -----
		btn("Use this schematic", rx, py + ph - 54, rw, 20, 1, b -> {
			if (highlighted != null) SchematicScreen.setSelected(highlighted);
			close();
		});
		btn("Cancel", rx, py + ph - 30, rw, 18, 0, b -> close());
	}

	private void requestPreview(String f) {
		if (f == null || cache.containsKey(f) || loading.contains(f) || failed.contains(f)) return;
		loading.add(f);
		Thread t = new Thread(() -> {
			try {
				LoadedSchematic s = SchematicLoader.load(SchematicManager.DIR.resolve(f));
				cache.put(f, s);
			} catch (Throwable e) {
				failed.add(f);
			} finally {
				loading.remove(f);
			}
		}, "schematic-preview-loader");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		t.start();
	}

	private void importOne(Path p) {
		try {
			String n = SchematicManager.importFile(p);
			if (n == null) SchematicManager.status = "Unsupported file type: " + p.getFileName();
			else { highlighted = n; requestPreview(n); SchematicManager.status = "Added " + n; }
		} catch (Exception e) {
			SchematicManager.status = "Couldn't add " + p.getFileName() + ": " + e.getMessage();
		}
	}

	@Override
	public void onFilesDropped(List<Path> paths) {
		for (Path p : paths) importOne(p);
		reopen();
	}

	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
		c.fill(0, 0, this.width, this.height, Theme.dim());
		c.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, Theme.edge());
		c.fill(px, py, px + pw, py + ph, Theme.panel());
		c.fillGradient(px, py, px + pw, py + 24, Theme.mix(Theme.panel(), Theme.accent(), 0.18f) | 0xFF000000, Theme.panel() | 0xFF000000);
		c.fill(px, py + 24, px + pw, py + 25, Theme.accent());
		c.fill(lx - 4, y0 - 4, lx + 204, py + ph - 38, 0x55000000);
		c.fill(rx - 4, y0 - 4, rx + rw + 4, py + ph - 60, 0x55000000);
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		super.render(c, mouseX, mouseY, delta);

		c.drawTextWithShadow(this.textRenderer, Text.literal("CHOOSE SCHEMATIC").formatted(Formatting.BOLD), px + 12, py + 8, Theme.title());
		c.drawTextWithShadow(this.textRenderer, Text.literal("LIBRARY"), lx, y0, Theme.dimText());
		c.drawTextWithShadow(this.textRenderer, Text.literal("PREVIEW"), rx, y0, Theme.dimText());

		int pages = Math.max(1, (files.size() + PER_PAGE - 1) / PER_PAGE);
		String pg = (page + 1) + " / " + pages;
		c.drawCenteredTextWithShadow(this.textRenderer, Text.literal(pg), lx + 100, y0 + 12 + PER_PAGE * 20 + 6, Theme.text());
		if (files.isEmpty()) {
			c.drawCenteredTextWithShadow(this.textRenderer, Text.literal("No schematics yet"), lx + 100, y0 + 40, Theme.text());
			c.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Drop files here or press Upload"), lx + 100, y0 + 54, Theme.dimText());
		}

		int boxX = rx, boxY = y0 + 12, boxW = rw, boxH = (py + ph - 60) - boxY;
		if (highlighted == null) {
			c.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Pick a schematic to preview it"), boxX + boxW / 2, boxY + boxH / 2, Theme.dimText());
		} else if (failed.contains(highlighted)) {
			c.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Couldn't preview this file"), boxX + boxW / 2, boxY + boxH / 2, Theme.dimText());
		} else {
			LoadedSchematic s = cache.get(highlighted);
			if (s == null) {
				c.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Loading preview..."), boxX + boxW / 2, boxY + boxH / 2, Theme.dimText());
			} else {
				drawPreview(c, s, boxX, boxY, boxW, boxH - 12);
				String info = s.sx + " x " + s.sy + " x " + s.sz + "  (" + s.count + " blocks)";
				c.drawCenteredTextWithShadow(this.textRenderer, Text.literal(info), boxX + boxW / 2, boxY + boxH - 10, Theme.dimText());
			}
		}
	}

	/**
	 * Draws a slowly-spinning, thinned-out preview of the schematic inside the given box.
	 * This does GUI-space 3D rendering, which is far less tested in this mod than the normal world renderer -
	 * if anything here doesn't match, it just shows no preview rather than crashing the screen.
	 */
	private void drawPreview(DrawContext c, LoadedSchematic s, int x, int y, int w, int h) {
		if (s.count == 0 || w <= 0 || h <= 0) return;
		try {
			MinecraftClient mc = MinecraftClient.getInstance();
			BlockRenderManager brm = mc.getBlockRenderManager();
			VertexConsumerProvider.Immediate vcp = mc.getBufferBuilders().getEntityVertexConsumers();

			float cx = s.sx / 2f, cy = s.sy / 2f, cz = s.sz / 2f;
			float radius = (float) Math.sqrt(cx * cx + cy * cy + cz * cz) + 0.5f;
			float scale = Math.min(w, h) / 2f / Math.max(1f, radius);
			scale = Math.min(scale, 11f);

			float yaw = (System.currentTimeMillis() % 8000) / 8000f * 360f;

			// DrawContext's own matrix stack is 2D-only here (used for text/boxes); blocks need the real 3D one.
			MatrixStack m = new MatrixStack();
			c.enableScissor(x, y, x + w, y + h);
			m.push();
			m.translate(x + w / 2.0, y + h / 2.0, 150);
			m.scale(scale, -scale, scale);
			m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(25));
			m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
			m.translate(-cx, -cy, -cz);

			int n = s.count;
			int step = n > PREVIEW_CAP ? (n + PREVIEW_CAP - 1) / PREVIEW_CAP : 1;
			for (int i = 0; i < n; i += step) {
				m.push();
				m.translate(s.xs[i], s.ys[i], s.zs[i]);
				brm.renderBlockAsEntity(s.states[i], m, vcp, FULL_BRIGHT, OverlayTexture.DEFAULT_UV);
				m.pop();
			}
			vcp.draw();
			m.pop();
			c.disableScissor();
		} catch (Throwable ignored) {
			// GUI-space rendering is the shakiest part of this - silently skip the preview rather than crash the menu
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
