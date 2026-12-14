package dev.utya.client.mixin;

import dev.utya.client.Modules;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin {
	@Unique
	private static GuiGraphicsExtractor utya$graphics;

	@Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
	private void utya$capture(GuiGraphicsExtractor g, CallbackInfo ci) {
		utya$graphics = g;
	}

	@Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
	private void utya$sprite(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (!Modules.UI.on(Modules.UI.widgets)) return;
		AbstractWidget w = (AbstractWidget) (Object) this;
		Render2D.push(w.getAlpha());
		Ui.button(g, w.getX(), w.getY(), w.getWidth(), w.getHeight(), Ui.anim(w, w.isActive() && w.isHovered(), 0.3f), w.isActive(),
			w.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard());
		Render2D.pop();
		ci.cancel();
	}

	@Inject(method = "extractDefaultLabel", at = @At("HEAD"), cancellable = true)
	private void utya$label(ActiveTextCollector output, CallbackInfo ci) {
		if (!Modules.UI.on(Modules.UI.widgets) || utya$graphics == null) return;
		AbstractWidget w = (AbstractWidget) (Object) this;
		Render2D.push(w.getAlpha());
		Ui.label(utya$graphics, w.getMessage(), w.getX() + w.getWidth() / 2f, w.getY() + w.getHeight() / 2f, w.getWidth() - 8, w.isActive());
		Render2D.pop();
		ci.cancel();
	}
}
