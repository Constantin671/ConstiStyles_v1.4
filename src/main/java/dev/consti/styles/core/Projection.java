package dev.consti.styles.core;

/** Orthografische 3D-Drehung fuer die Item-Vorschau. x nach rechts, y nach unten, z zum Betrachter. */
public record Projection(double yaw, double pitch) {
	/** Ergebnis: Bildschirm-x, Bildschirm-y, Tiefe (groesser = naeher). */
	public float[] apply(float x, float y, float z) {
		double rx = x * Math.cos(yaw) + z * Math.sin(yaw);
		double rz = -x * Math.sin(yaw) + z * Math.cos(yaw);
		double ry = y * Math.cos(pitch) + rz * Math.sin(pitch);
		double depth = -y * Math.sin(pitch) + rz * Math.cos(pitch);
		return new float[] {(float) rx, (float) ry, (float) depth};
	}
}
