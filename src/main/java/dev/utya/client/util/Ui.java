package dev.utya.client.util;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.ARGB;

public final class Ui {
	public static final float TEXT = 7.5f;
	private static final Map<Object, Anim> ANIMS = new WeakHashMap<>();

	public static float anim(Object key, boolean on, float speed) {
		return ANIMS.computeIfAbsent(key, k -> new Anim(on ? 1 : 0)).update(on ? 1 : 0, speed);
	}

	public static void button(GuiGraphicsExtractor g, float x, float y, float w, float h, float hover, boolean active, boolean focus) {
		float r = Math.min(7, h / 2);
		Render2D.roundRect(g, x, y, w, h, r, active ? ARGB.srgbLerp(hover, Theme.CARD, Theme.ELEVATED) : Render2D.alpha(Theme.CARD, 0.55f));
		Render2D.border(g, x, y, w, h, r, focus ? Render2D.alpha(Theme.ACCENT, 0.8f) : ARGB.srgbLerp(hover, Theme.BORDER, Render2D.alpha(Theme.ACCENT, 0.35f)));
	}

	public static void field(GuiGraphicsExtractor g, float x, float y, float w, float h, boolean focus) {
		float r = Math.min(6, h / 2);
		Render2D.roundRect(g, x, y, w, h, r, Theme.FIELD);
		Render2D.border(g, x, y, w, h, r, focus ? Render2D.alpha(Theme.ACCENT, 0.6f) : Theme.BORDER);
	}

	public static void slider(GuiGraphicsExtractor g, float x, float y, float w, float h, double value, float hover, boolean active) {
		float r = Math.min(7, h / 2), bx = x + 8, bw = w - 16, by = y + h - 4.5f, kx = bx + (float) value * bw;
		Render2D.roundRect(g, x, y, w, h, r, active ? ARGB.srgbLerp(hover, Theme.CARD, Theme.ELEVATED) : Render2D.alpha(Theme.CARD, 0.55f));
		Render2D.border(g, x, y, w, h, r, ARGB.srgbLerp(hover, Theme.BORDER, Render2D.alpha(Theme.ACCENT, 0.35f)));
		Render2D.roundRect(g, bx, by - 1, bw, 2, 1, 0x14FFFFFF);
		Render2D.roundRect(g, bx, by - 1, kx - bx, 2, 1, active ? Theme.ACCENT : Theme.DIM);
		Render2D.circle(g, kx, by, 2.5f + hover * 0.8f, active ? Theme.TEXT : Theme.DIM);
	}

	public static void label(GuiGraphicsExtractor g, Component text, float cx, float cy, float max, boolean active) {
		Font2D.MEDIUM.drawCentered(g, Font2D.MEDIUM.ellipsis(text.getString(), TEXT, max), cx, cy, TEXT, active ? color(text, Theme.TEXT) : Theme.DIM);
	}

	public static int color(Component text, int fallback) {
		TextColor color = text.getStyle().getColor();
		return color == null ? fallback : 0xFF000000 | color.getValue();
	}
}
