package dev.consti.styles.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Laedt und speichert config.json und presets.json. Defekte Dateien werden gesichert, nicht geloescht. */
public final class ConfigStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path configFile;
	private final Path presetFile;
	private final Consumer<String> errors;
	private Config config;
	private final List<Preset> presets = new ArrayList<>();

	public ConfigStore(Path directory, Consumer<String> errors) {
		this.configFile = directory.resolve("config.json");
		this.presetFile = directory.resolve("presets.json");
		this.errors = errors;
		Config loaded = read(configFile, Config.class);
		this.config = (loaded == null ? new Config() : loaded).sanitize();
		Preset[] stored = read(presetFile, Preset[].class);
		if (stored != null) {
			for (Preset preset : stored) {
				if (preset != null && preset.valid()) presets.add(preset);
			}
		}
	}

	public Config config() {
		return config;
	}

	public List<Preset> presets() {
		return presets;
	}

	public void save() {
		write(configFile, config);
	}

	public void savePreset(String name, Preset.Scope scope) {
		String clean = name == null ? "" : name.strip();
		if (clean.isEmpty()) clean = "Preset " + (presets.size() + 1);
		Preset preset = new Preset(clean, scope, GSON.fromJson(GSON.toJson(config), Config.class).sanitize());
		presets.removeIf(p -> p.name.equalsIgnoreCase(preset.name));
		presets.add(preset);
		write(presetFile, presets);
	}

	public void loadPreset(Preset preset) {
		Config copy = GSON.fromJson(GSON.toJson(preset.data), Config.class).sanitize();
		if (preset.scope.includes(Preset.Scope.TOTEM)) {
			config.totem = copy.totem;
			config.chams = copy.chams;
		}
		if (preset.scope.includes(Preset.Scope.KILL)) config.kill = copy.kill;
		if (preset.scope.includes(Preset.Scope.MIXER)) config.mixer = copy.mixer;
		if (preset.scope == Preset.Scope.ALL) config.pet = copy.pet;
		save();
	}

	public void deletePreset(Preset preset) {
		presets.remove(preset);
		write(presetFile, presets);
	}

	public void reset() {
		config = new Config().sanitize();
		save();
	}

	private <T> T read(Path file, Class<T> type) {
		if (!Files.exists(file)) return null;
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			return GSON.fromJson(reader, type);
		} catch (IOException | RuntimeException e) {
			errors.accept("Konnte " + file.getFileName() + " nicht lesen: " + e.getMessage());
			try {
				Files.copy(file, file.resolveSibling(file.getFileName() + ".defekt"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException backup) {
				errors.accept("Sicherung fehlgeschlagen: " + backup.getMessage());
			}
			return null;
		}
	}

	private void write(Path file, Object value) {
		try {
			Files.createDirectories(file.getParent());
			Path temp = file.resolveSibling(file.getFileName() + ".tmp");
			try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
				GSON.toJson(value, writer);
			}
			try {
				Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			errors.accept("Konnte " + file.getFileName() + " nicht speichern: " + e.getMessage());
		}
	}
}
