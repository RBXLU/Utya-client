package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.Projection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow @Final private Projection projection;

	@Inject(method = "setupPerspective", at = @At("HEAD"), cancellable = true)
	private void utya$aspect(float zNear, float zFar, float fov, float width, float height, CallbackInfo ci) {
		if (!Modules.ASPECT.enabled) return;
		projection.setupPerspective(zNear, zFar, fov, Modules.ASPECT.apply(width, height), height);
		ci.cancel();
	}

	@ModifyArg(method = "createCullFrustum", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;perspective(FFFFZ)Lorg/joml/Matrix4f;"), index = 1)
	private float utya$cullAspect(float aspect) {
		return Math.max(aspect, Modules.ASPECT.apply(aspect, 1));
	}

	@ModifyArgs(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 1))
	private void utya$freeLook(Args args) {
		if (!Modules.FREE_LOOK.active()) return;
		args.set(0, Modules.FREE_LOOK.yaw);
		args.set(1, Modules.FREE_LOOK.pitch);
	}

	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void utya$zoom(float partialTicks, CallbackInfoReturnable<Float> cir) {
		cir.setReturnValue(Modules.ZOOM.fov(cir.getReturnValueF()));
	}

	@Inject(method = "calculateHudFov", at = @At("RETURN"), cancellable = true)
	private void utya$handFov(float partialTicks, CallbackInfoReturnable<Float> cir) {
		cir.setReturnValue(Modules.HAND.fov(cir.getReturnValueF()));
	}
}
