package dev.consti.styles.client.gui;

import dev.consti.styles.client.ConstiStylesClient;
import dev.consti.styles.client.MixerService;
import dev.consti.styles.core.ConstiPacks;
import dev.consti.styles.core.PackSource;

/** Die eigenen Packs zum Umschalten, mit 3D-Ansicht von Schwert und Totem. */
final class StylesPage implements Page {
	private static final String[] SHOWN = {
			"assets/minecraft/textures/item/diamond_sword.png", "assets/minecraft/textures/item/totem_of_undying.png"};

	private final Previews previews;
	private ConstiPacks.Style focused = ConstiPacks.ALL.get(0);

	StylesPage(Previews previews) {
		this.previews = previews;
		for (ConstiPacks.Style style : ConstiPacks.ALL) {
			if (ConstiStylesClient.mixer().isActive(style)) focused = style;
		}
	}

	@Override
	public int render(Ui ui, int x, int y, int w, int h, int scroll) {
		MixerService service = ConstiStylesClient.mixer();
		int side = Math.max(80, w * 28 / 100);
		int grid = w - side - 8;
		int bw = (grid - 4) / 2;
		int rows = (ConstiPacks.ALL.size() + 1) / 2;
		int bh = Math.max(12, Math.min(20, (h - 34) / rows - 2));
		for (int i = 0; i < ConstiPacks.ALL.size(); i++) {
			ConstiPacks.Style style = ConstiPacks.ALL.get(i);
			int bx = x + (i % 2) * (bw + 4);
			int by = y + (i / 2) * (bh + 2);
			ui.button("style." + style.id(), bx, by, bw, bh, style.label(), service.isActive(style), () -> {
				focused = style;
				service.useStyle(style);
			});
			ui.round(bx + 3, by + 3, bh - 6, bh - 6, 2, 0xFF000000 | style.color());
		}

		int px = x + grid + 8;
		int box = Math.min(side, (h - 34) / 2);
		double yaw = System.currentTimeMillis() % 6283 / 1000.0;
		PackSource pack = service.packs().get(focused.fileName());
		for (int i = 0; i < SHOWN.length; i++) {
			int by = y + i * (box + 3);
			ui.round(px, by, side, box, 5, Theme.SIDEBAR);
			if (pack == null || !previews.draw(ui.g, pack, SHOWN[i], px + (side - box) / 2, by, box, yaw)) {
				ui.text("...", px + side / 2 - 6, by + box / 2 - 4, Theme.MUTED);
			}
		}

		int bottom = y + h - 28;
		ui.button("style.none", x, bottom, w, 15, "Kein Style (normale Texturen)", false, () -> service.useStyle(null));
		ui.text(ui.fit(service.status(), w), x, y + h - 9, Theme.MUTED);
		return 0;
	}
}
