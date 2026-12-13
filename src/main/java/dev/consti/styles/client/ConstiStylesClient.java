package dev.consti.styles.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.consti.styles.client.gui.ConstiScreen;
import dev.consti.styles.core.ConfigStore;
import dev.consti.styles.core.ConstiPacks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ConstiStylesClient implements ClientModInitializer {
	public static final String ID = "consti_styles";
	public static final Logger LOGGER = LoggerFactory.getLogger("Consti Styles");
	private static final byte TOTEM_EVENT = 35;
	private static final byte DEATH_EVENT = 3;
	private static final PopChams CHAMS = new PopChams();
	private static final PetCompanion PET = new PetCompanion();

	private static ConfigStore store;
	private static KeyMapping menuKey;
	private static final TotemPop TOTEM = new TotemPop();
	private static final KillEffects KILLS = new KillEffects();
	private static MixerService mixer;

	@Override
	public void onInitializeClient() {
		store = new ConfigStore(FabricLoader.getInstance().getConfigDir().resolve("consti-styles"), LOGGER::warn);
		var packFolder = FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
		mixer = new MixerService(packFolder);
		// Vor dem ersten Oeffnen des Menues die eigenen Packs bereitstellen
		ConstiPacks.extract(packFolder, ConstiStylesClient.class::getResourceAsStream, LOGGER::warn);

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.consti_styles.open_menu",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				client.gui.setScreen(new ConstiScreen(null));
			}
			guard("Kill-Effekte", () -> KILLS.tick(client));
			guard("Totem", TOTEM::tick);
			guard("Pet", () -> PET.tick(client));
		});

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && player == Minecraft.getInstance().player && !player.isSpectator()) {
				KILLS.hit(entity);
			}
			return InteractionResult.PASS;
		});

		LevelRenderEvents.COLLECT_SUBMITS.register(context -> guard("Pop Chams", () -> CHAMS.render(context)));
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> guard("Pet", () -> PET.render(context)));

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(ID, "totem_pop"),
				(graphics, delta) -> guard("Totem-Anzeige", () -> TOTEM.renderHud(graphics)));
	}

	/** true = Vanilla-Verarbeitung unterdruecken. */
	public static boolean onEntityEvent(ClientboundEntityEventPacket packet) {
		Minecraft client = Minecraft.getInstance();
		byte id = packet.getEventId();
		if ((id != TOTEM_EVENT && id != DEATH_EVENT) || client.level == null) return false;
		try {
			Entity entity = packet.getEntity(client.level);
			if (entity == null) return false;
			if (id == DEATH_EVENT) {
				KILLS.died(entity.getId());
				return false;
			}
			chams(client, entity);
			return store.config().totem.enabled && TOTEM.pop(client, entity);
		} catch (RuntimeException e) {
			LOGGER.error("Ereignis konnte nicht verarbeitet werden", e);
			return false;
		}
	}

	private static void chams(Minecraft client, Entity entity) {
		var settings = store.config().chams;
		if (!settings.enabled || !(entity instanceof LivingEntity living)) return;
		if (entity == client.player && !settings.self) return;
		CHAMS.spawn(entity.getX(), entity.getY(), entity.getZ(), PopChams.poseOf(living),
				settings.color, settings.duration);
	}

	public static PetCompanion pet() {
		return PET;
	}

	public static PopChams chams() {
		return CHAMS;
	}

	public static void onDamage(int targetId, int causeId) {
		guard("Schadensereignis", () -> KILLS.damage(targetId, causeId));
	}

	private static void guard(String what, Runnable action) {
		try {
			action.run();
		} catch (RuntimeException e) {
			LOGGER.error("Fehler in: {}", what, e);
		}
	}

	public static ConfigStore store() {
		return store;
	}

	public static KeyMapping menuKey() {
		return menuKey;
	}

	public static TotemPop totem() {
		return TOTEM;
	}

	public static KillEffects kills() {
		return KILLS;
	}

	public static MixerService mixer() {
		return mixer;
	}
}
