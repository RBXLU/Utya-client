package dev.utya.client.gui;

import dev.utya.client.Config;
import dev.utya.client.Modules;
import dev.utya.client.module.Widget;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

public final class WidgetDrag {
	private static final float SNAP = 5, MARGIN = 4;
	private final Anim guideX = new Anim(0), guideY = new Anim(0);
	public @Nullable Widget dragging;
	private float offX, offY;
	private boolean snapX, snapY;

	public static @Nullable Widget at(double mx, double my, boolean shownOnly) {
		for (Widget w : Modules.WIDGETS.reversed()) {
			if (w.enabled && (!shownOnly || w.shown()) && mx >= w.left && mx < w.left + w.width && my >= w.top && my < w.top + w.height) return w;
		}
		return null;
	}

	public void start(Widget w, double mx, double my) {
		dragging = w;
		offX = (float) mx - w.left;
		offY = (float) my - w.top;
	}

	public boolean drag(double mx, double my, int width, int height) {
		if (dragging == null) return false;
		float w = dragging.width, h = dragging.height, l = (float) mx - offX, t = (float) my - offY;
		snapX = Math.abs(l + w / 2 - width / 2f) < SNAP;
		snapY = Math.abs(t + h / 2 - height / 2f) < SNAP;
		l = snapX ? width / 2f - w / 2 : l < MARGIN + SNAP ? MARGIN : l + w > width - MARGIN - SNAP ? width - MARGIN - w : l;
		t = snapY ? height / 2f - h / 2 : t < MARGIN + SNAP ? MARGIN : t + h > height - MARGIN - SNAP ? height - MARGIN - h : t;
		dragging.moveTo(l, t, width, height);
		return true;
	}

	public boolean release() {
		if (dragging == null) return false;
		dragging = null;
		Config.save();
		return true;
	}

	public static boolean resize(double mx, double my, double scroll, boolean shownOnly) {
		Widget w = at(mx, my, shownOnly);
		if (w != null) w.size.set(w.size.get() + Math.signum(scroll) * 0.05);
		return w != null;
	}

	public void guides(GuiGraphicsExtractor g) {
		int width = g.guiWidth(), height = g.guiHeight();
		Render2D.rect(g, width / 2f - 0.5f, 0, 1, height, Render2D.alpha(Theme.ACCENT, guideX.update(dragging != null && snapX ? 0.6f : 0, 0.3f)));
		Render2D.rect(g, 0, height / 2f - 0.5f, width, 1, Render2D.alpha(Theme.ACCENT, guideY.update(dragging != null && snapY ? 0.6f : 0, 0.3f)));
	}
}
