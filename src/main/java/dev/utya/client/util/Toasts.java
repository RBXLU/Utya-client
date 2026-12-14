package dev.utya.client.util;

import dev.utya.client.Modules;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Toasts {
	private static final long LIFE = 4200;
	private static final float H = 34, GAP = 6;
	private static final List<Toast> LIST = new ArrayList<>();

	public static void push(Utya utya, String title, String text) {
		if (Modules.ISLAND.toast(utya, title, text)) return;
		LIST.addFirst(new Toast(utya, title, text, System.currentTimeMillis()));
		if (LIST.size() > 3) LIST.removeLast();
	}

	public static void render(GuiGraphicsExtractor g) {
		long now = System.currentTimeMillis();
		LIST.removeIf(t -> now - t.start > LIFE);
		float target = g.guiHeight() - 8 - H;
		for (Toast t : LIST) {
			float age = now - t.start, e = Math.min(Anim.ease(age / 380), Anim.ease((LIFE - age) / 300));
			float w = Math.max(Font2D.BOLD.width(t.title, 8), Font2D.MEDIUM.width(t.text, 7)) + 50;
			if (t.y.get() == 0) t.y.set(target);
			float x = g.guiWidth() - 8 - w + (1 - e) * (w + 16), y = t.y.update(target, 0.25f);
			Render2D.push(e);
			Render2D.shadow(g, x, y + 1, w, H, 7, 0x66000000);
			Render2D.roundRect(g, x, y, w, H, 9, Theme.WIDGET);
			Render2D.border(g, x, y, w, H, 9, Theme.BORDER);
			t.utya.draw(g, x + 6, y + 4, 26, 1);
			Font2D.BOLD.draw(g, t.title, x + 38, y + 12.5f, 8, Theme.TEXT);
			Font2D.MEDIUM.draw(g, t.text, x + 38, y + 23, 7, Theme.MUTED);
			Render2D.roundRect(g, x + 38, y + H - 4, (w - 46) * (1 - age / LIFE), 1.5f, 0.75f, Render2D.alpha(Theme.ACCENT, 0.7f));
			Render2D.pop();
			target -= (H + GAP) * e;
		}
	}

	private static final class Toast {
		final Utya utya;
		final String title, text;
		final long start;
		final Anim y = new Anim(0);

		Toast(Utya utya, String title, String text, long start) {
			this.utya = utya;
			this.title = title;
			this.text = text;
			this.start = start;
		}
	}
}
