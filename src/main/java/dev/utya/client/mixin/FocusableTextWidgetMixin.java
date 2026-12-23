package dev.utya.client.mixin;

import dev.utya.client.Modules;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.FocusableTextWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FocusableTextWidget.class)
public abstract class FocusableTextWidgetMixin {
	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
	private void utya$header(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		FocusableTextWidget w = (FocusableTextWidget) (Object) this;
		if (!Modules.UI.on(Modules.UI.widgets) || !w.getMessage().getStyle().isBold()) return;
		String text = w.getMessage().getString().toUpperCase();
		float cx = w.getX() + w.getWidth() / 2f, cy = w.getY() + w.getHeight() / 2f, half = Font2D.BOLD.width(text, 7.5f) / 2 + 10;
		Font2D.BOLD.drawCentered(g, text, cx, cy, 7.5f, Theme.MUTED);
		g.fill((int) (cx - half - 70), (int) cy, (int) (cx - half), (int) cy + 1, 0x18FFFFFF);
		g.fill((int) (cx + half), (int) cy, (int) (cx + half + 70), (int) cy + 1, 0x18FFFFFF);
		ci.cancel();
	}
}
