package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

public class Hitmarker extends Module {
	private final ModeSetting style = add(new ModeSetting("Стиль", "Крест", "Ромб", "Волна", "Уголки"));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.0f));
	private final BoolSetting theme = add(new BoolSetting("Цвет темы", false));
	private final NumSetting size = add(new NumSetting("Размер", 5, 3, 10, 1));
	private final NumSetting thickness = add(new NumSetting("Толщина", 1, 0.5, 3, 0.25));
	private final NumSetting duration = add(new NumSetting("Длительность", 300, 100, 750, 25) {
		@Override
		public String text() {
			return Lang.tr("%d мс").formatted(i());
		}
	});
	private long hitAt;

	public Hitmarker() {
		super("Хитмаркер", "Анимация у прицела при попадании", Category.COMBAT, Icons.CROSSHAIR);
	}

	public void onHit() {
		if (enabled && !Modules.FOCUS.hidesCombat()) hitAt = System.currentTimeMillis();
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		float t = (System.currentTimeMillis() - hitAt) / duration.f();
		if (t >= 0 && t < 1 && !Modules.FOCUS.hidesCombat()) draw(g, g.guiWidth() / 2f, g.guiHeight() / 2f, t);
	}

	public void preview(GuiGraphicsExtractor g, float x, float y, long now) {
		float t = now % (duration.i() + 450) - 450;
		draw(g, x, y, Math.max(0, t / duration.f()));
	}

	private void draw(GuiGraphicsExtractor g, float cx, float cy, float t) {
		int c = Render2D.alpha(theme.on() ? Theme.ACCENT : 0xFF000000 | color.rgb(), 1 - t * t);
		float ease = t * (2 - t), in = 3 + ease * 2, out = in + size.f(), w = thickness.f();
		if (style.is("Волна")) {
			float r = 4 + ease * (size.f() + 4);
			for (int i = 0; i < 32; i++) {
				float a = i * Mth.TWO_PI / 32, b = (i + 1) * Mth.TWO_PI / 32;
				Render2D.line(g, cx + Mth.cos(a) * r, cy + Mth.sin(a) * r, cx + Mth.cos(b) * r, cy + Mth.sin(b) * r, w, c);
			}
			return;
		}
		for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
			float x = cx + sx * out, y = cy + sy * out;
			switch (style.get()) {
				case "Ромб" -> Render2D.line(g, x, cy, cx, y, w, c);
				case "Уголки" -> {
					Render2D.line(g, x, y, cx + sx * in, y, w, c);
					Render2D.line(g, x, y, x, cy + sy * in, w, c);
				}
				default -> Render2D.line(g, cx + sx * in, cy + sy * in, x, y, w, c);
			}
		}
	}
}
