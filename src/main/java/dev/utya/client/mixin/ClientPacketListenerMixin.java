package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.utya.client.Modules;
import dev.utya.client.util.Target;
import dev.utya.client.util.Tps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.phys.Vec3;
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

	@Inject(method = "handleExplosion", at = @At("TAIL"))
	private void utya$surprise(ClientboundExplodePacket packet, CallbackInfo ci) {
		Modules.COMPANION.explosion(packet.center());
	}

	@WrapOperation(method = "handleExplosion", at = @At(value = "INVOKE", target = "Ljava/util/Optional;ifPresent(Ljava/util/function/Consumer;)V", ordinal = 1))
	private void utya$explosionParticle(Optional<?> particle, Consumer<?> spawn, Operation<Void> original, @Local(argsOnly = true) ClientboundExplodePacket packet) {
		if (!Modules.EXPLOSIONS.replaces(packet)) original.call(particle, spawn);
	}

	@WrapOperation(method = "handleExplosion", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;trackExplosionEffects(Lnet/minecraft/world/phys/Vec3;FILnet/minecraft/util/random/WeightedList;)V"))
	private void utya$explosion(ClientLevel level, Vec3 center, float radius, int blocks, WeightedList<?> particles, Operation<Void> original, @Local(argsOnly = true) ClientboundExplodePacket packet) {
		if (Modules.EXPLOSIONS.replaces(packet)) Modules.EXPLOSIONS.explode(center, radius);
		else original.call(level, center, radius, blocks, particles);
	}
}
