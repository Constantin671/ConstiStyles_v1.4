package dev.consti.styles.core;

import java.util.ArrayList;
import java.util.List;

/** Flache Schockwelle: ein Ring, der sich waagerecht ausbreitet und verblasst. Ursprung in der Mitte. */
public final class Shockwave {
	public static final int TICKS = 14;
	private static final int SEGMENTS = 64;

	private Shockwave() {
	}

	public static List<GhostModel.Quad> quads(float t) {
		t = Math.max(0f, Math.min(1f, t));
		float eased = 1f - (1f - t) * (1f - t) * (1f - t);
		float radius = 0.3f + 2.9f * eased;
		float fade = 1f - t * t;
		List<GhostModel.Quad> out = new ArrayList<>();
		ring(out, radius - 0.7f, radius - 0.18f, 0.22f * fade); // weicher Nachlauf
		ring(out, radius - 0.18f, radius + 0.06f, 0.95f * fade); // helle Kante
		ring(out, radius + 0.06f, radius + 0.28f, 0.35f * fade); // Schein nach aussen
		return out;
	}

	private static void ring(List<GhostModel.Quad> out, float inner, float outer, float alpha) {
		inner = Math.max(0f, inner);
		for (int i = 0; i < SEGMENTS; i++) {
			double a = Math.PI * 2 * i / SEGMENTS;
			double b = Math.PI * 2 * (i + 1) / SEGMENTS;
			float[] p = {(float) Math.cos(a) * inner, 0, (float) Math.sin(a) * inner,
					(float) Math.cos(a) * outer, 0, (float) Math.sin(a) * outer,
					(float) Math.cos(b) * outer, 0, (float) Math.sin(b) * outer,
					(float) Math.cos(b) * inner, 0, (float) Math.sin(b) * inner};
			// Von oben und von unten sichtbar
			float[] back = {p[9], 0, p[11], p[6], 0, p[8], p[3], 0, p[5], p[0], 0, p[2]};
			out.add(new GhostModel.Quad(p, alpha));
			out.add(new GhostModel.Quad(back, alpha));
		}
	}
}
