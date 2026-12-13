package dev.consti.styles.client.gui;

import dev.consti.styles.client.ConstiStylesClient;
import dev.consti.styles.core.ConfigStore;
import dev.consti.styles.core.Preset;
import net.minecraft.client.gui.components.EditBox;

import java.util.List;

final class PresetsPage implements Page {
	private final EditBox name;
	private String status = "";

	PresetsPage(EditBox name) {
		this.name = name;
	}

	@Override
	public int render(Ui ui, int x, int y, int w, int h, int scroll) {
		ConfigStore store = ConstiStylesClient.store();
		// Die ersten 18 Pixel gehoeren dem Namensfeld; es scrollt nicht.
		int top = y + 22 - scroll;
		ui.clip(x, y + 22, x + w, y + h);
		int cy = top;
		ui.text("Aktuellen Stand speichern:", x, cy, Theme.MUTED);
		cy += 12;
		Preset.Scope[] scopes = Preset.Scope.values();
		int bw = (w - 12) / 4;
		for (int i = 0; i < scopes.length; i++) {
			Preset.Scope scope = scopes[i];
			ui.button("save." + scope, x + i * (bw + 4), cy, bw, 16, scope.label, false, () -> {
				store.savePreset(name.getValue(), scope);
				name.setValue("");
				status = "Gespeichert.";
			});
		}
		cy += 22;
		ui.text(ui.fit(status, w), x, cy, Theme.accent);
		cy += 14;
		List<Preset> presets = List.copyOf(store.presets());
		if (presets.isEmpty()) {
			ui.text("Noch keine Presets.", x, cy, Theme.MUTED);
			cy += 14;
		}
		for (int i = 0; i < presets.size(); i++) {
			Preset preset = presets.get(i);
			ui.round(x, cy, w, 22, 5, Theme.ELEMENT);
			ui.text(ui.fit(preset.name, w - 120), x + 6, cy + 3, Theme.TEXT);
			ui.text(preset.scope.label, x + 6, cy + 12, Theme.MUTED);
			ui.button("load." + preset.name, x + w - 108, cy + 3, 50, 16, "Laden", false, () -> {
				store.loadPreset(preset);
				status = preset.scope.includes(Preset.Scope.MIXER)
						? "Geladen. Für Texturen 'Mix anwenden' drücken." : "Geladen.";
			});
			ui.button("del." + preset.name, x + w - 54, cy + 3, 50, 16, "Löschen", false, () -> store.deletePreset(preset));
			cy += 26;
		}
		ui.unclip();
		return cy - top + 22;
	}
}
