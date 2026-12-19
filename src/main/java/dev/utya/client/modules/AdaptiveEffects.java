package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.EffectBudget;
import dev.utya.client.util.Icons;

public class AdaptiveEffects extends Module {
	public final NumSetting target = add(new NumSetting("Цель FPS", 120, 30, 240, 10));
	private final EffectBudget budget = new EffectBudget();
	private int ticks;

	public AdaptiveEffects() {
		super("Адаптивные эффекты", "Уменьшает плотность фоновых эффектов при падении FPS", Category.UTIL, Icons.GAUGE);
		enabled = true;
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || mc.player.tickCount < 20) {
			budget.reset();
			ticks = 0;
		} else if (mc.gui.screen() == null && !mc.isPaused() && ++ticks >= 20) {
			ticks = 0;
			budget.sample(mc.getFps(), target.i());
		}
	}

	public int scale(int count) {
		return enabled ? budget.scale(count) : count;
	}
}
