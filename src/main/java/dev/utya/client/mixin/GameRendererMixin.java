package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.utya.client.Modules;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@WrapWithCondition(method = "renderItemInHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;bobView(Lcom/mojang/blaze3d/vertex/PoseStack;F)V"))
	private boolean utya$handBob(GameRenderer self, PoseStack pose, float partial) {
		return Modules.HAND.bob();
	}

	@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
	private float utya$fov(float fov, Camera camera, float partial, boolean world) {
		return world ? Modules.ZOOM.fov(fov) : Modules.HAND.fov(fov);
	}

	@ModifyArg(method = "getProjectionMatrix", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;perspective(FFFF)Lorg/joml/Matrix4f;"), index = 1)
	private float utya$aspect(float aspect) {
		return Modules.ASPECT.apply(aspect, 1);
	}

	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void utya$hurtCam(PoseStack pose, float partial, CallbackInfo ci) {
		if (Modules.REMOVALS.on(Modules.REMOVALS.hurtCam)) ci.cancel();
	}

	@ModifyExpressionValue(method = "renderLevel", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F", ordinal = 0))
	private float utya$nausea(float intensity) {
		return Modules.REMOVALS.on(Modules.REMOVALS.nausea) ? 0 : intensity;
	}
}
