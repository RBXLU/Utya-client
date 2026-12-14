package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Hitmarker extends Module {
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.0f));
	private final NumSetting size = add(new NumSetting("Размер", 5, 3, 10, 1));
	private long hitAt;

	public Hitmarker() {
		super("Хитмаркер", "Крестик у прицела при попадании", Category.COMBAT, Icons.CROSSHAIR);
	}

	public void onHit() {
		hitAt = System.currentTimeMillis();
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		float t = (System.currentTimeMillis() - hitAt) / 300f;
		if (t >= 1) return;
		int c = Render2D.alpha(0xFF000000 | color.rgb(), 1 - t * t);
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f, in = 3 + t * 2, out = in + size.f();
		for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) Render2D.line(g, cx + sx * in, cy + sy * in, cx + sx * out, cy + sy * out, 1, c);
	}
}
