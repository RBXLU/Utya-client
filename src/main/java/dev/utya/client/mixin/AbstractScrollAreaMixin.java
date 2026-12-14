package dev.utya.client.mixin;

import dev.utya.client.Modules;
import dev.utya.client.util.Render2D;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractScrollArea.class)
public abstract class AbstractScrollAreaMixin {
	@Redirect(method = {"extractScrollbar", "extractBackground"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void utya$scrollbar(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		if (!Modules.UI.on(Modules.UI.widgets)) g.blitSprite(pipeline, sprite, x, y, w, h);
		else if (sprite.getPath().endsWith("background")) Render2D.roundRect(g, x + 1, y, w - 2, h, (w - 2) / 2f, 0x0FFFFFFF);
		else Render2D.roundRect(g, x + 1, y, w - 2, h, (w - 2) / 2f, 0x47FFFFFF);
	}
}
