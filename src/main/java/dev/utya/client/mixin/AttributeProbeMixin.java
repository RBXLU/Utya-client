package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeProbe.class)
abstract class AttributeProbeMixin {
	@Inject(method = "getValue", at = @At("RETURN"), cancellable = true)
	private <V> void utya$sky(EnvironmentAttribute<V> attribute, float partialTicks, CallbackInfoReturnable<V> cir) {
		cir.setReturnValue(Modules.SKY.apply(attribute, cir.getReturnValue()));
	}
}
