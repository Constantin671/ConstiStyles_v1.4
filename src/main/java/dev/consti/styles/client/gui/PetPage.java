package dev.consti.styles.client.gui;

import dev.consti.styles.client.ConstiStylesClient;
import dev.consti.styles.core.Config;
import dev.consti.styles.core.PetMob;
import net.minecraft.client.gui.components.EditBox;

import java.util.Locale;

final class PetPage implements Page {
	private final EditBox name;

	PetPage(EditBox name) {
		this.name = name;
	}

	@Override
	public int render(Ui ui, int x, int y, int w, int h, int scroll) {
		Config.Pet s = ConstiStylesClient.store().config().pet;
		s.name = name.getValue().strip();
		// Die ersten 18 Pixel gehoeren dem Namensfeld; es scrollt nicht.
		int top = y + 22 - scroll;
		ui.clip(x, y + 22, x + w, y + h);
		int cy = top;
		ui.toggle("pet.enabled", x, cy, w, "Pet folgt mir", s.enabled, () -> {
			s.enabled = !s.enabled;
			ConstiStylesClient.pet().refresh();
		});
		cy += 18;
		ui.slider(x, cy, w, "Größe", s.size, 0.2f, 0.8f, String.format(Locale.ROOT, "%d%%", Math.round(s.size * 100)),
				v -> s.size = (float) v);
		cy += 24;
		int bw = (w - 8) / 3;
		for (int i = 0; i < PetMob.ALL.size(); i++) {
			PetMob mob = PetMob.ALL.get(i);
			ui.button("pet." + mob.id(), x + (i % 3) * (bw + 4), cy + (i / 3) * 19, bw, 16, mob.label(),
					s.mob.equals(mob.id()), () -> {
						s.mob = mob.id();
						s.enabled = true;
						ConstiStylesClient.pet().refresh();
					});
		}
		cy += (PetMob.ALL.size() + 2) / 3 * 19;
		ui.unclip();
		return cy - top + 22;
	}
}
