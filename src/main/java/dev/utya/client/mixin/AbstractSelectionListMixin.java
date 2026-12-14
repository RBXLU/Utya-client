package dev.utya.client.mixin;

import dev.utya.client.Modules;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractSelectionList.class)
public abstract class AbstractSelectionListMixin {
	@Redirect(method = "extractSelection", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 0))
	private void utya$outline(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
		if (!Modules.UI.on(Modules.UI.widgets)) {
			g.fill(x0, y0, x1, y1, color);
			return;
		}
		Render2D.roundRect(g, x0, y0, x1 - x0, y1 - y0, 6, 0x12FFFFFF);
		Render2D.border(g, x0, y0, x1 - x0, y1 - y0, 6, color == -1 ? Render2D.alpha(Theme.ACCENT, 0.6f) : 0x24FFFFFF);
	}

	@Redirect(method = "extractSelection", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 1))
	private void utya$inner(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
		if (!Modules.UI.on(Modules.UI.widgets)) g.fill(x0, y0, x1, y1, color);
	}
}
