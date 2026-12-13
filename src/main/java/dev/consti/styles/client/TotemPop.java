package dev.consti.styles.client;

import dev.consti.styles.core.Config;
import dev.consti.styles.core.TotemSound;
import dev.consti.styles.core.TotemStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

import java.util.Random;

/** Eigene Totem-Pop-Animation im HUD (nur eigener Spieler) plus Welt-Partikel. */
public final class TotemPop {
	private static final long BASE_MILLIS = 2000;

	private long startedAt = -1;
	private final Random random = new Random();

	/** true, wenn der Vanilla-Effekt ersetzt wurde. */
	boolean pop(Minecraft client, Entity entity) {
		Config.Totem settings = ConstiStylesClient.store().config().totem;
		boolean self = entity == client.player;
		if (settings.worldParticles) {
			DustParticleOptions dust = new DustParticleOptions(settings.color, 1.4f);
			for (int i = 0; i < 40; i++) {
				client.level.addParticle(dust,
						entity.getX() + (random.nextDouble() - 0.5) * 1.6,
						entity.getY() + random.nextDouble() * 2.0,
						entity.getZ() + (random.nextDouble() - 0.5) * 1.6, 0, 0.05, 0);
			}
		}
		if (!self) return false;
		play();
		playSound(client, settings);
		return settings.replaceVanilla;
	}

	public void play() {
		startedAt = System.currentTimeMillis();
	}

	public void preview() {
		play();
		playSound(Minecraft.getInstance(), ConstiStylesClient.store().config().totem);
	}

	private static void playSound(Minecraft client, Config.Totem settings) {
		SoundEvent sound = sound(settings.sound);
		if (sound == null || client.level == null || client.player == null) return;
		client.level.playLocalSound(client.player.getX(), client.player.getY(), client.player.getZ(),
				sound, SoundSource.PLAYERS, settings.volume, 1.0f, false);
	}

	private static SoundEvent sound(TotemSound choice) {
		return switch (choice) {
			case OFF -> null;
			case TOTEM -> SoundEvents.TOTEM_USE;
			case CHIME -> SoundEvents.AMETHYST_BLOCK_CHIME;
			case THUNDER -> SoundEvents.LIGHTNING_BOLT_THUNDER;
			case LEVELUP -> SoundEvents.PLAYER_LEVELUP;
		};
	}

	void tick() {
		if (startedAt >= 0 && progress() >= 1f) startedAt = -1;
	}

	private float progress() {
		Config.Totem settings = ConstiStylesClient.store().config().totem;
		return (System.currentTimeMillis() - startedAt) / (BASE_MILLIS / settings.speed);
	}

	void renderHud(GuiGraphicsExtractor graphics) {
		if (startedAt < 0) return;
		float t = progress();
		if (t >= 1f) return;
		draw(graphics, graphics.guiWidth() / 2f, graphics.guiHeight() / 2f, graphics.guiHeight(), t);
	}

	/** Zeichnet die Animation zentriert um (cx, cy); area ist die Bezugshoehe (HUD oder Vorschau). */
	public void draw(GuiGraphicsExtractor graphics, float cx, float cy, float area, float t) {
		Config.Totem settings = ConstiStylesClient.store().config().totem;
		TotemStyle.Frame frame = settings.style.frame(t);
		float x = cx + frame.dx() * area;
		float y = cy + frame.dy() * area;
		float pixels = area * 0.32f * settings.size * frame.scale();
		int rgb = settings.color;
		float fade = Math.max(0f, 1f - t);
		Matrix3x2fStack pose = graphics.pose();

		// Strahlen hinter dem Totem
		for (int i = 0; i < 12; i++) {
			pose.pushMatrix();
			pose.translate(x, y);
			pose.rotate((float) (Math.PI * 2 * i / 12) + t * 1.5f);
			int length = (int) (pixels * (0.7f + 0.3f * t));
			graphics.fill((int) (pixels * 0.45f), -1, length, 1, argb((int) (150 * fade), rgb));
			pose.popMatrix();
		}
		if (settings.particles) {
			int size = Math.max(1, (int) (area / 130));
			for (int i = 0; i < 36; i++) {
				double angle = i * 2.399963 + i % 3;
				float distance = area * settings.size * (0.08f + 0.35f * t * (0.4f + (i % 7) / 10f));
				int px = (int) (x + Math.cos(angle) * distance);
				int py = (int) (y + Math.sin(angle) * distance + t * t * area * 0.12f);
				graphics.fill(px, py, px + size, py + size, argb((int) (255 * fade), rgb));
			}
		}
		if (pixels >= 1f) {
			pose.pushMatrix();
			pose.translate(x, y);
			pose.rotate(frame.rotation());
			pose.scale(pixels / 16f);
			pose.translate(-8f, -8f);
			graphics.fakeItem(new ItemStack(Items.TOTEM_OF_UNDYING), 0, 0);
			pose.popMatrix();
		}
	}

	private static int argb(int alpha, int rgb) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | rgb;
	}
}
