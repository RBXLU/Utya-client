package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class Ambient extends Module {
	private static final int[] SAKURA = {0xFFC4DA, 0xFFAFCB, 0xFFD9E6}, AUTUMN = {0xF2994A, 0xE0583A, 0xF2C94C, 0xC0612B};
	private final ModeSetting type = add(new ModeSetting("Эффект", "Снег", "Лепестки сакуры", "Осенние листья", "Пепел", "Светлячки", "Звёздная пыль"));
	private final NumSetting density = add(new NumSetting("Плотность", 4, 1, 20, 1));
	private final NumSetting radius = add(new NumSetting("Радиус", 12, 4, 24, 1));
	private final RandomSource random = RandomSource.create();

	public Ambient() {
		super("Атмосфера", "Снег, лепестки или светлячки в воздухе вокруг", Category.WORLD, Icons.SNOW);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || mc.isPaused() || Modules.FOCUS.hidesAmbient()) return;
		Vec3 p = mc.player.position();
		double r = radius.get();
		for (int i = 0, n = Modules.ADAPTIVE.scale(density.i()); i < n; i++) {
			double x = p.x + (random.nextDouble() * 2 - 1) * r, z = p.z + (random.nextDouble() * 2 - 1) * r, y = p.y + random.nextDouble() * 10 - 2;
			float s = 0.8f + random.nextFloat() * 0.5f;
			switch (type.get()) {
				case "Лепестки сакуры" -> leaf(x, y, z, SAKURA, s);
				case "Осенние листья" -> leaf(x, y, z, AUTUMN, s * 1.2f);
				case "Пепел" -> drift(Fx.spawn(Fx.Shape.GLOW, x, y, z, 0xB9B4AE, 0.05f * s, 120), -0.015);
				case "Светлячки" -> drift(Fx.spawn(Fx.Shape.GLOW, x, y - 2, z, 0xD4FF70, 0.09f * s, 100), 0).twinkle(0.8f).sway(0.004f);
				case "Звёздная пыль" -> drift(Fx.spawn(Fx.Shape.SPARKLE, x, y, z, 0xD9CCFF, 0.07f * s, 90), 0.01).twinkle(0.9f).spin(0.03f);
				default -> snow(x, y, z, s);
			}
		}
	}

	private Fx.P leaf(double x, double y, double z, int[] colors, float s) {
		return drift(Fx.spawn(Fx.Shape.PETAL, x, y, z, colors[random.nextInt(colors.length)], 0.1f * s, 140), -0.03).spin(0.08f);
	}

	public static Fx.P snow(double x, double y, double z, float s) {
		return drift(Fx.spawn(Fx.Shape.SNOW, x, y, z, 0xF4F8FF, 0.09f * s, 120), -0.04).spin(0.03f);
	}

	private static Fx.P drift(Fx.P fx, double fall) {
		return fx.velocity(0.01, fall, 0.006).gravity(0, 1).sway(0.002f);
	}
}
