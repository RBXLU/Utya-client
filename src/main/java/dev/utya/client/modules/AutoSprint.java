package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.util.Icons;

public class AutoSprint extends Module {
	private boolean held;

	public AutoSprint() {
		super("Автоспринт", "Бег включён всегда, как Toggle Sprint в настройках игры", Category.UTIL, Icons.RUNNER);
	}

	@Override
	public void tick() {
		if (enabled || held) mc.options.keySprint.setDown(enabled);
		held = enabled;
	}
}
