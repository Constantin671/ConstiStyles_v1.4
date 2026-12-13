package dev.consti.styles.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Findet Packs und baut daraus den Mix als eigenes Resourcepack. */
public final class PackMixer {
	public static final String OUTPUT_NAME = "ConstiStyles-Mix";
	static final String MARKER = "consti-styles.marker";

	private PackMixer() {
	}

	public static Map<String, PackSource> scan(Path resourcePacks, Consumer<String> errors) {
		Map<String, PackSource> packs = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		if (!Files.isDirectory(resourcePacks)) return packs;
		try (DirectoryStream<Path> entries = Files.newDirectoryStream(resourcePacks)) {
			for (Path entry : entries) {
				String name = entry.getFileName().toString();
				if (name.startsWith(OUTPUT_NAME) || name.startsWith(".")) continue;
				try {
					PackSource source = PackSource.open(entry);
					if (source != null) packs.put(name, source);
				} catch (IOException | RuntimeException e) {
					errors.accept("Pack " + name + " ist defekt: " + e.getMessage());
				}
			}
		} catch (IOException e) {
			errors.accept("Resourcepack-Ordner nicht lesbar: " + e.getMessage());
		}
		return packs;
	}

	/** Entfernt verschwundene Packs aus der Reihenfolge und haengt neue unten an. */
	public static void syncOrder(Config.Mixer mixer, Map<String, PackSource> packs) {
		mixer.order.removeIf(name -> !packs.containsKey(name));
		for (String name : packs.keySet()) {
			if (!mixer.order.contains(name)) mixer.order.add(name);
		}
	}

	/** Aus welchem Pack kommt diese Textur? null = Vanilla bzw. normale Packs. */
	public static String winner(Config.Mixer mixer, Map<String, PackSource> packs, String texture) {
		String pinned = mixer.overrides.get(texture);
		if (pinned != null) {
			PackSource source = packs.get(pinned);
			if (source != null && source.textures().contains(texture)) return pinned;
		}
		for (String name : mixer.order) {
			if (!mixer.enabled.contains(name)) continue;
			PackSource source = packs.get(name);
			if (source != null && source.textures().contains(texture)) return name;
		}
		return null;
	}

	public static Map<String, String> resolve(Config.Mixer mixer, Map<String, PackSource> packs) {
		Map<String, String> result = new LinkedHashMap<>();
		for (PackSource source : packs.values()) {
			for (String texture : source.textures()) {
				if (result.containsKey(texture)) continue;
				String winner = winner(mixer, packs, texture);
				if (winner != null) result.put(texture, winner);
			}
		}
		return result;
	}

	/**
	 * Schreibt den Mix nach resourcepacks/ConstiStyles-Mix. Gibt die Anzahl Texturen zurueck.
	 * Ein vorhandener Ordner wird nur ersetzt, wenn er von diesem Mod stammt.
	 */
	public static int build(Path resourcePacks, Config.Mixer mixer, Map<String, PackSource> packs,
			String mcmeta, Consumer<String> errors) throws IOException {
		Map<String, String> plan = resolve(mixer, packs);
		if (plan.isEmpty()) throw new IOException("Keine Texturen ausgewaehlt. Aktiviere zuerst ein Pack.");

		Path target = resourcePacks.resolve(OUTPUT_NAME);
		if (Files.exists(target) && !Files.exists(target.resolve(MARKER))) {
			throw new IOException("Ordner " + OUTPUT_NAME + " stammt nicht von Consti Styles. Bitte umbenennen.");
		}
		Path temp = resourcePacks.resolve("." + OUTPUT_NAME + ".tmp");
		delete(temp);
		Files.createDirectories(temp);
		Files.writeString(temp.resolve(MARKER), "Automatisch erzeugt. Aenderungen werden ueberschrieben.\n");
		Files.write(temp.resolve("pack.mcmeta"), mcmeta.getBytes(StandardCharsets.UTF_8));

		int written = 0;
		for (Map.Entry<String, String> entry : plan.entrySet()) {
			PackSource source = packs.get(entry.getValue());
			try {
				byte[] png = source.read(entry.getKey());
				if (png == null) continue;
				Path out = temp.resolve(entry.getKey());
				Files.createDirectories(out.getParent());
				Files.write(out, png);
				byte[] meta = source.read(entry.getKey() + ".mcmeta");
				if (meta != null) Files.write(temp.resolve(entry.getKey() + ".mcmeta"), meta);
				written++;
			} catch (IOException e) {
				errors.accept("Uebersprungen: " + entry.getKey() + " (" + e.getMessage() + ")");
			}
		}
		delete(target);
		Files.move(temp, target);
		return written;
	}

	private static void delete(Path root) throws IOException {
		if (!Files.exists(root)) return;
		List<Path> all = new ArrayList<>();
		try (Stream<Path> walk = Files.walk(root)) {
			walk.forEach(all::add);
		}
		all.sort(Comparator.reverseOrder());
		for (Path path : all) Files.delete(path);
	}
}
