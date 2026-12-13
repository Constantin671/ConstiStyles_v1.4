package dev.consti.styles.client.gui;

import dev.consti.styles.client.ConstiStylesClient;
import dev.consti.styles.core.Config;

final class SettingsPage implements Page {
	boolean waitingForKey;
	private boolean confirmReset;

	@Override
	public int render(Ui ui, int x, int y, int w, int h, int scroll) {
		Config config = ConstiStylesClient.store().config();
		int top = y - scroll;
		int cy = top;
		ui.text("Taste zum Öffnen des Menüs", x, cy, Theme.MUTED);
		cy += 12;
		String key = waitingForKey ? "Taste drücken... (Esc bricht ab)"
				: ConstiStylesClient.menuKey().getTranslatedKeyMessage().getString();
		ui.button("key", x, cy, w, 18, key, waitingForKey, () -> waitingForKey = true);
		cy += 26;
		ui.toggle("set.anim", x, cy, w, "Menü-Animationen", config.uiAnimations, () -> config.uiAnimations = !config.uiAnimations);
		cy += 22;
		cy += ColorPicker.draw(ui, x, cy, w, "Akzentfarbe des Menüs", config.accentColor, c -> config.accentColor = c) + 8;
		ui.button("reset", x, cy, w, 18, confirmReset ? "Wirklich zurücksetzen? Nochmal klicken" : "Einstellungen zurücksetzen",
				false, () -> {
					if (confirmReset) ConstiStylesClient.store().reset();
					confirmReset = !confirmReset;
				});
		cy += 26;
		ui.text(ui.fit("Gespeichert in: config/consti-styles/", w), x, cy, Theme.MUTED);
		cy += 12;
		ui.text(ui.fit("Presets bleiben beim Zurücksetzen erhalten.", w), x, cy, Theme.MUTED);
		cy += 12;
		return cy - top;
	}
}
