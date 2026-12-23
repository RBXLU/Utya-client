package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class LevelMixin {
	@Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true)
	private void utya$rain(float a, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel) cir.setReturnValue(Modules.WEATHER.rain(cir.getReturnValueF()));
	}

	@Inject(method = "getThunderLevel", at = @At("RETURN"), cancellable = true)
	private void utya$thunder(float a, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel) cir.setReturnValue(Modules.WEATHER.thunder(cir.getReturnValueF()));
	}

	@Inject(method = "getDayTime", at = @At("RETURN"), cancellable = true)
	private void utya$time(CallbackInfoReturnable<Long> cir) {
		if ((Object) this instanceof ClientLevel) cir.setReturnValue(Modules.TIME.apply(cir.getReturnValueJ()));
	}
}
