package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class Winter extends Module {
	private final NumSetting frost = add(new NumSetting("Иней", 0.85, 0.2, 1, 0.05));
	private final BoolSetting snowfall = add(new BoolSetting("Снегопад", true));
	private final RandomSource random = RandomSource.create();
	private float applied;

	public Winter() {
		super("Зима", "Иней на траве и листве и снегопад вокруг", Category.WORLD, Icons.PINE);
	}

	public int tint(int color) {
		return enabled ? ARGB.srgbLerp(frost.f(), color, color & 0xFF000000 | 0xEAF2FF) : color;
	}

	@Override
	public void tick() {
		float now = enabled ? frost.f() : 0;
		if (now != applied && mc.level != null) mc.levelExtractor.allChanged();
		applied = now;
		if (!enabled || !snowfall.on() || mc.player == null || Modules.FOCUS.hidesAmbient()) return;
		Vec3 p = mc.player.position();
		for (int i = 0, n = Modules.ADAPTIVE.scale(6); i < n; i++) Ambient.snow(p.x + (random.nextDouble() * 2 - 1) * 14, p.y + random.nextDouble() * 10 - 2, p.z + (random.nextDouble() * 2 - 1) * 14, 0.8f + random.nextFloat() * 0.5f);
	}
}
