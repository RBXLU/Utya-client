package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;

public class AspectRatio extends Module {
	private final ModeSetting format = add(new ModeSetting("Формат", "4:3", "5:4", "16:10", "1:1", "Свой"));
	private final NumSetting custom = add(new NumSetting("Своё соотношение", 1.33, 0.8, 2.4, 0.01));

	public AspectRatio() {
		super("Соотношение сторон", "Растянутое изображение как на 4:3, без смены разрешения", Category.VISUAL, Icons.RATIO);
	}

	public float apply(float width, float height) {
		if (!enabled) return width;
		return height * switch (format.get()) {
			case "4:3" -> 4 / 3f;
			case "5:4" -> 5 / 4f;
			case "16:10" -> 16 / 10f;
			case "1:1" -> 1f;
			default -> custom.f();
		};
	}
}
