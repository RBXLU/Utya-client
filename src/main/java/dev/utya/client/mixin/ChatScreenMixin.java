package dev.utya.client.mixin;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.utya.client.Modules;
import dev.utya.client.gui.WidgetDrag;
import dev.utya.client.module.Widget;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
abstract class ChatScreenMixin extends Screen {
	@Unique
	private final WidgetDrag utya$drag = new WidgetDrag();

	protected ChatScreenMixin(Component title) {
		super(title);
	}

	@Unique
	private static boolean utya$on() {
		return Modules.UI.on(Modules.UI.chatDrag);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void utya$press(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		Widget w = utya$on() && event.button() == 0 ? WidgetDrag.at(event.x(), event.y(), true) : null;
		if (w == null) return;
		utya$drag.start(w, event.x(), event.y());
		cir.setReturnValue(true);
	}

	@Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
	private void utya$scroll(double x, double y, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> cir) {
		if (utya$on() && WidgetDrag.resize(x, y, scrollY, true)) cir.setReturnValue(true);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		return utya$drag.drag(event.x(), event.y(), width, height) || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		return utya$drag.release() || super.mouseReleased(event);
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void utya$outline(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		if (!utya$on()) return;
		Widget hovered = utya$drag.dragging != null ? utya$drag.dragging : WidgetDrag.at(mouseX, mouseY, true);
		utya$drag.guides(g);
		for (Widget w : Modules.WIDGETS) {
			if (w.enabled && w.shown()) Render2D.border(g, w.left - 2.5f, w.top - 2.5f, w.width + 5, w.height + 5, 9, Render2D.alpha(Theme.ACCENT, w == hovered ? 0.85f : 0.2f));
		}
		if (hovered != null) g.requestCursor(utya$drag.dragging != null ? CursorTypes.RESIZE_ALL : CursorTypes.POINTING_HAND);
	}
}
