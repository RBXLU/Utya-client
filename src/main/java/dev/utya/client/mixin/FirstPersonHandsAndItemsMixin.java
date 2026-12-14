package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.utya.client.Modules;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FirstPersonHandsAndItems.class)
abstract class FirstPersonHandsAndItemsMixin {
	@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"))
	private float utya$noDip(float scale) {
		return Modules.HIT_ANIMATION.enabled && Modules.HIT_ANIMATION.noDip.on() ? 1 : scale;
	}
}
