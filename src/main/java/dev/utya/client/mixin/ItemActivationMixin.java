package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.player.ItemActivation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemActivation.class)
abstract class ItemActivationMixin {
	@Inject(method = "activate", at = @At("HEAD"), cancellable = true)
	private void utya$totem(ItemStack stack, RandomSource random, CallbackInfo ci) {
		if (Modules.REMOVALS.on(Modules.REMOVALS.totem)) ci.cancel();
	}
}
