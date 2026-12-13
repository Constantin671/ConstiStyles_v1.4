package dev.consti.styles.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Pop Chams: eine einfarbige Spielerfigur aus sechs Quadern. Reine Geometrie, Ursprung an den Fuessen.
 */
public final class GhostModel {
	/** Haltung zum Zeitpunkt des Pops; Winkel in Grad. */
	public record Pose(float bodyYaw, float headYaw, float headPitch, boolean crouching) {
	}

	/** Vier Ecken (x,y,z) und Deckkraft 0..1. */
	public record Quad(float[] corners, float alpha) {
	}

	private static final float PIXEL = 1.8f / 32f;
	/** min x,y,z und max x,y,z in Modellpixeln: Kopf, Koerper, Arme, Beine. */
	private static final float[][] PARTS = {
			{-4, 24, -4, 4, 32, 4}, {-4, 12, -2, 4, 24, 2},
			{-8, 12, -2, -4, 24, 2}, {4, 12, -2, 8, 24, 2},
			{-4, 0, -2, 0, 12, 2}, {0, 0, -2, 4, 12, 2}};
	/** Eckenreihenfolge wie im Fabric-Beispiel fuer gefuellte Quader. Bit 0 = x, 1 = y, 2 = z. */
	private static final int[][] FACES = {
			{0, 1, 3, 2}, {5, 4, 6, 7}, {4, 0, 2, 6}, {1, 5, 7, 3}, {2, 3, 7, 6}, {4, 5, 1, 0}};

	private GhostModel() {
	}

	public static List<Quad> quads(float t, Pose pose) {
		t = Math.max(0f, Math.min(1f, t));
		List<Quad> out = new ArrayList<>();
		float alpha = 0.6f * (1f - t * t);
		for (int part = 0; part < PARTS.length; part++) box(out, PARTS[part], part, t, pose, alpha);
		return out;
	}

	private static void box(List<Quad> out, float[] b, int part, float t, Pose pose, float alpha) {
		float[][] v = new float[8][];
		for (int i = 0; i < 8; i++) {
			float x = (i & 1) == 0 ? b[0] : b[3];
			float y = (i & 2) == 0 ? b[1] : b[4];
			float z = (i & 4) == 0 ? b[2] : b[5];
			v[i] = vertex(x, y, z, part, t, pose);
		}
		for (int[] face : FACES) {
			float[] corners = new float[12];
			for (int c = 0; c < 4; c++) System.arraycopy(v[face[c]], 0, corners, c * 3, 3);
			out.add(new Quad(corners, alpha));
		}
	}

	private static float[] vertex(float x, float y, float z, int part, float t, Pose pose) {
		double yaw = pose.bodyYaw;
		if (part == 0) {
			// Kopf: Neigung um den Halsansatz, eigene Blickrichtung
			double pitch = Math.toRadians(pose.headPitch);
			float dy = y - 24;
			float ny = (float) (dy * Math.cos(pitch) - z * Math.sin(pitch));
			z = (float) (dy * Math.sin(pitch) + z * Math.cos(pitch));
			y = 24 + ny;
			yaw = pose.headYaw;
		}
		if (pose.crouching && part < 4) {
			y -= 3;
			z += (y - 9) * 0.3f;
		}
		double a = Math.toRadians(yaw);
		float lx = x * PIXEL;
		float lz = z * PIXEL;
		return new float[] {(float) (lx * Math.cos(a) - lz * Math.sin(a)), y * PIXEL + t * 1.6f,
				(float) (lx * Math.sin(a) + lz * Math.cos(a))};
	}
}
