package dev.utya.client.mixin;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.utya.client.Modules;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Ui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSliderButton.class)
public abstract class AbstractSliderButtonMixin {
	@Shadow
	protected double value;

	@Shadow
	private boolean dragging;

	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
	private void utya$render(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		if (!Modules.UI.on(Modules.UI.widgets)) return;
		AbstractWidget w = (AbstractWidget) (Object) this;
		Render2D.push(w.getAlpha());
		Ui.slider(g, w.getX(), w.getY(), w.getWidth(), w.getHeight(), value, Ui.anim(w, w.isActive() && w.isHovered(), 0.3f), w.isActive());
		Ui.label(g, w.getMessage(), w.getX() + w.getWidth() / 2f, w.getY() + w.getHeight() / 2f - 1.5f, w.getWidth() - 12, w.isActive());
		Render2D.pop();
		if (w.isHovered()) g.requestCursor(dragging ? CursorTypes.RESIZE_EW : CursorTypes.POINTING_HAND);
		ci.cancel();
	}
}
