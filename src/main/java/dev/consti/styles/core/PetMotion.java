package dev.consti.styles.core;

/** Folge-Verhalten des Pets, ein Schritt pro Tick. Reine Rechnung ohne Minecraft. */
public final class PetMotion {
	static final double TELEPORT = 12;
	static final double KEEP = 0.35;

	public double x, y, z;
	public double previousX, previousY, previousZ;
	public float yaw;
	/** Zurueckgelegte Strecke im letzten Tick (fuer die Laufanimation). */
	public double moved;
	private boolean placed;

	public void reset() {
		placed = false;
	}

	public void tick(double ownerX, double ownerY, double ownerZ, float ownerYaw, boolean flying, long time) {
		// Zielpunkt: schraeg rechts hinter dem Spieler
		double r = Math.toRadians(ownerYaw);
		double targetX = ownerX + Math.sin(r) * 1.3 - Math.cos(r) * 0.8;
		double targetZ = ownerZ - Math.cos(r) * 1.3 - Math.sin(r) * 0.8;
		double targetY = ownerY + (flying ? 1.3 + Math.sin(time * 0.15) * 0.12 : 0);
		double dx = targetX - x;
		double dy = targetY - y;
		double dz = targetZ - z;
		if (!placed || dx * dx + dy * dy + dz * dz > TELEPORT * TELEPORT) {
			placed = true;
			x = previousX = targetX;
			y = previousY = targetY;
			z = previousZ = targetZ;
			yaw = ownerYaw;
			moved = 0;
			return;
		}
		previousX = x;
		previousY = y;
		previousZ = z;
		double flat = Math.hypot(dx, dz);
		moved = 0;
		if (flat > KEEP) {
			double step = Math.min(flat - KEEP, Math.max(0.04, flat * 0.22));
			x += dx / flat * step;
			z += dz / flat * step;
			moved = step;
			yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		} else {
			// steht: zum Spieler schauen
			yaw = (float) Math.toDegrees(Math.atan2(x - ownerX, ownerZ - z));
		}
		y += dy * 0.35;
	}
}
