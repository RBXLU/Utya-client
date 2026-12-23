package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	private static final String OUTLINE = "Lnet/minecraft/client/renderer/LevelRenderer;renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;DDDLnet/minecraft/client/renderer/state/BlockOutlineRenderState;IF)V";

	@ModifyArg(method = "renderBlockOutline", at = @At(value = "INVOKE", target = OUTLINE, ordinal = 1), index = 6)
	private int utya$color(int color) {
		return Modules.OUTLINE.enabled ? Modules.OUTLINE.color() : color;
	}

	@ModifyArg(method = "renderBlockOutline", at = @At(value = "INVOKE", target = OUTLINE, ordinal = 1), index = 7)
	private float utya$width(float width) {
		return Modules.OUTLINE.enabled ? Modules.OUTLINE.width(width) : width;
	}
}
