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
import java.util.Set;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

public class HitParticles extends Module {
	private static final Set<ParticleType<?>> VANILLA = Set.of(ParticleTypes.CRIT, ParticleTypes.ENCHANTED_HIT, ParticleTypes.DAMAGE_INDICATOR, ParticleTypes.SWEEP_ATTACK);
	private final ModeSetting type = add(new ModeSetting("Эффект", "Искры", "Звёзды", "Сердца", "Снежинки", "Волна", "Пузыри"));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.12f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final NumSetting amount = add(new NumSetting("Количество", 12, 4, 30, 1));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final BoolSetting hideVanilla = add(new BoolSetting("Скрыть стандартные", true));
	private final RandomSource random = RandomSource.create();

	public HitParticles() {
		super("Партиклы удара", "Вспышка искр, звёзд или сердец при ударе", Category.COMBAT, Icons.SPARKLES);
	}

	public void onHit(Entity target) {
		if (!enabled || Modules.FOCUS.hidesCombat()) return;
		double x = target.getX(), y = target.getY() + target.getBbHeight() * 0.55, z = target.getZ();
		if (type.is("Пузыри")) {
			for (int i = 0; i < amount.i() * 2 / 3; i++)
				Fx.spawn(Fx.Shape.RING, x + random.nextGaussian() * 0.3, y + random.nextGaussian() * 0.3, z + random.nextGaussian() * 0.3, color((float) i / amount.i()), (0.14f + random.nextFloat() * 0.14f) * size.f(), 12 + random.nextInt(8))
					.velocity(0, 0.03, 0).gravity(0, 0.9f);
			return;
		}
		boolean hearts = type.is("Сердца"), wave = type.is("Волна");
		if (wave) Fx.spawn(Fx.Shape.RING, x, y, z, color(0), 0.9f * size.f(), 9);
		for (int i = 0; i < amount.i(); i++) {
			double dx = random.nextGaussian(), dy = random.nextGaussian(), dz = random.nextGaussian(), k = (0.12 + random.nextDouble() * 0.16) / Math.sqrt(dx * dx + dy * dy + dz * dz);
			Fx.Shape shape = wave ? Fx.Shape.GLOW : hearts ? Fx.Shape.HEART : Fx.shape(type.get());
			Fx.P fx = Fx.spawn(shape, x, y, z, color((float) i / amount.i()), (wave ? 0.08f : 0.12f) * size.f(), 12 + random.nextInt(10));
			if (hearts) fx.velocity(dx * k * 0.4, 0.06 + random.nextDouble() * 0.04, dz * k * 0.4).gravity(-0.05f, 0.88f);
			else fx.velocity(dx * k, dy * k + 0.08, dz * k).gravity(0.45f, 0.86f).spin((random.nextFloat() - 0.5f) * 0.5f).bounce();
		}
	}

	public boolean hides(ParticleType<?> type) {
		return enabled && hideVanilla.on() && !Modules.FOCUS.hidesCombat() && VANILLA.contains(type);
	}

	private int color(float t) {
		return rainbow.on() ? Fx.rainbow(t) : color.rgb();
	}
}
