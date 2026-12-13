package dev.consti.styles.client.gui;

final class Theme {
	static final int BACKDROP = 0xD9000000;
	static final int PANEL = 0xFF0B0B0D;
	static final int SIDEBAR = 0xFF121215;
	static final int ELEMENT = 0xFF222228;
	static final int HOVER = 0xFF32323A;
	static final int TEXT = 0xFFF2F2F2;
	static final int MUTED = 0xFF9A9AA4;

	static int accent;
	static int accentDark;
	/** Schrift auf Akzentflaechen: dunkel oder hell, je nach Helligkeit. */
	static int onAccent;

	static {
		setAccent(0xFF8C1A);
	}

	private Theme() {
	}

	static void setAccent(int rgb) {
		int color = 0xFF000000 | rgb;
		// Sehr dunkle Farben aufhellen, sonst verschwinden sie auf dem schwarzen Hintergrund.
		float light = brightness(color);
		if (light < 70) color = mix(color, 0xFFFFFFFF, (70 - light) / (255 - light));
		accent = color;
		accentDark = mix(0xFF000000, color, 0.48f);
		onAccent = brightness(color) > 110 ? 0xFF0B0B0D : 0xFFFFFFFF;
	}

	private static float brightness(int color) {
		return 0.299f * ((color >> 16) & 0xFF) + 0.587f * ((color >> 8) & 0xFF) + 0.114f * (color & 0xFF);
	}

	static int mix(int a, int b, float t) {
		int out = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int from = (a >>> shift) & 0xFF;
			int to = (b >>> shift) & 0xFF;
			out |= ((int) (from + (to - from) * t) & 0xFF) << shift;
		}
		return out;
	}
}
