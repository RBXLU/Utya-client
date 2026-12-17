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
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class Trails extends Module {
	private final ModeSetting particle = add(new ModeSetting("Частицы", Fx.NAMES));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.55f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final NumSetting density = add(new NumSetting("Плотность", 3, 1, 8, 1));
	private final NumSetting height = add(new NumSetting("Высота", 0.1, 0, 1.8, 0.1));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final RandomSource random = RandomSource.create();
	private @Nullable Vec3 last;

	public Trails() {
		super("Тропы", "Светящийся след за тобой при движении", Category.VISUAL, Icons.FOOTPRINTS);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || Modules.FOCUS.hidesAmbient()) {
			last = null;
			return;
		}
		Vec3 now = mc.player.position();
		if (last != null && now.distanceToSqr(last) > 0.0025) {
			for (int i = 0; i < density.i(); i++) {
				Vec3 p = last.lerp(now, (double) i / density.i());
				Fx.spawn(Fx.shape(particle.get()), p.x + random.nextGaussian() * 0.06, p.y + height.get(), p.z + random.nextGaussian() * 0.06,
					rainbow.on() ? Fx.rainbow(i * 0.05f) : color.rgb(), 0.12f * size.f(), 26 + random.nextInt(8)).velocity(0, 0.008, 0).spin(0.05f);
			}
		}
		last = now;
	}
}
