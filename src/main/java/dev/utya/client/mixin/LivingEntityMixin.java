package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "getModifiedSwingDuration", at = @At("RETURN"), cancellable = true)
	private void utya$swingDuration(SwingAnimation animation, CallbackInfoReturnable<Integer> cir) {
		if ((Object) this == Minecraft.getInstance().player) cir.setReturnValue(Modules.HIT_ANIMATION.swingDuration(cir.getReturnValueI(), animation.duration()));
	}
}
