package dev.consti.styles.client;

import dev.consti.styles.core.Config;
import dev.consti.styles.core.KillTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Erkennt eigene Kills aus den Daten, die der Client ohnehin bekommt, und zeigt eine Schockwelle. */
public final class KillEffects {
	/** Brusthoehe als Anteil der Koerperhoehe. */
	private static final double CHEST = 0.68;

	private final KillTracker<LivingEntity> tracker = new KillTracker<>();
	private ClientLevel level;
	private long ticks;

	void hit(Entity entity) {
		if (accepts(entity)) tracker.hit(entity.getId(), ticks, (LivingEntity) entity);
	}

	void damage(int targetId, int causeId) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null || causeId < 0) return;
		if (causeId != client.player.getId()) {
			tracker.claimedByOther(targetId);
			return;
		}
		Entity target = client.level.getEntity(targetId);
		if (target != null) hit(target);
	}

	private boolean accepts(Entity entity) {
		Config.Kill settings = ConstiStylesClient.store().config().kill;
		if (!settings.enabled || !(entity instanceof LivingEntity) || entity == Minecraft.getInstance().player) return false;
		return !settings.playersOnly || entity instanceof Player;
	}

	void died(int entityId) {
		tracker.died(entityId, this::onKill);
	}

	private void onKill(LivingEntity target) {
		if (!ConstiStylesClient.store().config().kill.enabled) return;
		ConstiStylesClient.LOGGER.info("Kill erkannt: {}", target.getId());
		show(target.getX(), target.getY() + target.getBbHeight() * CHEST, target.getZ());
	}

	/** Server, die statt zu toeten den Gegner entfernen: nur Spieler in der Naehe zaehlen. */
	private boolean vanishedCounts(LivingEntity target) {
		Minecraft client = Minecraft.getInstance();
		return target instanceof Player && client.player != null && client.player.distanceTo(target) < 32;
	}

	void tick(Minecraft client) {
		if (client.level != level) {
			level = client.level;
			tracker.clear();
			ConstiStylesClient.chams().clear();
		}
		if (level == null || client.isPaused()) return;
		ticks++;
		tracker.tick(ticks, this::status, this::vanishedCounts, this::onKill);
	}

	private KillTracker.Status<LivingEntity> status(int id) {
		if (!(level.getEntity(id) instanceof LivingEntity living)) {
			return new KillTracker.Status<>(KillTracker.State.GONE, null);
		}
		boolean dead = living.isDeadOrDying() || (living instanceof Player player && player.isSpectator());
		return new KillTracker.Status<>(dead ? KillTracker.State.DEAD : KillTracker.State.ALIVE, living);
	}

	private void show(double x, double y, double z) {
		Config.Kill settings = ConstiStylesClient.store().config().kill;
		ConstiStylesClient.chams().shockwave(x, y, z, settings.color);
		Minecraft client = Minecraft.getInstance();
		if (settings.sound && client.level != null) {
			client.level.playLocalSound(x, y, z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.7f, 1.0f, false);
		}
	}

	/** Testwelle vier Bloecke vor dem Spieler; false ausserhalb einer Welt. */
	public boolean preview() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null) return false;
		Vec3 look = client.player.getLookAngle();
		double length = Math.max(0.01, Math.hypot(look.x, look.z));
		show(client.player.getX() + look.x / length * 4, client.player.getY() + 1.8 * CHEST,
				client.player.getZ() + look.z / length * 4);
		return true;
	}
}
