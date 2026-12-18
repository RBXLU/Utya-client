package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Icons;

public class Removals extends Module {
	public final BoolSetting hurtCam = add(new BoolSetting("Тряска от урона", true));
	public final BoolSetting pumpkin = add(new BoolSetting("Тыква на голове", true));
	public final BoolSetting nausea = add(new BoolSetting("Тошнота и портал", true));
	public final BoolSetting totem = add(new BoolSetting("Анимация тотема", false));
	public final BoolSetting bossBar = add(new BoolSetting("Полоса босса", false));

	public Removals() {
		super("Убрать лишнее", "Отключает то, что мешает смотреть: тряску, тыкву, тошноту, тотем, полосу босса", Category.VISUAL, Icons.EYE_OFF);
	}

	public boolean on(BoolSetting setting) {
		return enabled && setting.on();
	}
}
