package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientClockManager.ClientClockInstance.class)
abstract class ClockMixin {
	@Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
	private void utya$time(CallbackInfoReturnable<Long> cir) {
		cir.setReturnValue(Modules.TIME.apply(cir.getReturnValueJ()));
	}

	@Inject(method = "partialTick", at = @At("RETURN"), cancellable = true)
	private void utya$partial(CallbackInfoReturnable<Float> cir) {
		if (Modules.TIME.enabled) cir.setReturnValue(0f);
	}
}
