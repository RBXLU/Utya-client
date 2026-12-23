package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
abstract class CameraMixin {
	@ModifyArgs(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 1))
	private void utya$freeLook(Args args) {
		if (!Modules.FREE_LOOK.active()) return;
		args.set(0, Modules.FREE_LOOK.yaw);
		args.set(1, Modules.FREE_LOOK.pitch);
	}
}
