package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class Aura extends Module {
	private final ModeSetting particle = add(new ModeSetting("Частицы", Fx.NAMES));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final ModeSetting shape = add(new ModeSetting("Форма", "Кольцо", "Спираль", "Двойная спираль", "Нимб", "Сфера"));
	private final NumSetting radius = add(new NumSetting("Радиус", 0.8, 0.3, 2, 0.1));
	private final NumSetting density = add(new NumSetting("Плотность", 3, 1, 8, 1));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final BoolSetting thirdPerson = add(new BoolSetting("Только от третьего лица", true));
	private int age;

	public Aura() {
		super("Аура", "Светящиеся частицы кружатся вокруг тебя", Category.VISUAL, Icons.ORBIT);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || thirdPerson.on() && mc.options.getCameraType().isFirstPerson() || Modules.FOCUS.hidesAmbient()) return;
		age++;
		Vec3 p = mc.player.position();
		float h = mc.player.getBbHeight(), r = radius.f(), s = 0.14f * size.f();
		for (int i = 0; i < density.i(); i++) {
			float t = (float) i / density.i(), angle = age * 0.22f + t * Mth.TWO_PI, rr = r, y;
			switch (shape.get()) {
				case "Спираль" -> y = (age * 0.04f + t) % 1 * h;
				case "Двойная спираль" -> {
					angle = age * 0.3f + (i % 2) * Mth.PI;
					y = (age * 0.03f + t * 0.5f) % 1 * h;
				}
				case "Нимб" -> {
					y = h + 0.25f;
					rr = r * 0.45f;
				}
				case "Сфера" -> {
					float lat = Mth.sin(age * 0.11f + t * 7);
					y = h / 2 + lat * r;
					rr = r * Mth.sqrt(1 - lat * lat);
				}
				default -> y = h * 0.45f + Mth.sin(age * 0.1f) * 0.15f;
			}
			Fx.spawn(Fx.shape(particle.get()), p.x + Mth.cos(angle) * rr, p.y + y, p.z + Mth.sin(angle) * rr, rainbow.on() ? Fx.rainbow(t) : color.rgb(), s, 16).velocity(0, 0.012, 0).spin(0.08f).twinkle(0.3f);
		}
	}
}
