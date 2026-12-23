package dev.utya.client.mixin;

import dev.utya.client.Modules;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractStringWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractStringWidget.class)
public abstract class AbstractStringWidgetMixin {
	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
	private void utya$render(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		if (!((Object) this instanceof StringWidget w) || !Modules.UI.on(Modules.UI.widgets) || w.getMessage().getStyle().getClickEvent() != null) return;
		Screen screen = Minecraft.getInstance().screen;
		boolean centered = screen != null && Math.abs(w.getX() + w.getWidth() / 2f - screen.width / 2f) < 2;
		Font2D font = centered ? Font2D.BOLD : Font2D.MEDIUM;
		float size = centered ? 9 : 8, cy = w.getY() + w.getHeight() / 2f;
		String text = font.ellipsis(w.getMessage().getString(), size, centered ? Math.max(w.getWidth(), 40) + 20 : w.getWidth());
		int color = Ui.color(w.getMessage(), Theme.TEXT);
		if (centered) font.drawCentered(g, text, w.getX() + w.getWidth() / 2f, cy, size, color);
		else font.draw(g, text, w.getX(), cy, size, color);
		ci.cancel();
	}
}
