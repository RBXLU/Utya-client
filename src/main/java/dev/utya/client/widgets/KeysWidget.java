package dev.utya.client.widgets;

import dev.utya.client.module.Widget;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Clicks;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

public class KeysWidget extends Widget {
	private static final float K = 20, GAP = 2.5f, MOUSE = 17, SPACE = 10;
	private final BoolSetting mouse = add(new BoolSetting("Кнопки мыши", true));
	private final BoolSetting space = add(new BoolSetting("Пробел", true));
	private final Map<KeyMapping, Anim> pressed = new HashMap<>();

	public KeysWidget() {
		super("Клавиши", "WASD, кнопки мыши и пробел с подсветкой нажатий", Icons.KEYBOARD, 0.008, 0.6);
	}

	@Override
	protected float w(boolean preview) {
		return K * 3 + GAP * 2;
	}

	@Override
	protected float h(boolean preview) {
		return K * 2 + GAP + (mouse.on() ? GAP + MOUSE : 0) + (space.on() ? GAP + SPACE : 0);
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		var o = mc.options;
		key(g, o.keyUp, label(o.keyUp), null, K + GAP, 0, K, K);
		key(g, o.keyLeft, label(o.keyLeft), null, 0, K + GAP, K, K);
		key(g, o.keyDown, label(o.keyDown), null, K + GAP, K + GAP, K, K);
		key(g, o.keyRight, label(o.keyRight), null, (K + GAP) * 2, K + GAP, K, K);
		float y = K * 2 + GAP * 2, half = (w - GAP) / 2;
		if (mouse.on()) {
			key(g, o.keyAttack, "ЛКМ", Clicks.cps(true) + " CPS", 0, y, half, MOUSE);
			key(g, o.keyUse, "ПКМ", Clicks.cps(false) + " CPS", half + GAP, y, half, MOUSE);
			y += MOUSE + GAP;
		}
		if (space.on()) key(g, o.keyJump, "", null, 0, y, w, SPACE);
	}

	private String label(KeyMapping key) {
		String name = key.getTranslatedKeyMessage().getString();
		return name.length() > 3 ? name.substring(0, 3) : name;
	}

	private void key(GuiGraphicsExtractor g, KeyMapping key, String label, String sub, float x, float y, float w, float h) {
		boolean down = key.isDown();
		float t = pressed.computeIfAbsent(key, k -> new Anim(0)).update(down ? 1 : 0, down ? 0.55f : 0.14f), in = t * 0.8f;
		x += in;
		y += in;
		w -= in * 2;
		h -= in * 2;
		Render2D.shadow(g, x, y + 1, w, h, 4, ARGB.multiplyAlpha(0x59000000, 1 - t * 0.5f));
		Render2D.roundRect(g, x, y, w, h, 5, ARGB.srgbLerp(t, Theme.WIDGET, Theme.ACCENT));
		Render2D.border(g, x, y, w, h, 5, ARGB.multiplyAlpha(Theme.BORDER, 1 - t));
		int text = ARGB.srgbLerp(t, Theme.TEXT, Theme.ON_ACCENT);
		if (label.isEmpty()) {
			Render2D.roundRect(g, x + w / 2 - 9, y + h / 2 - 0.75f, 18, 1.5f, 0.75f, ARGB.srgbLerp(t, Theme.MUTED, Theme.ON_ACCENT));
		} else if (sub == null) {
			Font2D.BOLD.drawCentered(g, label, x + w / 2, y + h / 2, 7.5f, text);
		} else {
			Font2D.BOLD.drawCentered(g, label, x + w / 2, y + h / 2 - 3, 6.5f, text);
			Font2D.MEDIUM.drawCentered(g, sub, x + w / 2, y + h / 2 + 4, 5.5f, ARGB.srgbLerp(t, Theme.MUTED, Theme.ON_ACCENT));
		}
	}
}
