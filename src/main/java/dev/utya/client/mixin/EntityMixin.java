package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class EntityMixin {
	@Inject(method = "turn", at = @At("HEAD"), cancellable = true)
	private void utya$freeLook(double dx, double dy, CallbackInfo ci) {
		if ((Object) this == Minecraft.getInstance().player && Modules.FREE_LOOK.turn(dx, dy)) ci.cancel();
	}
}
