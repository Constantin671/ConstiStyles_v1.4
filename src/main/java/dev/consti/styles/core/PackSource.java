package dev.consti.styles.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Ein Resourcepack (Ordner oder ZIP). Nur Texturen unter assets/<namespace>/textures/ werden gelesen. */
public final class PackSource {
	private static final Pattern TEXTURE = Pattern.compile("assets/[a-z0-9_.-]+/textures/[a-z0-9_./-]+\\.png");
	static final int MAX_FILE_BYTES = 16 * 1024 * 1024;

	private final String name;
	private final Path path;
	private final boolean zip;
	private final Set<String> textures;

	private PackSource(String name, Path path, boolean zip, Set<String> textures) {
		this.name = name;
		this.path = path;
		this.zip = zip;
		this.textures = textures;
	}

	public String name() {
		return name;
	}

	public Set<String> textures() {
		return textures;
	}

	static boolean isSafeTexture(String entry) {
		return TEXTURE.matcher(entry).matches() && !entry.contains("..") && !entry.contains("//");
	}

	/** Gibt null zurueck, wenn der Pfad kein Resourcepack ist. */
	public static PackSource open(Path path) throws IOException {
		String name = path.getFileName().toString();
		Set<String> found = new TreeSet<>();
		if (Files.isDirectory(path)) {
			if (!Files.isRegularFile(path.resolve("pack.mcmeta"))) return null;
			Path assets = path.resolve("assets");
			if (Files.isDirectory(assets)) {
				try (Stream<Path> files = Files.walk(assets, FileVisitOption.FOLLOW_LINKS)) {
					files.filter(Files::isRegularFile)
							.map(f -> path.relativize(f).toString().replace('\\', '/'))
							.filter(PackSource::isSafeTexture)
							.forEach(found::add);
				}
			}
			return new PackSource(name, path, false, Collections.unmodifiableSet(found));
		}
		if (!name.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) return null;
		try (ZipFile file = new ZipFile(path.toFile())) {
			if (file.getEntry("pack.mcmeta") == null) return null;
			file.stream().map(ZipEntry::getName).filter(PackSource::isSafeTexture).forEach(found::add);
		}
		return new PackSource(name, path, true, Collections.unmodifiableSet(found));
	}

	/** Liest eine Datei aus dem Pack, null wenn sie fehlt. */
	public byte[] read(String entry) throws IOException {
		if (!zip) {
			Path file = path.resolve(entry);
			if (!Files.isRegularFile(file)) return null;
			if (Files.size(file) > MAX_FILE_BYTES) throw new IOException("Datei zu gross: " + entry);
			return Files.readAllBytes(file);
		}
		try (ZipFile file = new ZipFile(path.toFile())) {
			ZipEntry found = file.getEntry(entry);
			if (found == null) return null;
			try (InputStream in = file.getInputStream(found)) {
				byte[] data = in.readNBytes(MAX_FILE_BYTES + 1);
				if (data.length > MAX_FILE_BYTES) throw new IOException("Datei zu gross: " + entry);
				return data;
			}
		}
	}
}
