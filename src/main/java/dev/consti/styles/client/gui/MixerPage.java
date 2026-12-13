package dev.consti.styles.client.gui;

import dev.consti.styles.client.ConstiStylesClient;
import dev.consti.styles.client.MixerService;
import dev.consti.styles.core.Config;
import dev.consti.styles.core.PackMixer;
import dev.consti.styles.core.PackSource;
import dev.consti.styles.core.TextureCategory;
import net.minecraft.client.gui.components.EditBox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Links Packs mit Prioritaet, Mitte Texturliste, rechts Vorschau und Quelle. */
final class MixerPage implements Page {
	private static final int ROW = 13;

	private final EditBox search;
	private final Previews previews;
	private TextureCategory category = TextureCategory.ALL;
	private List<String> filtered = List.of();
	private String filterKey = "";
	private String selected;
	private int packScroll;
	private int textureScroll;
	private int split;
	private int bulkIndex;
	private double yaw = 0.6;
	private long lastFrame = System.currentTimeMillis();
	private long draggedAt;

	MixerPage(EditBox search, Previews previews) {
		this.search = search;
		this.previews = previews;
	}

	@Override
	public int render(Ui ui, int x, int y, int w, int h, int scroll) {
		MixerService service = ConstiStylesClient.mixer();
		Config.Mixer mixer = ConstiStylesClient.store().config().mixer;
		refilter(service);
		if (service.revision() > 0) PackMixer.syncOrder(mixer, service.packs()); // z. B. nach Preset-Laden

		// Kategorien
		TextureCategory[] categories = TextureCategory.values();
		// Breite je nach Beschriftung, damit nichts abgeschnitten wird
		int labels = 0;
		for (TextureCategory c : categories) labels += ui.font.width(c.label);
		int padding = Math.max(4, (w - labels - (categories.length - 1) * 2) / categories.length);
		int cx = x;
		for (TextureCategory c : categories) {
			int cw = ui.font.width(c.label) + padding;
			ui.button("cat." + c, cx, y, cw, 14, c.label, category == c, () -> {
				category = c;
				textureScroll = 0;
			});
			cx += cw + 2;
		}

		int top = y + 19;
		int bottom = y + h - 33;
		int left = leftWidth(w);
		int right = rightWidth(w);
		int middle = w - left - right - 8;
		split = x + left;
		packs(ui, service, mixer, x, top, left, bottom - top);
		textures(ui, service, mixer, x + left + 4, top + 18, middle, bottom - top - 18);
		details(ui, service, mixer, x + w - right, top, right, bottom - top);

		int by = y + h - 28;
		int third = (w - 8) / 3;
		ui.button("mix.apply", x, by, third, 15, service.busy() ? "Bitte warten..." : "Mix anwenden", false, service::apply);
		ui.button("mix.off", x + third + 4, by, third, 15, "Deaktivieren", false, service::deactivate);
		ui.button("mix.scan", x + (third + 4) * 2, by, third, 15, "Neu einlesen", false, () -> {
			previews.clear();
			service.scan();
		});
		ui.text(ui.fit(service.status(), w), x, y + h - 9, Theme.MUTED);
		return 0;
	}

	static int rightWidth(int w) {
		return Math.max(92, w * 33 / 100);
	}

	static int leftWidth(int w) {
		return Math.max(92, w * 28 / 100);
	}

	private void refilter(MixerService service) {
		String query = search.getValue().toLowerCase(Locale.ROOT).strip();
		String key = service.revision() + "|" + category + "|" + query;
		if (key.equals(filterKey)) return;
		filterKey = key;
		textureScroll = 0;
		List<String> out = new ArrayList<>();
		for (String texture : service.textures()) {
			if (category != TextureCategory.ALL && TextureCategory.of(texture) != category) continue;
			if (texture.contains(query)) out.add(texture);
		}
		filtered = out;
	}

	private void packs(Ui ui, MixerService service, Config.Mixer mixer, int x, int y, int w, int h) {
		ui.round(x, y, w, h, 5, Theme.SIDEBAR);
		ui.text("Priorität (oben zuerst)", x + 4, y + 4, Theme.MUTED);
		if (service.packs().isEmpty()) {
			ui.text(ui.fit("Keine Packs.", w - 8), x + 4, y + 20, Theme.TEXT);
			ui.text(ui.fit("Lege ZIPs in den", w - 8), x + 4, y + 32, Theme.MUTED);
			ui.text(ui.fit("resourcepacks-", w - 8), x + 4, y + 42, Theme.MUTED);
			ui.text(ui.fit("Ordner.", w - 8), x + 4, y + 52, Theme.MUTED);
			return;
		}
		int visible = Math.max(1, (h - 16) / 26);
		packScroll = Math.max(0, Math.min(packScroll, mixer.order.size() - visible));
		for (int i = packScroll; i < Math.min(mixer.order.size(), packScroll + visible); i++) {
			String name = mixer.order.get(i);
			int index = i;
			int ry = y + 16 + (i - packScroll) * 26;
			boolean on = mixer.enabled.contains(name);
			ui.round(x + 2, ry, w - 4, 24, 4, Theme.ELEMENT);
			ui.text(ui.fit(name.replaceFirst("^Consti Classic ", "").replaceFirst("(?i)\\.zip$", ""), w - 10), x + 5, ry + 3, on ? Theme.TEXT : Theme.MUTED);
			ui.button("on." + name, x + 4, ry + 12, 24, 10, on ? "AN" : "AUS", on, () -> {
				if (!mixer.enabled.remove(name)) mixer.enabled.add(name);
			});
			ui.button("up." + name, x + w - 34, ry + 12, 14, 10, "▲", false, () -> {
				if (index > 0) Collections.swap(mixer.order, index, index - 1);
			});
			ui.button("down." + name, x + w - 18, ry + 12, 14, 10, "▼", false, () -> {
				if (index < mixer.order.size() - 1) Collections.swap(mixer.order, index, index + 1);
			});
		}
	}

	private void textures(Ui ui, MixerService service, Config.Mixer mixer, int x, int y, int w, int h) {
		ui.round(x, y, w, h, 5, Theme.SIDEBAR);
		int visible = Math.max(1, (h - 4) / ROW);
		textureScroll = Math.max(0, Math.min(textureScroll, filtered.size() - visible));
		for (int i = textureScroll; i < Math.min(filtered.size(), textureScroll + visible); i++) {
			String texture = filtered.get(i);
			int ry = y + 2 + (i - textureScroll) * ROW;
			boolean active = texture.equals(selected);
			if (active || ui.over(x + 2, ry, w - 4, ROW)) {
				ui.round(x + 2, ry, w - 4, ROW, 3, active ? Theme.accentDark : Theme.HOVER);
			}
			if (mixer.overrides.containsKey(texture)) ui.g.fill(x + 3, ry + 3, x + 5, ry + ROW - 3, Theme.accent);
			String name = texture.substring(texture.indexOf("/textures/") + 10, texture.length() - 4);
			ui.text(ui.fitEnd(name, w - 12), x + 7, ry + 3, Theme.TEXT);
			ui.region(x + 2, ry, w - 4, ROW, () -> selected = texture);
		}
	}

	private void details(Ui ui, MixerService service, Config.Mixer mixer, int x, int y, int w, int h) {
		ui.round(x, y, w, h, 5, Theme.SIDEBAR);
		List<String> names = new ArrayList<>(mixer.order);
		names.removeIf(n -> !service.packs().containsKey(n));
		if (selected != null) {
			String winner = PackMixer.winner(mixer, service.packs(), selected);
			List<String> offering = new ArrayList<>(names);
			offering.removeIf(n -> !service.packs().get(n).textures().contains(selected));
			String shownFrom = winner != null ? winner : offering.isEmpty() ? null : offering.get(0);
			int box = Math.max(16, Math.min(w - 8, h - 62));
			int bx = x + (w - box) / 2;
			ui.round(bx - 1, y + 3, box + 2, box + 2, 3, Theme.ELEMENT);
			PackSource source = shownFrom == null ? null : service.packs().get(shownFrom);
			long now = System.currentTimeMillis();
			if (now - draggedAt > 1500) yaw += (now - lastFrame) * 0.0012;
			lastFrame = now;
			ui.dragArea(bx, y + 4, box, box, mx -> {
				yaw = (mx - bx) / box * Math.PI * 2;
				draggedAt = System.currentTimeMillis();
			});
			if (source == null || !previews.draw(ui.g, source, selected, bx, y + 4, box, yaw)) {
				ui.text("-", x + w / 2, y + box / 2, Theme.MUTED);
			}
			String pinned = mixer.overrides.get(selected);
			String label = pinned == null ? "Quelle: Auto" : "Fest: " + pinned;
			ui.button("src", x + 3, y + box + 9, w - 6, 14, label, pinned != null, () -> {
				int next = pinned == null ? 0 : offering.indexOf(pinned) + 1;
				if (next >= offering.size()) mixer.overrides.remove(selected);
				else mixer.overrides.put(selected, offering.get(next));
			});
			ui.text(ui.fit(winner == null ? "Vanilla" : winner, w - 6), x + 3, y + box + 26, Theme.MUTED);
		} else {
			ui.text(ui.fit("Wähle aus", w - 6), x + 3, y + 6, Theme.MUTED);
		}

		// Ganze Kategorie aus einem Pack uebernehmen
		if (!names.isEmpty() && category != TextureCategory.ALL) {
			String pack = names.get(Math.floorMod(bulkIndex, names.size()));
			ui.button("bulk.pack", x + 3, y + h - 34, w - 6, 14, pack, false, () -> bulkIndex++);
			ui.button("bulk.take", x + 3, y + h - 17, w - 6, 14, "Kategorie nehmen", false, () -> {
				PackSource source = service.packs().get(pack);
				for (String texture : source.textures()) {
					if (TextureCategory.of(texture) == category) mixer.overrides.put(texture, pack);
				}
			});
		} else if (!mixer.overrides.isEmpty()) {
			ui.button("bulk.clear", x + 3, y + h - 17, w - 6, 14, "Alle auf Auto", false, mixer.overrides::clear);
		}
	}

	@Override
	public boolean scroll(double mouseX, double mouseY, int direction) {
		if (mouseX < split) packScroll += direction;
		else textureScroll += direction * 3;
		return true;
	}
}
