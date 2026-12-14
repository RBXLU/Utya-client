package dev.utya.client.gui;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Ui;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

public abstract class UiScreen extends Screen {
	private final Map<Object, Anim> anims = new HashMap<>();
	private final List<Area> areas = new ArrayList<>();
	private final float minW, minH;
	protected final Anim open = new Anim(0);
	protected float mouseX, mouseY, scale = 1, vw, vh;
	protected long opened;
	private @Nullable Drag drag;

	protected UiScreen(Component title, float minW, float minH) {
		super(title);
		this.minW = minW;
		this.minH = minH;
	}

	protected abstract void draw(GuiGraphicsExtractor g);

	@Override
	protected void init() {
		if (opened == 0) opened = System.currentTimeMillis();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		areas.clear();
		scale = Math.min(1, Math.min(width / minW, height / minH));
		vw = width / scale;
		vh = height / scale;
		mouseX = g.mouseX() / scale;
		mouseY = g.mouseY() / scale;
		open.update(1, 0.15f);
		g.pose().pushMatrix();
		g.pose().scale(scale, scale);
		draw(g);
		g.pose().popMatrix();
		if (drag != null || areas.stream().anyMatch(a -> a.hit(mouseX, mouseY))) g.requestCursor(CursorTypes.POINTING_HAND);
	}

	protected Anim anim(Object key) {
		return anims.computeIfAbsent(key, k -> new Anim(0));
	}

	protected boolean inside(float x, float y, float w, float h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	protected float hover(Object key, float x, float y, float w, float h) {
		return anim(key).update(inside(x, y, w, h) ? 1 : 0, 0.3f);
	}

	protected void click(float x, float y, float w, float h, Runnable action) {
		areas.add(new Area(x, y, w, h, action, null));
	}

	protected void drag(float x, float y, float w, float h, DoubleConsumer move, Runnable release) {
		areas.add(new Area(x, y, w, h, null, new Drag(x, w, move, release)));
	}

	protected boolean dragging() {
		return drag != null;
	}

	protected float appear(int index) {
		return Anim.since(opened + index * 45L, 420);
	}

	protected void button(GuiGraphicsExtractor g, float x, float y, float w, float h, char icon, String text, boolean enabled, Runnable action) {
		float t = enabled ? hover(text, x, y, w, h) : 0;
		Ui.button(g, x, y, w, h, t, enabled, false);
		Font2D.ICON.icon(g, icon, x + 13, y + h / 2, 8.5f, 0, enabled ? ARGB.srgbLerp(t, Theme.MUTED, Theme.ACCENT) : Theme.DIM);
		Font2D.MEDIUM.draw(g, Font2D.MEDIUM.ellipsis(text, Ui.TEXT, w - 32), x + 25, y + h / 2, Ui.TEXT, enabled ? Theme.TEXT : Theme.DIM);
		if (enabled) click(x, y, w, h, action);
	}

	protected void primary(GuiGraphicsExtractor g, float x, float y, float w, float h, char icon, String text, Runnable action) {
		float t = hover(text, x, y, w, h), r = Math.min(8, h / 2);
		Render2D.shadow(g, x, y + 2, w, h, 8, Render2D.alpha(Theme.ACCENT, 0.18f + 0.14f * t));
		Render2D.roundRect(g, x, y, w, h, r, ARGB.srgbLerp(t, Theme.ACCENT, 0xFFFFD66B));
		float tw = Font2D.BOLD.width(text, 8) + 15;
		Font2D.ICON.icon(g, icon, x + (w - tw) / 2 + 4, y + h / 2, 8.5f, 0, Theme.ON_ACCENT);
		Font2D.BOLD.draw(g, text, x + (w - tw) / 2 + 15, y + h / 2, 8, Theme.ON_ACCENT);
		click(x, y, w, h, action);
	}

	protected void toggle(GuiGraphicsExtractor g, Object key, float x, float y, boolean on) {
		float t = anim(key).update(on ? 1 : 0, 0.25f);
		Render2D.roundRect(g, x, y, 22, 12, 6, ARGB.srgbLerp(t, Theme.OFF, Theme.ACCENT));
		Render2D.shadow(g, x + 2 + t * 10, y + 2.5f, 8, 8, 2, 0x55000000);
		Render2D.circle(g, x + 6 + t * 10, y + 6, 4, ARGB.srgbLerp(t, Theme.MUTED, 0xFFFFFFFF));
	}

	protected void playClick() {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		mouseX = (float) event.x() / scale;
		mouseY = (float) event.y() / scale;
		for (Area a : areas.reversed()) {
			if (!event.isLeftMouse() || !a.hit(mouseX, mouseY)) continue;
			if (a.drag != null) {
				drag = a.drag;
				drag.apply(mouseX);
			} else {
				playClick();
				a.action.run();
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (drag != null) drag.apply(event.x() / scale);
		return drag != null || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (drag == null) return super.mouseReleased(event);
		drag.release.run();
		drag = null;
		return true;
	}

	private record Area(float x, float y, float w, float h, @Nullable Runnable action, @Nullable Drag drag) {
		boolean hit(float mx, float my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private record Drag(float x, float w, DoubleConsumer move, Runnable release) {
		void apply(double mx) {
			move.accept(Math.clamp((mx - x) / w, 0, 1));
		}
	}
}
