package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.utya.client.Modules;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@WrapWithCondition(method = "renderItemInHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;bobView(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V"))
	private boolean utya$handBob(GameRenderer self, CameraRenderState state, PoseStack pose) {
		return Modules.HAND.bob();
	}

	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void utya$hurtCam(CameraRenderState state, PoseStack pose, CallbackInfo ci) {
		if (Modules.REMOVALS.on(Modules.REMOVALS.hurtCam)) ci.cancel();
	}

	@ModifyExpressionValue(method = "renderLevel", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F", ordinal = 0))
	private float utya$nausea(float intensity) {
		return Modules.REMOVALS.on(Modules.REMOVALS.nausea) ? 0 : intensity;
	}
}
