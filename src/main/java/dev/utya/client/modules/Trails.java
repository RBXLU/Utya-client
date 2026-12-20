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
import dev.utya.client.util.Ribbons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class Trails extends Module {
	private static final int LIFE = 22;
	private final ModeSetting particle = add(new ModeSetting("Частицы", Fx.NAMES));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.55f));
	private final BoolSetting twin = add(new BoolSetting("Переплетение", false));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final NumSetting density = add(new NumSetting("Плотность", 3, 1, 8, 1));
	private final NumSetting height = add(new NumSetting("Высота", 0.1, 0, 1.8, 0.1));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final RandomSource random = RandomSource.create();
	private final List<Vec3> path = new ArrayList<>(LIFE + 2);

	public Trails() {
		super("Тропы", "Светящийся след за тобой при движении", Category.VISUAL, Icons.FOOTPRINTS);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || Modules.FOCUS.hidesAmbient()) {
			path.clear();
			return;
		}
		if (mc.isPaused()) return;
		Vec3 now = mc.player.position();
		if (mc.player.tickCount <= 1 || !path.isEmpty() && now.distanceToSqr(path.getLast()) > 16) path.clear();
		Vec3 last = path.isEmpty() ? now : path.getLast();
		path.add(now);
		if (path.size() > LIFE + 1) path.removeFirst();
		double d = now.distanceTo(last);
		if (d < 0.01) return;
		Fx.Shape shape = Fx.shape(particle.get());
		boolean glow = shape == Fx.Shape.GLOW;
		int n = Math.clamp((int) Math.ceil(d * density.i() * (glow ? 1.5 : 3)), 1, 12);
		n = Modules.ADAPTIVE.scale(n);
		for (int i = 0; i < n; i++) {
			Vec3 p = last.lerp(now, (i + random.nextFloat()) / n);
			float s = size.f() * (0.08f + random.nextFloat() * 0.06f);
			Fx.spawn(glow && random.nextInt(4) == 0 ? Fx.Shape.SPARKLE : shape, p.x + random.nextGaussian() * 0.035, p.y + height.get(), p.z + random.nextGaussian() * 0.035,
				rainbow.on() ? Fx.rainbow(0) : color.rgb(), glow ? s * 0.65f : s, 15 + random.nextInt(9))
				.ambient().velocity(random.nextGaussian() * 0.007, 0.006 + random.nextDouble() * 0.02, random.nextGaussian() * 0.007).spin(0.06f).twinkle(0.35f);
		}
	}

	public void extract(Ribbons frame, float partial) {
		if (!enabled || !particle.is("Свечение") || path.size() < 3) return;
		if (twin.on()) {
			strand(frame, partial, -1);
			strand(frame, partial, 1);
		} else strand(frame, partial, 0);
	}

	private void strand(Ribbons frame, float partial, int side) {
		Vec3 last = null;
		int base = color.rgb();
		for (int i = 1; i < path.size(); i++) {
			float t = (path.size() - 1 - i) / (float) LIFE;
			Vec3 p = path.get(i - 1).lerp(path.get(i), partial);
			if (last == null) frame.begin(path.size() - 1);
			else if (p.distanceToSqr(last) < 1e-6) continue;
			last = p;
			if (side != 0) {
				float angle = t * Mth.TWO_PI * 2, r = side * 0.115f * size.f();
				p = p.add(r * Mth.cos(angle), Math.abs(r) + r * Mth.sin(angle), r * Mth.cos(angle));
			}
			frame.point(p.x, p.y + height.get() + t * t * 0.16, p.z, size.f() * (side == 0 ? 1 : 0.58f) * (0.16f - 0.13f * t) * (t == 0 ? 0.3f : 1),
				rainbow.on() ? Fx.rainbow((side < 0 ? 1.45f : 1) - t * 0.5f) : base, (1 - t) * (1 - t));
		}
	}
}
