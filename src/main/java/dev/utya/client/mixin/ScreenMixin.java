package dev.utya.client.mixin;

import dev.utya.client.Modules;
import dev.utya.client.util.Photos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class ScreenMixin {
	@Shadow
	public int width, height;
	@Unique
	private long utya$opened;

	@Inject(method = "renderWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
	private void utya$open(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		Minecraft.getInstance().gui.renderDeferredSubtitles();
		if (utya$opened == 0) utya$opened = System.currentTimeMillis();
		g.pose().pushMatrix();
		Modules.UI_ANIM.screen(g, (Screen) (Object) this, utya$opened);
	}

	@Inject(method = "renderWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderDeferredElements()V"))
	private void utya$close(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		g.pose().popMatrix();
	}

	@Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
	private void utya$photos(GuiGraphics g, float partial, CallbackInfo ci) {
		if (!Modules.UI.on(Modules.UI.title)) return;
		Photos.draw(g, width, height);
		ci.cancel();
	}
}
