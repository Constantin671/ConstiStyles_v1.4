package dev.consti.styles.client;

import dev.consti.styles.core.Config;
import dev.consti.styles.core.ConstiPacks;
import dev.consti.styles.core.PackMixer;
import dev.consti.styles.core.PackSource;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.server.packs.repository.PackRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;

/** Verbindet den Pack-Mixer mit dem Spiel. Dateiarbeit laeuft im Hintergrund. */
public final class MixerService {
	private static final String PACK_ID = "file/" + PackMixer.OUTPUT_NAME;

	private final Path directory;
	private Map<String, PackSource> packs = new TreeMap<>();
	private List<String> textures = List.of();
	private boolean busy;
	private int revision;
	private String status = "";

	MixerService(Path directory) {
		this.directory = directory;
	}

	public Map<String, PackSource> packs() {
		return packs;
	}

	public List<String> textures() {
		return textures;
	}

	public boolean busy() {
		return busy;
	}

	/** Aendert sich nach jedem Scan. */
	public int revision() {
		return revision;
	}

	public String status() {
		return status;
	}

	public void scan() {
		if (busy) return;
		busy = true;
		status = "Packs werden gelesen...";
		CompletableFuture.supplyAsync(() -> PackMixer.scan(directory, ConstiStylesClient.LOGGER::warn))
				.whenComplete((found, error) -> Minecraft.getInstance().execute(() -> {
					busy = false;
					if (error != null) {
						fail("Scan fehlgeschlagen", error);
						return;
					}
					packs = found;
					TreeSet<String> all = new TreeSet<>();
					found.values().forEach(p -> all.addAll(p.textures()));
					textures = List.copyOf(all);
					PackMixer.syncOrder(ConstiStylesClient.store().config().mixer, found);
					revision++;
					status = found.size() + " Packs, " + textures.size() + " Texturen";
				}));
	}

	public void apply() {
		if (busy) return;
		busy = true;
		status = "Mix wird erstellt...";
		Config.Mixer live = ConstiStylesClient.store().config().mixer;
		Config.Mixer snapshot = new Config.Mixer();
		snapshot.order.addAll(live.order);
		snapshot.enabled.addAll(live.enabled);
		snapshot.overrides.putAll(live.overrides);
		Map<String, PackSource> current = packs;
		PackFormat format = SharedConstants.getCurrentVersion().packVersion(PackType.CLIENT_RESOURCES);
		String version = "[" + format.major() + ", " + format.minor() + "]";
		String mcmeta = "{\"pack\":{\"description\":\"Consti Styles Mix\",\"min_format\":" + version
				+ ",\"max_format\":" + version + "}}";

		CompletableFuture.supplyAsync(() -> {
			try {
				return PackMixer.build(directory, snapshot, current, mcmeta, ConstiStylesClient.LOGGER::warn);
			} catch (IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
		}).whenComplete((count, error) -> Minecraft.getInstance().execute(() -> {
			busy = false;
			if (error != null) {
				fail("Erstellen fehlgeschlagen", error);
				return;
			}
			try {
				activate();
				status = "Angewendet: " + count + " Texturen";
			} catch (RuntimeException e) {
				fail("Aktivieren fehlgeschlagen", e);
			}
		}));
	}

	private void activate() {
		Minecraft client = Minecraft.getInstance();
		PackRepository repository = client.getResourcePackRepository();
		repository.reload();
		List<String> before = new ArrayList<>(repository.getSelectedIds());
		List<String> after = new ArrayList<>(before);
		after.remove(PACK_ID);
		after.add(PACK_ID); // letzter Eintrag = hoechste Prioritaet
		if (after.equals(before)) {
			client.reloadResourcePacks();
		} else {
			repository.setSelected(after);
			client.options.updateResourcePacks(repository);
		}
	}

	public void deactivate() {
		if (busy) return;
		try {
			Minecraft client = Minecraft.getInstance();
			PackRepository repository = client.getResourcePackRepository();
			List<String> selected = new ArrayList<>(repository.getSelectedIds());
			if (selected.remove(PACK_ID)) {
				repository.setSelected(selected);
				client.options.updateResourcePacks(repository);
				status = "Mix deaktiviert";
			} else {
				status = "Mix ist nicht aktiv";
			}
		} catch (RuntimeException e) {
			fail("Deaktivieren fehlgeschlagen", e);
		}
	}

	/** Aktiviert eines der mitgelieferten Packs; null schaltet alle ab. */
	public void useStyle(ConstiPacks.Style style) {
		if (busy) return;
		if (style != null && !java.nio.file.Files.exists(directory.resolve(style.fileName()))) {
			status = style.label() + " fehlt. Lag die ZIP beim Bauen in meine-packs?";
			return;
		}
		try {
			Minecraft client = Minecraft.getInstance();
			PackRepository repository = client.getResourcePackRepository();
			repository.reload();
			List<String> selected = new ArrayList<>(repository.getSelectedIds());
			selected.remove(PACK_ID); // der Mix wuerde den Style sonst ueberdecken
			for (ConstiPacks.Style other : ConstiPacks.ALL) selected.remove("file/" + other.fileName());
			if (style != null) selected.add("file/" + style.fileName());
			repository.setSelected(selected);
			client.options.updateResourcePacks(repository);
			status = style == null ? "Kein Style aktiv" : style.label() + " aktiv";
		} catch (RuntimeException e) {
			fail("Style konnte nicht aktiviert werden", e);
		}
	}

	public boolean isActive(ConstiPacks.Style style) {
		return Minecraft.getInstance().getResourcePackRepository().getSelectedIds().contains("file/" + style.fileName());
	}

	private void fail(String what, Throwable error) {
		Throwable cause = error;
		while (cause.getCause() != null) cause = cause.getCause();
		status = what + ": " + cause.getMessage();
		ConstiStylesClient.LOGGER.error(what, error);
	}
}
