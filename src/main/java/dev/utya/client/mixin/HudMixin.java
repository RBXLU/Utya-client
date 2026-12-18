package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.utya.client.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
	private static final String HOTBAR = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V";

	@Redirect(method = "extractCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 0))
	private void utya$crosshair(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		if (Modules.CROSSHAIR.enabled) Modules.CROSSHAIR.draw(g);
		else g.blitSprite(pipeline, sprite, x, y, w, h);
	}

	@Redirect(method = "extractItemHotbar", at = @At(value = "INVOKE", target = HOTBAR, ordinal = 0))
	private void utya$hotbar(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		if (Modules.UI.on(Modules.UI.hotbar)) Modules.UI.hotbar(g, x, y);
		else g.blitSprite(pipeline, sprite, x, y, w, h);
	}

	@Redirect(method = "extractItemHotbar", at = @At(value = "INVOKE", target = HOTBAR, ordinal = 1))
	private void utya$slot(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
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

	@Redirect(method = "extractItemHotbar", at = @At(value = "INVOKE", target = HOTBAR, ordinal = 2))
	private void utya$offhandLeft(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		if (Modules.UI.on(Modules.UI.hotbar)) Modules.UI.offhand(g, x, y + 1);
		else g.blitSprite(pipeline, sprite, x, y, w, h);
	}

	@Redirect(method = "extractItemHotbar", at = @At(value = "INVOKE", target = HOTBAR, ordinal = 3))
	private void utya$offhandRight(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		if (Modules.UI.on(Modules.UI.hotbar)) Modules.UI.offhand(g, x + 7, y + 1);
		else g.blitSprite(pipeline, sprite, x, y, w, h);
	}

	@Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
	private void utya$effects(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (Modules.EFFECTS.hidesVanilla()) ci.cancel();
	}

	@Inject(method = "extractBossOverlay", at = @At("HEAD"), cancellable = true)
	private void utya$bossBar(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (Modules.REMOVALS.on(Modules.REMOVALS.bossBar)) ci.cancel();
	}

	@WrapWithCondition(method = "extractCameraOverlays", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractTextureOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;F)V", ordinal = 0))
	private boolean utya$pumpkin(Hud self, GuiGraphicsExtractor g, Identifier texture, float alpha) {
		return !Modules.REMOVALS.on(Modules.REMOVALS.pumpkin);
	}

	@Inject(method = {"extractPortalOverlay", "extractConfusionOverlay"}, at = @At("HEAD"), cancellable = true)
	private void utya$nausea(GuiGraphicsExtractor g, float strength, CallbackInfo ci) {
		if (Modules.REMOVALS.on(Modules.REMOVALS.nausea)) ci.cancel();
	}
}
