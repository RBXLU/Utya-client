package dev.utya.client.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.utya.client.Modules;
import dev.utya.client.util.Render2D;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractScrollArea.class)
public abstract class AbstractScrollAreaMixin {
	@Redirect(method = "renderScrollbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void utya$scrollbar(GuiGraphics g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		if (!Modules.UI.on(Modules.UI.widgets)) g.blitSprite(pipeline, sprite, x, y, w, h);
		else if (sprite.getPath().endsWith("background")) Render2D.roundRect(g, x + 1, y, w - 2, h, (w - 2) / 2f, 0x0FFFFFFF);
		else Render2D.roundRect(g, x + 1, y, w - 2, h, (w - 2) / 2f, 0x47FFFFFF);
	}
}
