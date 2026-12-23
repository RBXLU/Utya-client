package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.setting.TextSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Rules;
import dev.utya.client.util.Target;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class Phrases extends Module {
	private static final float RX = 104, RY = 48;
	public static KeyMapping key;
	private final NumSetting pause = add(new NumSetting("Пауза между повторами", 30, 5, 120, 5, " с"));
	private final List<Phrase> phrases = new ArrayList<>();
	private final Map<Phrase, Long> sent = new HashMap<>();
	private final Anim open = new Anim(0);
	private boolean held;
	private float x, y;

	private record Phrase(TextSetting text, Anim active, float x, float y) {}

	public Phrases() {
		super("Быстрые фразы", "Нажми H, и в чат уйдёт первая фраза. Удерживай H и веди мышь, чтобы выбрать другую. На Hypixel выключены", Category.UTIL, Icons.CHAT);
		String[] texts = {"спек", "!спек", "gg", "{nick}, го 1 на 1", "спасибо", ""};
		for (int i = 0; i < texts.length; i++) {
			float a = (i - 1) * Mth.TWO_PI / 5 - Mth.HALF_PI, r = i == 0 ? 0 : 1;
			phrases.add(new Phrase(add(new TextSetting("Фраза " + (i + 1), texts[i])), new Anim(0), RX * r * Mth.cos(a), RY * r * Mth.sin(a)));
		}
	}

	public boolean turn(double dx, double dy) {
		x = Math.clamp(x + (float) dx * 0.3f, -RX, RX);
		y = Math.clamp(y + (float) dy * 0.3f, -RY, RY);
		return held;
	}

	@Override
	public void tick() {
		boolean pressed = false;
		while (key.consumeClick()) pressed = true;
		if (!enabled || Rules.strict() || mc.player == null || mc.gui.screen() != null) {
			held = false;
			return;
		}
		if (pressed && !held) x = y = 0;
		held |= pressed;
		if (!held || key.isDown()) return;
		held = false;
		send(selected());
	}

	private Phrase selected() {
		Phrase best = phrases.getFirst();
		for (Phrase p : phrases) if (!p.text.get().isBlank() && Math.hypot(x - p.x, y - p.y) < Math.hypot(x - best.x, y - best.y)) best = p;
		return best;
	}

	private String text(Phrase p) {
		String text = p.text.get().strip().replace("{xyz}", mc.player.blockPosition().toShortString());
		return Target.get() == null ? text : text.replace("{nick}", Target.get().getName().getString());
	}

	private void send(Phrase p) {
		String text = text(p);
		long now = System.currentTimeMillis(), wait = sent.getOrDefault(p, 0L) + pause.i() * 1000L - now;
		if (text.isEmpty()) return;
		if (text.contains("{nick}")) Toasts.push(Utya.CRY, "Некого подставить", "Сначала ударь игрока, тогда вместо {nick} встанет его ник");
		else if (wait > 0) Toasts.push(Utya.CRY, "Фраза уже отправлена", Lang.tr("Повторить можно через %d с").formatted(wait / 1000 + 1));
		else {
			sent.put(p, now);
			if (text.startsWith("/")) mc.player.connection.sendCommand(text.substring(1));
			else mc.player.connection.sendChat(text);
		}
	}

	public void wheel(GuiGraphicsExtractor g) {
		float t = open.update(held ? 1 : 0, 0.35f), cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		if (t < 0.01f || mc.player == null) return;
		Phrase selected = selected();
		Render2D.push(t);
		Render2D.circle(g, cx + x, cy + y, 2, Theme.TEXT);
		for (Phrase p : phrases) {
			String text = Font2D.MEDIUM.ellipsis(text(p), 7.5f, 84);
			if (text.isEmpty()) continue;
			float on = p.active.update(p == selected ? 1 : 0, 0.35f), w = Font2D.MEDIUM.width(text, 7.5f) + 18, px = cx + p.x * t, py = cy + p.y * t;
			Render2D.shadow(g, px - w / 2, py - 8, w, 18, 6, 0x66000000);
			Render2D.roundRect(g, px - w / 2, py - 9, w, 18, 9, ARGB.srgbLerp(on, Theme.WIDGET, Theme.ACCENT));
			Render2D.border(g, px - w / 2, py - 9, w, 18, 9, Theme.BORDER);
			Font2D.MEDIUM.drawCentered(g, text, px, py, 7.5f, ARGB.srgbLerp(on, Theme.TEXT, Theme.ON_ACCENT));
		}
		Render2D.pop();
	}
}
