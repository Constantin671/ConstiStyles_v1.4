package dev.consti.styles.client.gui;

import java.util.function.IntConsumer;

final class ColorPicker {
	private static final int[] SWATCHES = {0xFF8C1A, 0xFF2A2A, 0xFFD21A, 0x35E07A, 0x2AC8FF, 0x8A5CFF, 0xFF4FB8, 0xFFFFFF};

	private ColorPicker() {
	}

	/** Gibt die verbrauchte Hoehe zurueck. */
	static int draw(Ui ui, int x, int y, int w, String title, int color, IntConsumer set) {
		ui.text(title, x, y, Theme.MUTED);
		ui.round(x + w - 30, y - 1, 30, 10, 3, 0xFF000000 | color);
		int size = Math.min(16, (w - 7 * 3) / 8);
		for (int i = 0; i < SWATCHES.length; i++) {
			int sx = x + i * (size + 3);
			int swatch = SWATCHES[i];
			if (swatch == color) ui.round(sx - 1, y + 11, size + 2, size + 2, 4, Theme.TEXT);
			ui.round(sx, y + 12, size, size, 3, 0xFF000000 | swatch);
			ui.region(sx, y + 12, size, size, () -> set.accept(swatch));
		}
		String[] names = w < 240 ? new String[] {"R", "G", "B"} : new String[] {"Rot", "Grün", "Blau"};
		int third = (w - 12) / 3;
		for (int i = 0; i < 3; i++) {
			int shift = 16 - i * 8;
			int part = (color >> shift) & 0xFF;
			ui.slider(x + i * (third + 6), y + 16 + size, third, names[i], part, 0, 255, Integer.toString(part),
					v -> set.accept((color & ~(0xFF << shift)) | ((int) v << shift)));
		}
		return size + 38;
	}
}
