package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Icons;

public class Weather extends Module {
	private final ModeSetting mode = add(new ModeSetting("Погода", "Ясно", "Дождь", "Гроза"));

	public Weather() {
		super("Погода", "Убирает дождь или включает его только для тебя", Category.WORLD, Icons.RAIN);
	}

	public float rain(float level) {
		return enabled ? mode.is("Ясно") ? 0 : 1 : level;
	}

	public float thunder(float level) {
		return enabled ? mode.is("Гроза") ? 1 : 0 : level;
	}
}
