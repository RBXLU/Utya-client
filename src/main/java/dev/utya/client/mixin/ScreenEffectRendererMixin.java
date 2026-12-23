package dev.utya.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.utya.client.Modules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
	@Inject(method = "renderFire", at = @At("HEAD"))
	private static void utya$lower(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
		pose.pushPose();
		if (Modules.LOW_FIRE.enabled) pose.translate(0, -Modules.LOW_FIRE.offset.f(), 0);
	}

	@Inject(method = "renderFire", at = @At("RETURN"))
	private static void utya$restore(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
		pose.popPose();
	}

	@Inject(method = "displayItemActivation", at = @At("HEAD"), cancellable = true)
	private void utya$totem(ItemStack stack, RandomSource random, CallbackInfo ci) {
		if (Modules.REMOVALS.on(Modules.REMOVALS.totem)) ci.cancel();
	}
}
