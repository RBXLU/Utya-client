package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
	private void utya$swingDuration(CallbackInfoReturnable<Integer> cir) {
		if ((Object) this instanceof LocalPlayer player) cir.setReturnValue(Modules.HIT_ANIMATION.swingDuration(cir.getReturnValueI(), player.getMainHandItem().getSwingAnimation().duration()));
	}
}
