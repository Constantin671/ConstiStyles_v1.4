package dev.consti.styles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.consti.styles.core.Config;
import dev.consti.styles.core.PetMob;
import dev.consti.styles.core.PetMotion;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Mini-Begleiter. Die Entity wird nie in die Welt eingefuegt, sondern nur gezeichnet: keine Kollision,
 * nicht anklickbar, der Server erfaehrt nichts davon.
 */
public final class PetCompanion {
	private final PetMotion motion = new PetMotion();
	private Entity entity;
	private ClientLevel level;
	private String mob = "";
	private float size;
	private String name = "";
	private boolean broken;

	/** Nach einer Aenderung im Menue erneut versuchen. */
	public void refresh() {
		broken = false;
		entity = null;
	}

	void tick(Minecraft client) {
		Config.Pet settings = ConstiStylesClient.store().config().pet;
		if (!settings.enabled || client.level == null || client.player == null || broken) {
			entity = null;
			return;
		}
		if (client.isPaused()) return;
		if (entity == null || client.level != level || !settings.mob.equals(mob) || settings.size != size) {
			create(client.level, settings);
			if (entity == null) return;
		}
		if (!settings.name.equals(name)) applyName(settings.name);
		PetMob type = PetMob.byId(mob);
		motion.tick(client.player.getX(), client.player.getY(), client.player.getZ(), client.player.getYRot(),
				type.flying(), client.level.getGameTime());
		entity.tickCount++;
		if (entity instanceof LivingEntity living) {
			living.walkAnimation.update((float) Math.min(1, motion.moved * 4), 0.4f, 1f);
		}
	}

	private void create(ClientLevel target, Config.Pet settings) {
		level = target;
		mob = settings.mob;
		size = settings.size;
		motion.reset();
		entity = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath("minecraft", mob))
				.create(target, EntitySpawnReason.SPAWN_ITEM_USE);
		if (!(entity instanceof LivingEntity living)) {
			fail("Mob nicht verfügbar: " + mob, null);
			return;
		}
		AttributeInstance scale = living.getAttribute(Attributes.SCALE);
		if (scale != null) scale.setBaseValue(size);
		living.refreshDimensions();
		applyName(settings.name);
	}

	private void applyName(String value) {
		name = value;
		boolean named = !value.isBlank();
		entity.setCustomName(named ? Component.literal(value) : null);
		entity.setCustomNameVisible(named);
	}

	void render(LevelRenderContext context) {
		if (entity == null || broken) return;
		Minecraft client = Minecraft.getInstance();
		if (client.level != level) return;
		float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		double x = motion.previousX + (motion.x - motion.previousX) * partial;
		double y = motion.previousY + (motion.y - motion.previousY) * partial;
		double z = motion.previousZ + (motion.z - motion.previousZ) * partial;
		try {
			entity.snapTo(x, y, z, motion.yaw, 0);
			if (entity instanceof LivingEntity living) {
				living.yBodyRot = living.yBodyRotO = motion.yaw;
				living.yHeadRot = living.yHeadRotO = motion.yaw;
			}
			EntityRenderDispatcher dispatcher = client.getEntityRenderDispatcher();
			EntityRenderState state = dispatcher.extractEntity(entity, partial);
			Vec3 camera = context.levelState().cameraRenderState.pos;
			PoseStack stack = context.poseStack();
			dispatcher.submit(state, context.levelState().cameraRenderState, state.x - camera.x, state.y - camera.y,
					state.z - camera.z, stack, context.submitNodeCollector());
		} catch (RuntimeException e) {
			fail("Pet kann nicht gezeichnet werden: " + mob, e);
		}
	}

	private void fail(String message, Exception error) {
		broken = true;
		entity = null;
		ConstiStylesClient.LOGGER.error(message, error);
	}
}
