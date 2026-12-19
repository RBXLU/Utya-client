package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

public class Crosshair extends Module {
	private final ModeSetting style = add(new ModeSetting("Стиль", "Крест", "Крест с точкой", "Точка", "Круг", "Уголки", "Ромб"));
	private final NumSetting length = add(new NumSetting("Длина", 4, 1, 10, 0.5));
	private final NumSetting gap = add(new NumSetting("Зазор", 2, 0, 8, 0.5));
	private final NumSetting thickness = add(new NumSetting("Толщина", 1, 0.5, 3, 0.25));
	private final BoolSetting colored = add(new BoolSetting("Цветной", false));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting outline = add(new BoolSetting("Обводка", true));
	private final BoolSetting dynamic = add(new BoolSetting("Раздвигать при движении", true));
	private final Anim spread = new Anim(0);

	public Crosshair() {
		super("Прицел", "Свой прицел вместо стандартного: крест, точка, круг", Category.VISUAL, Icons.TARGET);
	}

	public void draw(GuiGraphicsExtractor g) {
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		boolean moving = dynamic.on() && mc.player != null && mc.player.getDeltaMovement().horizontalDistanceSqr() > 0.003;
		draw(g, cx, cy, spread.update(moving ? 1 : 0, 0.2f));
	}

	public void preview(GuiGraphicsExtractor g, float x, float y, long now) {
		draw(g, x, y, dynamic.on() ? 0.5f - 0.5f * Mth.cos(now % 1800 * Mth.TWO_PI / 1800) : 0);
	}

	private void draw(GuiGraphicsExtractor g, float cx, float cy, float motion) {
		float gp = gap.f() + motion * 2, t = thickness.f();
		if (outline.on()) shape(g, cx, cy, gp, t, 0.75f, 0xB0000000);
		shape(g, cx, cy, gp, t, 0, colored.on() ? 0xFF000000 | color.rgb() : 0xFFFFFFFF);
	}

	private void shape(GuiGraphicsExtractor g, float cx, float cy, float gp, float t, float o, int c) {
		float l = length.f(), h = t / 2;
		switch (style.get()) {
			case "Точка" -> Render2D.circle(g, cx, cy, t + 0.5f + o, c);
			case "Ромб" -> {
				float r = gp + l;
				for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2)
					Render2D.line(g, cx + sx * r, cy, cx, cy + sy * r, t + o * 2, c);
			}
			case "Круг" -> {
				float r = gp + l / 2;
				for (int i = 0; i < 32; i++) {
					float a0 = i * Mth.TWO_PI / 32, a1 = (i + 1) * Mth.TWO_PI / 32;
					Render2D.line(g, cx + Mth.cos(a0) * r, cy + Mth.sin(a0) * r, cx + Mth.cos(a1) * r, cy + Mth.sin(a1) * r, t + o * 2, c);
				}
			}
			case "Уголки" -> {
				for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
					float x = cx + sx * (gp + h), y = cy + sy * (gp + h);
					Render2D.rect(g, Math.min(x, x + sx * l) - h - o, y - h - o, l + t + o * 2, t + o * 2, c);
					Render2D.rect(g, x - h - o, Math.min(y, y + sy * l) - h - o, t + o * 2, l + t + o * 2, c);
				}
			}
			default -> {
				Render2D.rect(g, cx - h - o, cy - gp - l - o, t + o * 2, l + o * 2, c);
				Render2D.rect(g, cx - h - o, cy + gp - o, t + o * 2, l + o * 2, c);
				Render2D.rect(g, cx - gp - l - o, cy - h - o, l + o * 2, t + o * 2, c);
				Render2D.rect(g, cx + gp - o, cy - h - o, l + o * 2, t + o * 2, c);
				if (style.is("Крест с точкой")) Render2D.rect(g, cx - h - o, cy - h - o, t + o * 2, t + o * 2, c);
			}
		}
	}
}
