package dev.utya.client.mixin;

import dev.utya.client.Modules;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Checkbox.class)
public abstract class CheckboxMixin {
	@Inject(method = "renderContents", at = @At("HEAD"), cancellable = true)
	private void utya$render(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		if (!Modules.UI.on(Modules.UI.widgets)) return;
		Checkbox c = (Checkbox) (Object) this;
		float box = Checkbox.getBoxSize(Minecraft.getInstance().font), x = c.getX(), y = c.getY();
		float on = Ui.anim(c, c.selected(), 0.3f), hover = Ui.anim(c.getMessage(), c.isHovered(), 0.3f);
		Render2D.push(c.getAlpha());
		Render2D.roundRect(g, x, y, box, box, 5, ARGB.srgbLerp(on, ARGB.srgbLerp(hover, Theme.FIELD, Theme.ELEVATED), Theme.ACCENT));
		Render2D.border(g, x, y, box, box, 5, ARGB.srgbLerp(Math.max(on, hover * 0.5f), Theme.BORDER, Theme.ACCENT));
		Font2D.ICON.icon(g, Icons.CHECK, x + box / 2, y + box / 2, box * 0.6f, 0, Render2D.alpha(Theme.ON_ACCENT, on));
		Font2D.MEDIUM.draw(g, c.getMessage().getString(), x + box + 5, y + box / 2, Ui.TEXT, c.isActive() ? Theme.TEXT : Theme.DIM);
		Render2D.pop();
		ci.cancel();
	}
}
