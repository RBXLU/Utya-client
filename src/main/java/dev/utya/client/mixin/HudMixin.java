package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.utya.client.Modules;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class HudMixin {
	private static final String HOTBAR = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V";

	@Redirect(method = "renderCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 0))
	private void utya$crosshair(GuiGraphics g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		if (Modules.CROSSHAIR.enabled) Modules.CROSSHAIR.draw(g);
		else g.blitSprite(pipeline, sprite, x, y, w, h);
	}

	@Redirect(method = "renderItemHotbar", at = @At(value = "INVOKE", target = HOTBAR, ordinal = 0))
	private void utya$hotbar(GuiGraphics g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		if (Modules.UI.on(Modules.UI.hotbar)) Modules.UI.hotbar(g, x, y);
		else g.blitSprite(pipeline, sprite, x, y, w, h);
	}

	@Redirect(method = "renderItemHotbar", at = @At(value = "INVOKE", target = HOTBAR, ordinal = 1))
	private void utya$slot(GuiGraphics g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		float slot = Modules.UI_ANIM.slot(x);
		if (Modules.UI.on(Modules.UI.hotbar)) {
			Modules.UI.selection(g, slot, y);
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(slot - x, 0);
		g.blitSprite(pipeline, sprite, x, y, w, h);
		g.pose().popMatrix();
	}

	@Redirect(method = "renderItemHotbar", at = @At(value = "INVOKE", target = HOTBAR, ordinal = 2))
	private void utya$offhandLeft(GuiGraphics g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		if (Modules.UI.on(Modules.UI.hotbar)) Modules.UI.offhand(g, x, y + 1);
		else g.blitSprite(pipeline, sprite, x, y, w, h);
	}

	@Redirect(method = "renderItemHotbar", at = @At(value = "INVOKE", target = HOTBAR, ordinal = 3))
	private void utya$offhandRight(GuiGraphics g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		if (Modules.UI.on(Modules.UI.hotbar)) Modules.UI.offhand(g, x + 7, y + 1);
		else g.blitSprite(pipeline, sprite, x, y, w, h);
	}

	@Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
	private void utya$effects(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
		if (Modules.EFFECTS.hidesVanilla()) ci.cancel();
	}

	@Inject(method = "renderBossOverlay", at = @At("HEAD"), cancellable = true)
	private void utya$bossBar(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
		if (Modules.REMOVALS.on(Modules.REMOVALS.bossBar)) ci.cancel();
	}

	@WrapWithCondition(method = "renderCameraOverlays", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderTextureOverlay(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/resources/Identifier;F)V", ordinal = 0))
	private boolean utya$pumpkin(Gui self, GuiGraphics g, Identifier texture, float alpha) {
		return !Modules.REMOVALS.on(Modules.REMOVALS.pumpkin);
	}

	@Inject(method = {"renderPortalOverlay", "renderConfusionOverlay"}, at = @At("HEAD"), cancellable = true)
	private void utya$nausea(GuiGraphics g, float strength, CallbackInfo ci) {
		if (Modules.REMOVALS.on(Modules.REMOVALS.nausea)) ci.cancel();
	}
}
