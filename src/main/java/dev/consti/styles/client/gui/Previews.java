package dev.consti.styles.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.consti.styles.client.ConstiStylesClient;
import dev.consti.styles.core.PackSource;
import dev.consti.styles.core.Projection;
import dev.consti.styles.core.TextureCategory;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2f;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 3D-Vorschau direkt aus den Pack-Dateien: Items als extrudiertes Modell, Bloecke als Wuerfel.
 */
final class Previews {
	private static final int LIMIT = 48;
	private static final int MAX_SIDE = 32;
	private static final int LAYERS = 6;

	private record Image(int[] pixels, int width, int height) {
	}

	/** Eine Ebene: Ursprung, Pixelachsen u und v, Helligkeit, Tiefe. */
	private record Plane(float[] origin, float[] u, float[] v, float shade, float depth) {
	}

	private final Map<String, Image> cache = new LinkedHashMap<>(16, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Image> eldest) {
			return size() > LIMIT;
		}
	};

	/** Zeichnet in ein Quadrat der Kantenlaenge box. false, wenn die Textur nicht ladbar ist. */
	boolean draw(GuiGraphicsExtractor graphics, PackSource pack, String texture, int x, int y, int box, double yaw) {
		Image image = load(pack, texture);
		if (image == null) return false;
		TextureCategory category = TextureCategory.of(texture);
		boolean cube = category == TextureCategory.BLOCKS;
		boolean extruded = !cube && texture.contains("/textures/item/");
		Projection view = new Projection(yaw, cube ? 0.55 : 0.25);
		float side = Math.max(image.width, image.height);
		float size = box * (cube ? 0.56f : 0.82f);
		float scale = size / side;
		float hw = image.width * scale / 2;
		float hh = image.height * scale / 2;

		List<Plane> planes = new ArrayList<>();
		if (cube) {
			float s = size / 2;
			face(planes, view, image, new float[] {-s, -s, s}, new float[] {1, 0, 0}, new float[] {0, 1, 0}, scale, new float[] {0, 0, 1}, 1f);
			face(planes, view, image, new float[] {s, -s, -s}, new float[] {-1, 0, 0}, new float[] {0, 1, 0}, scale, new float[] {0, 0, -1}, 1f);
			face(planes, view, image, new float[] {s, -s, s}, new float[] {0, 0, -1}, new float[] {0, 1, 0}, scale, new float[] {1, 0, 0}, 0.7f);
			face(planes, view, image, new float[] {-s, -s, -s}, new float[] {0, 0, 1}, new float[] {0, 1, 0}, scale, new float[] {-1, 0, 0}, 0.7f);
			face(planes, view, image, new float[] {-s, -s, -s}, new float[] {1, 0, 0}, new float[] {0, 0, 1}, scale, new float[] {0, -1, 0}, 1.15f);
		} else {
			float thick = extruded ? size / 16f : 0f;
			int layers = extruded ? LAYERS : 1;
			for (int i = 0; i < layers; i++) {
				float z = layers == 1 ? 0 : -thick / 2 + thick * i / (layers - 1);
				float[] origin = view.apply(-hw, -hh, z);
				boolean outer = i == 0 || i == layers - 1;
				planes.add(new Plane(origin, view.apply(scale, 0, 0), view.apply(0, scale, 0),
						outer ? 1f : 0.6f, view.apply(0, 0, z)[2]));
			}
		}
		planes.sort(Comparator.comparingDouble(Plane::depth));
		for (Plane plane : planes) paint(graphics, image, plane, x + box / 2f, y + box / 2f);
		return true;
	}

	private static void face(List<Plane> planes, Projection view, Image image, float[] origin, float[] u, float[] v,
			float scale, float[] normal, float shade) {
		if (view.apply(normal[0], normal[1], normal[2])[2] <= 0.01f) return; // Rueckseite
		float perU = scale * Math.max(image.width, image.height) / image.width;
		float perV = scale * Math.max(image.width, image.height) / image.height;
		planes.add(new Plane(view.apply(origin[0], origin[1], origin[2]),
				view.apply(u[0] * perU, u[1] * perU, u[2] * perU), view.apply(v[0] * perV, v[1] * perV, v[2] * perV),
				shade, view.apply(normal[0], normal[1], normal[2])[2]));
	}

	private static void paint(GuiGraphicsExtractor graphics, Image image, Plane plane, float cx, float cy) {
		float ox = plane.origin[0];
		float oy = plane.origin[1];
		float ux = plane.u[0];
		float uy = plane.u[1];
		float vx = plane.v[0];
		float vy = plane.v[1];
		// Gespiegelte Ebenen wuerden weggecullt: u-Achse umdrehen und Pixel rueckwaerts lesen.
		boolean mirrored = ux * vy - uy * vx < 0;
		if (mirrored) {
			ox += ux * image.width;
			oy += uy * image.width;
			ux = -ux;
			uy = -uy;
		}
		graphics.pose().pushMatrix();
		graphics.pose().translate(cx, cy);
		graphics.pose().mul(new Matrix3x2f(ux, uy, vx, vy, ox, oy));
		for (int row = 0; row < image.height; row++) {
			int start = 0;
			while (start < image.width) {
				int color = pixel(image, mirrored, start, row);
				int end = start + 1;
				while (end < image.width && pixel(image, mirrored, end, row) == color) end++;
				if ((color >>> 24) > 16) graphics.fill(start, row, end, row + 1, shade(color, plane.shade));
				start = end;
			}
		}
		graphics.pose().popMatrix();
	}

	private static int pixel(Image image, boolean mirrored, int x, int y) {
		return image.pixels[y * image.width + (mirrored ? image.width - 1 - x : x)];
	}

	private static int shade(int argb, float factor) {
		int r = Math.min(255, (int) (((argb >> 16) & 0xFF) * factor));
		int g = Math.min(255, (int) (((argb >> 8) & 0xFF) * factor));
		int b = Math.min(255, (int) ((argb & 0xFF) * factor));
		return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
	}

	private Image load(PackSource pack, String texture) {
		String key = pack.name() + "|" + texture;
		if (cache.containsKey(key)) return cache.get(key);
		Image result = null;
		try {
			byte[] data = pack.read(texture);
			if (data != null) {
				try (NativeImage source = NativeImage.read(new ByteArrayInputStream(data))) {
					int width = source.getWidth();
					int height = source.getHeight();
					// Animierte Texturen sind hohe Streifen: nur das erste Bild.
					if (height > width && height % width == 0) height = width;
					float factor = Math.max(1f, Math.max(width, height) / (float) MAX_SIDE);
					int w = Math.max(1, Math.round(width / factor));
					int h = Math.max(1, Math.round(height / factor));
					int[] pixels = new int[w * h];
					for (int y = 0; y < h; y++) {
						for (int x = 0; x < w; x++) {
							pixels[y * w + x] = source.getPixel((int) (x * factor), (int) (y * factor));
						}
					}
					result = new Image(pixels, w, h);
				}
			}
		} catch (Exception e) {
			ConstiStylesClient.LOGGER.warn("Keine Vorschau fuer {}: {}", key, e.getMessage());
		}
		cache.put(key, result);
		return result;
	}

	void clear() {
		cache.clear();
	}
}
