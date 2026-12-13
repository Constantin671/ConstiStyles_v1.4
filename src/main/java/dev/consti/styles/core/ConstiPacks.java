package dev.consti.styles.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Die mitgelieferten "Consti Classic"-Packs. */
public final class ConstiPacks {
	public record Style(String id, String label, int color) {
		public String fileName() {
			// Ohne Umlaute, wie die Originaldateien
			return "Consti Classic " + label.replace("ü", "ue").replace("ß", "ss") + ".zip";
		}
	}

	public static final List<Style> ALL = List.of(
			new Style("rot", "Rot", 0xFF2A2A), new Style("orange", "Orange", 0xFF8C1A),
			new Style("gelb", "Gelb", 0xFFD21A), new Style("limette", "Limette", 0x9BE22D),
			new Style("dunkelgruen", "Dunkelgrün", 0x1F6B3A), new Style("mintgruen", "Mintgrün", 0x7DEBC0),
			new Style("tuerkis", "Türkis", 0x1FD1C4), new Style("hellblau", "Hellblau", 0x5BC8FF),
			new Style("marineblau", "Marineblau", 0x1F3A8A), new Style("lila", "Lila", 0x8A4FD0),
			new Style("pink", "Pink", 0xFF4FB8), new Style("burgundy", "Burgundy", 0x800020),
			new Style("braun", "Braun", 0x8B5A2B), new Style("schwarz", "Schwarz", 0x1A1A1E),
			new Style("hellgrau", "Hellgrau", 0xBFC3C8), new Style("weiss", "Weiß", 0xF5F5F5));

	private ConstiPacks() {
	}

	/** Legt fehlende Packs im Resourcepack-Ordner ab. Vorhandene Dateien werden nie ueberschrieben. */
	public static void extract(Path resourcePacks, Function<String, InputStream> resource, Consumer<String> errors) {
		try {
			Files.createDirectories(resourcePacks);
		} catch (IOException e) {
			errors.accept("Resourcepack-Ordner nicht anlegbar: " + e.getMessage());
			return;
		}
		for (Style style : ALL) {
			Path target = resourcePacks.resolve(style.fileName());
			if (Files.exists(target)) continue;
			Path temp = resourcePacks.resolve("." + style.id() + ".tmp");
			try (InputStream in = resource.apply("/consti_packs/" + style.id() + ".zip")) {
				if (in == null) {
					errors.accept("Pack fehlt in der Mod: " + style.id());
					continue;
				}
				Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
				Files.move(temp, target);
			} catch (IOException e) {
				errors.accept("Pack " + style.label() + " nicht kopiert: " + e.getMessage());
			}
		}
	}
}
