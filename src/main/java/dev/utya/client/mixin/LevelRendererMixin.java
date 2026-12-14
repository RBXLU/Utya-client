package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	private static final String OUTLINE = "Lnet/minecraft/client/renderer/LevelRenderer;submitHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/state/level/BlockOutlineRenderState;IFZ)V";

	@ModifyArg(method = "submitBlockOutline", at = @At(value = "INVOKE", target = OUTLINE, ordinal = 1), index = 4)
	private int utya$color(int color) {
		return Modules.OUTLINE.enabled ? Modules.OUTLINE.color() : color;
	}

	@ModifyArg(method = "submitBlockOutline", at = @At(value = "INVOKE", target = OUTLINE, ordinal = 1), index = 5)
	private float utya$width(float width) {
		return Modules.OUTLINE.enabled ? Modules.OUTLINE.width(width) : width;
	}
}
