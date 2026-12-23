package dev.utya.client.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.utya.client.Modules;
import dev.utya.client.util.Ui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EditBox.class)
public abstract class EditBoxMixin {
	@Redirect(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void utya$field(GuiGraphics g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
		EditBox box = (EditBox) (Object) this;
		if (Modules.UI.on(Modules.UI.widgets)) Ui.field(g, x, y, w, h, box.isFocused());
		else g.blitSprite(pipeline, sprite, x, y, w, h);
	}
}
