package dev.utya.client.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public final class Wheel {
	private static final float RX = 104, RY = 48;
	private static final Minecraft mc = Minecraft.getInstance();
	private final Supplier<List<Item>> items;
	private final Anim open = new Anim(0);
	private final List<Anim> active = new ArrayList<>();
	private boolean held;
	private float x, y;

	public record Item(String text, char icon, int color) {}

	public Wheel(Supplier<List<Item>> items) {
		this.items = items;
	}

	public boolean held() {
		return held;
	}

	public boolean turn(double dx, double dy) {
		x = Math.clamp(x + (float) dx * 0.3f, -RX, RX);
		y = Math.clamp(y + (float) dy * 0.3f, -RY, RY);
		return held;
	}

	public int tick(KeyMapping key, boolean on) {
		boolean pressed = false;
		while (key.consumeClick()) pressed = true;
		if (!on || mc.player == null || mc.gui.screen() != null) {
			held = false;
			return -1;
		}
		if (pressed && !held) x = y = 0;
		held |= pressed;
		if (!held || key.isDown()) return -1;
		held = false;
		return selected(items.get());
	}

	private static float x(int i, int n) {
		return i == 0 ? 0 : RX * Mth.cos((i - 1) * Mth.TWO_PI / (n - 1) - Mth.HALF_PI);
	}

	private static float y(int i, int n) {
		return i == 0 ? 0 : RY * Mth.sin((i - 1) * Mth.TWO_PI / (n - 1) - Mth.HALF_PI);
	}

	private int selected(List<Item> list) {
		int best = 0, n = list.size();
		for (int i = 1; i < n; i++) if (!list.get(i).text.isBlank() && Math.hypot(x - x(i, n), y - y(i, n)) < Math.hypot(x - x(best, n), y - y(best, n))) best = i;
		return best;
	}

	public void draw(GuiGraphicsExtractor g, String hint) {
		float t = open.update(held ? 1 : 0, 0.35f), cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		if (t < 0.01f || mc.player == null) return;
		List<Item> list = items.get();
		int selected = selected(list);
		Render2D.push(t);
		Render2D.circle(g, cx + x, cy + y, 2, Theme.TEXT);
		for (int i = 0; i < list.size(); i++) {
			if (active.size() == i) active.add(new Anim(0));
			Item item = list.get(i);
			String text = Font2D.MEDIUM.ellipsis(item.text, 7.5f, 84);
			if (text.isBlank()) continue;
			float on = active.get(i).update(i == selected ? 1 : 0, 0.35f), pad = item.icon == 0 ? 0 : 12, w = Font2D.MEDIUM.width(text, 7.5f) + 18 + pad, px = cx + x(i, list.size()) * t - w / 2, py = cy + y(i, list.size()) * t;
			pill(g, px, py, w, ARGB.srgbLerp(on, Theme.WIDGET, Theme.ACCENT));
			if (pad > 0) Font2D.ICON.icon(g, item.icon, px + 13, py, 9, 0, ARGB.srgbLerp(on, item.color, Theme.ON_ACCENT));
			Font2D.MEDIUM.draw(g, text, px + 9 + pad, py, 7.5f, ARGB.srgbLerp(on, Theme.TEXT, Theme.ON_ACCENT));
		}
		if (!hint.isEmpty()) {
			float w = Font2D.MEDIUM.width(hint, 6.5f) + 16;
			pill(g, cx - w / 2, cy + RY + 28, w, Theme.WIDGET);
			Font2D.MEDIUM.drawCentered(g, hint, cx, cy + RY + 28, 6.5f, Theme.MUTED);
		}
		Render2D.pop();
	}

	private static void pill(GuiGraphicsExtractor g, float x, float cy, float w, int color) {
		Render2D.shadow(g, x, cy - 8, w, 18, 6, 0x66000000);
		Render2D.roundRect(g, x, cy - 9, w, 18, 9, color);
		Render2D.border(g, x, cy - 9, w, 18, 9, Theme.BORDER);
	}
}
