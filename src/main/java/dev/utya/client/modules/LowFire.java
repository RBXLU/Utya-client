package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;

public class LowFire extends Module {
	public final NumSetting offset = add(new NumSetting("Опустить на", 0.3, 0.1, 0.6, 0.05));

	public LowFire() {
		super("Низкий огонь", "Огонь на экране не закрывает обзор", Category.VISUAL, Icons.FLAME);
	}
}
