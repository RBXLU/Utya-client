package dev.utya.client.mixin;

import dev.utya.client.Modules;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	@Final
	private boolean fadeIn;

	@Shadow
	private float currentProgress;

	@Shadow
	private float fadeOutAnim() {
		return 0;
	}

	@Shadow
	private float fadeInAnim() {
		return 0;
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void utya$render(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (!Modules.UI.on(Modules.UI.loading)) return;
		ci.cancel();
		int w = g.guiWidth(), h = g.guiHeight();
		float out = fadeOutAnim(), in = fadeInAnim(), alpha;
		Screen screen = minecraft.gui.screen();
		if (out >= 1) {
			if (screen != null) g.extractWithoutMouse(() -> screen.extractRenderStateWithTooltipAndSubtitles(g));
			else minecraft.gui.hud.extractDeferredSubtitles();
			alpha = 1 - Math.clamp(out - 1, 0, 1);
			g.nextStratum();
			g.fill(0, 0, w, h, ARGB.multiplyAlpha(Theme.SIDEBAR, alpha));
		} else if (fadeIn) {
			if (screen != null && in < 1) screen.extractRenderStateWithTooltipAndSubtitles(g);
			else minecraft.gui.hud.extractDeferredSubtitles();
			alpha = Math.clamp(in, 0, 1);
			g.nextStratum();
			g.fill(0, 0, w, h, ARGB.multiplyAlpha(Theme.SIDEBAR, Math.clamp(in, 0.15f, 1)));
		} else {
			ARGB.setVector4fFromARGB32(minecraft.gameRenderer.gameRenderState().guiRenderState.clearColorOverride, Theme.SIDEBAR);
			alpha = 1;
		}
		float cx = w / 2f, cy = h / 2f, bar = Math.min(180, w * 0.5f), bx = cx - bar / 2;
		Render2D.push(alpha);
		Font2D.BOLD.drawCentered(g, "Utya Client", cx, cy - 14, 22, Theme.TEXT);
		Font2D.MEDIUM.drawCentered(g, "Visual client", cx, cy + 4, 8, Theme.DIM);
		Render2D.push(1 - Math.clamp(out, 0, 1));
		Render2D.roundRect(g, bx, cy + 22, bar, 4, 2, Theme.OFF);
		Render2D.roundRect(g, bx, cy + 22, Math.max(4, bar * currentProgress), 4, 2, Theme.ACCENT);
		Font2D.MEDIUM.drawCentered(g, Math.round(currentProgress * 100) + "%", cx, cy + 36, 7, Theme.MUTED);
		Render2D.pop();
		Render2D.pop();
	}
}
