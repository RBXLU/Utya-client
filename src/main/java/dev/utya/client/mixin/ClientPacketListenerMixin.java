package dev.utya.client.mixin;

import dev.utya.client.util.Target;
import dev.utya.client.util.Tps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	@Inject(method = "handleSetTime", at = @At("TAIL"))
	private void utya$time(ClientboundSetTimePacket packet, CallbackInfo ci) {
		Tps.onTime(packet.gameTime());
	}

	@Inject(method = "handleDamageEvent", at = @At("TAIL"))
	private void utya$damage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level != null) Target.damage(level.getEntity(packet.entityId()), level.getEntity(packet.sourceCauseId()));
	}
}
