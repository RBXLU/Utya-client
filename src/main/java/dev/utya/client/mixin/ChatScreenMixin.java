package dev.utya.client.mixin;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.utya.client.Modules;
import dev.utya.client.gui.WidgetDrag;
import dev.utya.client.module.Widget;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
abstract class ChatScreenMixin extends Screen {
	@Unique
	private final WidgetDrag utya$drag = new WidgetDrag();
	@Shadow
	protected EditBox input;
	@Shadow
	private CommandSuggestions commandSuggestions;

	protected ChatScreenMixin(Component title) {
		super(title);
	}

	@Unique
	private static boolean utya$on() {
		return Modules.UI.on(Modules.UI.chatDrag);
	}

	@Unique
	private boolean utya$chip() {
		return Modules.SQUAD.on() && !commandSuggestions.isVisible() && !input.getValue().startsWith("/");
	}

	@Unique
	private boolean utya$chip(double x, double y) {
		return utya$chip() && x >= 2 && x < 2 + utya$chipWidth() && y >= height - 29 && y < height - 16;
	}

	@Unique
	private static float utya$chipWidth() {
		return Font2D.MEDIUM.width(utya$target(), 7) + 24;
	}

	@Unique
	private static String utya$target() {
		return Modules.SQUAD.writing ? "Пишешь команде" : "Пишешь всем";
	}

	@Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
	private void utya$team(String text, boolean recent, CallbackInfo ci) {
		if (!Modules.SQUAD.say(text)) return;
		minecraft.gui.hud.getChat().addRecentChat(text);
		ci.cancel();
	}

	@Inject(method = "removed", at = @At("HEAD"))
	private void utya$close(CallbackInfo ci) {
		Modules.SQUAD.writing = false;
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void utya$press(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (event.isLeftMouse() && utya$chip(event.x(), event.y())) {
			Modules.SQUAD.writing = !Modules.SQUAD.writing;
			cir.setReturnValue(true);
			return;
		}
		Widget w = utya$on() && event.isLeftMouse() ? WidgetDrag.at(event.x(), event.y(), true) : null;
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

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void utya$outline(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (utya$chip()) {
			boolean team = Modules.SQUAD.writing, hover = utya$chip(g.mouseX(), g.mouseY());
			Render2D.roundRect(g, 2, height - 29, utya$chipWidth(), 13, 6.5f, team ? Theme.ACCENT : Theme.WIDGET);
			Render2D.border(g, 2, height - 29, utya$chipWidth(), 13, 6.5f, hover ? Theme.ACCENT : Theme.BORDER);
			Font2D.ICON.icon(g, team ? Icons.USERS : Icons.GLOBE, 11, height - 22.5f, 8, 0, team ? Theme.ON_ACCENT : Theme.ACCENT);
			Font2D.MEDIUM.draw(g, utya$target(), 18, height - 22.5f, 7, team ? Theme.ON_ACCENT : Theme.TEXT);
			if (hover) g.requestCursor(CursorTypes.POINTING_HAND);
		}
		if (!utya$on()) return;
		Widget hovered = utya$drag.dragging != null ? utya$drag.dragging : WidgetDrag.at(g.mouseX(), g.mouseY(), true);
		utya$drag.guides(g);
		for (Widget w : Modules.WIDGETS) {
			if (w.enabled && w.shown()) Render2D.border(g, w.left - 2.5f, w.top - 2.5f, w.width + 5, w.height + 5, 9, Render2D.alpha(Theme.ACCENT, w == hovered ? 0.85f : 0.2f));
		}
		if (hovered != null) g.requestCursor(utya$drag.dragging != null ? CursorTypes.RESIZE_ALL : CursorTypes.POINTING_HAND);
	}
}
