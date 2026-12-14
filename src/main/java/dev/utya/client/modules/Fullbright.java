package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;

public class Fullbright extends Module {
	public final NumSetting strength = add(new NumSetting("Сила", 1, 0.1, 1, 0.05));

	public Fullbright() {
		super("Яркость", "Видно всё даже в темноте, как с ночным зрением", Category.VISUAL, Icons.SUN);
	}
}
