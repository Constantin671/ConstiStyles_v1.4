package dev.consti.styles.client.gui;

import dev.consti.styles.client.ConstiStylesClient;
import dev.consti.styles.core.Config;
import dev.consti.styles.core.TotemSound;
import dev.consti.styles.core.TotemStyle;

import java.util.Locale;

final class TotemPage implements Page {
	private final long opened = System.currentTimeMillis();

	@Override
	public int render(Ui ui, int x, int y, int w, int h, int scroll) {
		Config.Totem s = ConstiStylesClient.store().config().totem;
		int preview = Math.min(110, w / 3);
		int left = w - preview - 10;
		int top = y - scroll;
		int cy = top;

		ui.toggle("totem.enabled", x, cy, left, "Eigene Totem-Animation", s.enabled, () -> s.enabled = !s.enabled);
		cy += 18;
		ui.toggle("totem.replace", x, cy, left, "Vanilla-Effekt ersetzen", s.replaceVanilla, () -> s.replaceVanilla = !s.replaceVanilla);
		cy += 20;
		int bw = (left - 8) / 3;
		TotemStyle[] styles = TotemStyle.values();
		for (int i = 0; i < styles.length; i++) {
			TotemStyle style = styles[i];
			ui.button("style." + style, x + (i % 3) * (bw + 4), cy + (i / 3) * 20, bw, 16, style.label, s.style == style, () -> {
				s.style = style;
				ConstiStylesClient.totem().preview();
			});
		}
		cy += (styles.length + 2) / 3 * 20 + 6;
		ui.slider(x, cy, left, "Größe", s.size, 0.4f, 2.5f, format(s.size), v -> s.size = (float) v);
		cy += 22;
		ui.slider(x, cy, left, "Geschwindigkeit", s.speed, 0.4f, 2.5f, format(s.speed), v -> s.speed = (float) v);
		cy += 24;
		cy += ColorPicker.draw(ui, x, cy, left, "Farbe", s.color, c -> s.color = c) + 6;
		ui.toggle("totem.particles", x, cy, left, "HUD-Partikel", s.particles, () -> s.particles = !s.particles);
		cy += 18;
		ui.toggle("totem.world", x, cy, left, "Partikel in der Welt", s.worldParticles, () -> s.worldParticles = !s.worldParticles);
		cy += 20;
		ui.button("totem.sound", x, cy, left, 16, "Sound: " + s.sound.label, false,
				() -> s.sound = TotemSound.values()[(s.sound.ordinal() + 1) % TotemSound.values().length]);
		cy += 20;
		ui.slider(x, cy, left, "Lautstärke", s.volume, 0f, 1f, Math.round(s.volume * 100) + "%", v -> s.volume = (float) v);
		cy += 26;

		Config.Chams chams = ConstiStylesClient.store().config().chams;
		ui.text("POP CHAMS", x, cy, Theme.accent);
		cy += 12;
		ui.toggle("chams.enabled", x, cy, left, "Geist beim Totem-Pop", chams.enabled, () -> chams.enabled = !chams.enabled);
		cy += 18;
		ui.toggle("chams.self", x, cy, left, "Auch bei mir selbst", chams.self, () -> chams.self = !chams.self);
		cy += 20;
		ui.slider(x, cy, left, "Dauer", chams.duration, 0.5f, 4f, String.format(Locale.ROOT, "%.1fs", chams.duration),
				v -> chams.duration = (float) v);
		cy += 24;
		cy += ColorPicker.draw(ui, x, cy, left, "Chams-Farbe", chams.color, c -> chams.color = c) + 6;
		ui.button("chams.test", x, cy, left, 18, "Geist testen (schließt das Menü)", false, () -> {
			if (ConstiStylesClient.chams().preview()) net.minecraft.client.Minecraft.getInstance().gui.setScreen(null);
		});
		cy += 24;

		// Vorschau bleibt beim Scrollen stehen
		int px = x + left + 10;
		ui.round(px, y, preview, preview + 14, 6, Theme.SIDEBAR);
		long period = (long) (2600 / s.speed);
		float t = ((System.currentTimeMillis() - opened) % period) / (2000f / s.speed);
		ui.g.enableScissor(px, y, px + preview, y + preview);
		if (t < 1f) ConstiStylesClient.totem().draw(ui.g, px + preview / 2f, y + preview / 2f, preview, t);
		ui.g.disableScissor();
		ui.text("Vorschau", px + (preview - ui.font.width("Vorschau")) / 2, y + preview + 2, Theme.MUTED);
		ui.button("totem.test", px, y + preview + 20, preview, 18, "Im HUD testen", false, () -> {
			net.minecraft.client.Minecraft.getInstance().gui.setScreen(null);
			ConstiStylesClient.totem().preview();
		});
		return cy - top;
	}

	static String format(float value) {
		return String.format(Locale.ROOT, "%.1fx", value);
	}
}
