package dev.utya.client.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.utya.client.Modules;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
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
	@Final
	private ReloadInstance reload;
	@Shadow
	private long fadeOutStart, fadeInStart;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void utya$render(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		if (!Modules.UI.on(Modules.UI.loading)) return;
		ci.cancel();
		int w = g.guiWidth(), h = g.guiHeight();
		long now = Util.getMillis();
		if (fadeIn && fadeInStart == -1) fadeInStart = now;
		float out = fadeOutStart == -1 ? -1 : (now - fadeOutStart) / 1000f, in = fadeInStart == -1 ? -1 : (now - fadeInStart) / 500f, alpha;
		currentProgress = Math.clamp(currentProgress * 0.95f + reload.getActualProgress() * 0.05f, 0, 1);
		Screen screen = minecraft.screen;
		if (out >= 1) {
			if (screen != null) screen.renderWithTooltipAndSubtitles(g, 0, 0, partial);
			else minecraft.gui.renderDeferredSubtitles();
			alpha = 1 - Math.clamp(out - 1, 0, 1);
			g.nextStratum();
			g.fill(0, 0, w, h, ARGB.multiplyAlpha(Theme.SIDEBAR, alpha));
		} else if (fadeIn) {
			if (screen != null && in < 1) screen.renderWithTooltipAndSubtitles(g, mouseX, mouseY, partial);
			else minecraft.gui.renderDeferredSubtitles();
			alpha = Math.clamp(in, 0, 1);
			g.nextStratum();
			g.fill(0, 0, w, h, ARGB.multiplyAlpha(Theme.SIDEBAR, Math.clamp(in, 0.15f, 1)));
		} else {
			RenderSystem.getDevice().createCommandEncoder().clearColorTexture(minecraft.getMainRenderTarget().getColorTexture(), Theme.SIDEBAR);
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
		if (out >= 2) minecraft.setOverlay(null);
	}
}
