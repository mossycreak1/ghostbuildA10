package com.schematicmod;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Menu colors and menu options, saved to config/schematicmod-menu.json. Colors are 0xRRGGBB. */
public final class Theme {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("schematicmod-menu.json");

	public static final String[] NAMES = {"Accent", "Panel", "Buttons", "Text", "Title", "Borders", "Button text", "Labels"};
	public static final String[] PRESET_NAMES = {"Teal", "Purple", "Red", "Gold", "Light"};
	private static final int[][] PRESETS = {
			{0x4FD1C5, 0x121820, 0x202A35, 0xFFFFFF},
			{0xB794F4, 0x17121F, 0x2A2138, 0xFFFFFF},
			{0xFC6A6A, 0x1C1214, 0x342024, 0xFFFFFF},
			{0xF6C453, 0x1A1710, 0x302A1C, 0xFFF6DD},
			{0x2B6CB0, 0xE8ECF2, 0xCBD5E0, 0x1A202C},
	};

	private static final class Data {
		int[] colors = expand(PRESETS[0]);
		boolean showCoords;
	}

	/** Fills in title, borders, button text and labels from the four base colors. */
	private static int[] expand(int[] c) {
		return new int[]{c[0], c[1], c[2], c[3], c[0],
				mix(c[2], c[3], 0.15f) & 0xFFFFFF, c[3], mix(c[3], c[1], 0.35f) & 0xFFFFFF};
	}

	private static Data data = load();

	private static Data load() {
		try {
			if (Files.exists(FILE)) {
				Data d = new Gson().fromJson(Files.readString(FILE), Data.class);
				if (d != null && d.colors != null && (d.colors.length == 4 || d.colors.length == NAMES.length)) {
					if (d.colors.length == 4) d.colors = expand(d.colors); // saved by an older version
					return d;
				}
			}
		} catch (Exception ignored) {}
		return new Data();
	}

	public static void save() {
		try { Files.writeString(FILE, new Gson().toJson(data)); } catch (Exception ignored) {}
	}

	public static int get(int i) { return data.colors[i] & 0xFFFFFF; }
	public static void set(int i, int rgb) { data.colors[i] = rgb & 0xFFFFFF; }
	public static void preset(int p) { data.colors = expand(PRESETS[p]); save(); }
	public static boolean showCoords() { return data.showCoords; }
	public static void toggleCoords() { data.showCoords = !data.showCoords; save(); }

	public static int accent() { return 0xFF000000 | get(0); }
	public static int panel() { return 0x80000000 | get(1); }
	/** The backdrop behind an open menu - low alpha so the game stays visible while you're adjusting things. */
	public static int dim() { return 0x40050810; }
	public static int button() { return 0xFF000000 | get(2); }
	public static int text() { return 0xFF000000 | get(3); }
	public static int title() { return 0xFF000000 | get(4); }
	public static int edge() { return 0xFF000000 | get(5); }
	public static int buttonText() { return 0xFF000000 | get(6); }
	/** Section labels and hints. */
	public static int dimText() { return 0xFF000000 | get(7); }

	public static int mix(int a, int b, float t) {
		int out = 0xFF000000;
		for (int s = 0; s <= 16; s += 8) {
			int x = (a >> s) & 0xFF, y = (b >> s) & 0xFF;
			out |= (int) (x + (y - x) * t) << s;
		}
		return out;
	}
}
