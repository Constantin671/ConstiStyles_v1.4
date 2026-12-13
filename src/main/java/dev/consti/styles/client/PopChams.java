package dev.consti.styles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.consti.styles.core.GhostModel;
import dev.consti.styles.core.Shockwave;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Zeichnet Geisterfiguren und Schockwellen in die Welt (rein lokal, nicht durch Waende sichtbar). */
public final class PopChams {
	private record Ghost(double x, double y, double z, GhostModel.Pose pose,
			int color, long start, long millis) {
	}

	private record Wave(double x, double y, double z, int color, long start) {
	}

	private final List<Ghost> ghosts = new ArrayList<>();
	private final List<Wave> waves = new ArrayList<>();

	void shockwave(double x, double y, double z, int color) {
		if (waves.size() >= 12) waves.remove(0);
		waves.add(new Wave(x, y, z, color, System.currentTimeMillis()));
	}

	static GhostModel.Pose poseOf(LivingEntity entity) {
		return new GhostModel.Pose(entity.yBodyRot, entity.getYHeadRot(), entity.getXRot(), entity.isCrouching());
	}

	void spawn(double x, double y, double z, GhostModel.Pose pose, int color, float seconds) {
		if (ghosts.size() >= 12) ghosts.remove(0);
		ghosts.add(new Ghost(x, y, z, pose, color, System.currentTimeMillis(), (long) (seconds * 1000)));
	}

	void clear() {
		ghosts.clear();
		waves.clear();
	}

	void render(LevelRenderContext context) {
		long now = System.currentTimeMillis();
		long waveMillis = Shockwave.TICKS * 50L;
		ghosts.removeIf(g -> now - g.start >= g.millis);
		waves.removeIf(w -> now - w.start >= waveMillis);
		if (ghosts.isEmpty() && waves.isEmpty()) return;
		Vec3 camera = context.levelState().cameraRenderState.pos;
		for (Ghost g : ghosts) {
			draw(context, camera, g.x, g.y, g.z, g.color, GhostModel.quads((now - g.start) / (float) g.millis, g.pose));
		}
		for (Wave w : waves) {
			draw(context, camera, w.x, w.y, w.z, w.color, Shockwave.quads((now - w.start) / (float) waveMillis));
		}
	}

	private static void draw(LevelRenderContext context, Vec3 camera, double x, double y, double z, int color,
			List<GhostModel.Quad> quads) {
		PoseStack stack = context.poseStack();
		stack.pushPose();
		stack.translate(x - camera.x, y - camera.y, z - camera.z);
		context.submitNodeCollector().submitCustomGeometry(stack, RenderTypes.debugFilledBox(), (pose, buffer) -> {
			for (GhostModel.Quad quad : quads) {
				int argb = ((int) (quad.alpha() * 255) << 24) | color;
				float[] c = quad.corners();
				for (int i = 0; i < 12; i += 3) {
					buffer.addVertex(pose, c[i], c[i + 1], c[i + 2]).setColor(argb);
				}
			}
		});
		stack.popPose();
	}

	/** Testfigur drei Bloecke vor dem Spieler. */
	public boolean preview() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) return false;
		var settings = ConstiStylesClient.store().config().chams;
		Vec3 look = client.player.getLookAngle();
		double length = Math.max(0.01, Math.hypot(look.x, look.z));
		float facing = client.player.getYRot() + 180;
		spawn(client.player.getX() + look.x / length * 3, client.player.getY(), client.player.getZ() + look.z / length * 3,
				new GhostModel.Pose(facing, facing, 0, false), settings.color, settings.duration);
		return true;
	}
}
