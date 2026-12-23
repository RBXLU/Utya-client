package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.utya.client.Modules;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
	private static final String ARM = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderPlayerArm(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IFFLnet/minecraft/world/entity/HumanoidArm;)V";

	@Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
	private void utya$swing(float animation, PoseStack pose, int invert, HumanoidArm arm, CallbackInfo ci) {
		if (Modules.HIT_ANIMATION.swing(pose, animation, invert)) ci.cancel();
	}

	@ModifyVariable(method = "applyItemArmTransform", at = @At("HEAD"), argsOnly = true)
	private float utya$noEquip(float inverseArmHeight) {
		return Modules.HIT_ANIMATION.enabled && Modules.HIT_ANIMATION.noEquip.on() ? 0 : inverseArmHeight;
	}

	@Inject(method = "applyItemArmTransform", at = @At("TAIL"))
	private void utya$itemTransform(PoseStack pose, HumanoidArm arm, float inverseArmHeight, CallbackInfo ci) {
		Modules.HAND.itemTransform(pose, arm);
	}

	@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"))
	private float utya$noDip(float scale) {
		return Modules.HIT_ANIMATION.enabled && Modules.HIT_ANIMATION.noDip.on() ? 1 : scale;
	}

	@WrapWithCondition(method = "renderArmWithItem", at = @At(value = "INVOKE", target = ARM))
	private boolean utya$emptyHand(ItemInHandRenderer self, PoseStack pose, SubmitNodeCollector collector, int light, float height, float attack, HumanoidArm arm) {
		return !Modules.HAND.hideEmpty();
	}
}
