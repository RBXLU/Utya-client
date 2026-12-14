package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;

public class TimeChanger extends Module {
	private final ModeSetting preset = add(new ModeSetting("Время", "День", "Закат", "Ночь", "Рассвет", "Своё"));
	private final NumSetting custom = add(new NumSetting("Свои тики", 6000, 0, 23999, 250));

	public TimeChanger() {
		super("Время суток", "Своё время только у тебя на экране", Category.WORLD, Icons.CLOCK);
	}

	public long apply(long ticks) {
		if (!enabled) return ticks;
		long time = switch (preset.get()) {
			case "День" -> 6000;
			case "Закат" -> 12500;
			case "Ночь" -> 18000;
			case "Рассвет" -> 23300;
			default -> custom.i();
		};
		return Math.floorDiv(ticks, 24000L) * 24000L + time;
	}
}
