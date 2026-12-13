package dev.consti.styles.mixin;

import dev.consti.styles.client.ConstiStylesClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nur lesende Beobachtung der Serverpakete. Paket-Handler laufen zuerst auf dem Netzwerk-Thread und
 * werden dann auf dem Spiel-Thread wiederholt; reagiert wird nur auf dem Spiel-Thread.
 */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	@Inject(method = "handleEntityEvent", at = @At("HEAD"), cancellable = true, require = 0)
	private void consti_styles$entityEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
		if (Minecraft.getInstance().isSameThread() && ConstiStylesClient.onEntityEvent(packet)) {
			ci.cancel();
		}
	}

	@Inject(method = "handleDamageEvent", at = @At("HEAD"), require = 0)
	private void consti_styles$damage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
		if (Minecraft.getInstance().isSameThread()) {
			ConstiStylesClient.onDamage(packet.entityId(), packet.sourceCauseId());
		}
	}
}
