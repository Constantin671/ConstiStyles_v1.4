package dev.consti.styles.client.gui;

import dev.consti.styles.client.ConstiStylesClient;
import dev.consti.styles.core.Config;

final class KillPage implements Page {
	private String hint = "";

	@Override
	public int render(Ui ui, int x, int y, int w, int h, int scroll) {
		Config.Kill s = ConstiStylesClient.store().config().kill;
		int top = y - scroll;
		int cy = top;
		ui.toggle("kill.enabled", x, cy, w, "Schockwelle beim Kill", s.enabled, () -> s.enabled = !s.enabled);
		cy += 18;
		ui.toggle("kill.players", x, cy, w, "Nur bei Spielern", s.playersOnly, () -> s.playersOnly = !s.playersOnly);
		cy += 18;
		ui.toggle("kill.sound", x, cy, w, "Sound beim Kill", s.sound, () -> s.sound = !s.sound);
		cy += 22;
		cy += ColorPicker.draw(ui, x, cy, w, "Farbe der Schockwelle", s.color, c -> s.color = c) + 8;
		ui.button("kill.test", x, cy, w, 18, "Testen (schließt das Menü)", false, () -> {
			if (ConstiStylesClient.kills().preview()) {
				net.minecraft.client.Minecraft.getInstance().gui.setScreen(null);
			} else {
				hint = "Testen geht nur innerhalb einer Welt.";
			}
		});
		cy += 22;
		ui.text(ui.fit(hint, w), x, cy, Theme.accent);
		cy += 12;
		return cy - top;
	}
}
