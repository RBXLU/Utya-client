package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class ScreenMixin {
	@Unique
	private long utya$opened;

	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
	private void utya$open(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (utya$opened == 0) utya$opened = System.currentTimeMillis();
		g.pose().pushMatrix();
		Modules.UI_ANIM.screen(g, (Screen) (Object) this, utya$opened);
	}

	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;extractDeferredElements()V"))
	private void utya$close(GuiGraphicsExtractor g, CallbackInfo ci) {
		g.pose().popMatrix();
	}
}
