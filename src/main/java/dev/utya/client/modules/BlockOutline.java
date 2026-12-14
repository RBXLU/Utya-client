package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import net.minecraft.util.ARGB;

public class BlockOutline extends Module {
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final NumSetting opacity = add(new NumSetting("Непрозрачность", 0.8, 0.2, 1, 0.05));
	private final NumSetting width = add(new NumSetting("Толщина", 1.5, 1, 4, 0.25, "x"));

	public BlockOutline() {
		super("Обводка блока", "Цветная рамка вокруг блока под прицелом", Category.VISUAL, Icons.BOX);
	}

	public int color() {
		return ARGB.color(Math.round(opacity.f() * 255), rainbow.on() ? Fx.rainbow(0) : color.rgb());
	}

	public float width(float base) {
		return base * width.f();
	}
}
