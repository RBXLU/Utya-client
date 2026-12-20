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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class Aura extends Module {
	private final ModeSetting particle = add(new ModeSetting("Частицы", Fx.NAMES));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final ModeSetting shape = add(new ModeSetting("Форма", "Кольцо", "Спираль", "Двойная спираль", "Нимб", "Сфера", "Восьмёрка", "Сатурн"));
	private final NumSetting radius = add(new NumSetting("Радиус", 0.8, 0.3, 2, 0.1));
	private final NumSetting density = add(new NumSetting("Плотность", 3, 1, 8, 1));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final BoolSetting thirdPerson = add(new BoolSetting("Только от третьего лица", true));

	public Aura() {
		super("Аура", "Светящиеся частицы кружатся вокруг тебя", Category.VISUAL, Icons.ORBIT);
	}

	private boolean visible() {
		return enabled && mc.player != null && (!thirdPerson.on() || !mc.options.getCameraType().isFirstPerson()) && !Modules.FOCUS.hidesAmbient();
	}

	@Override
	public void tick() {
		if (!visible() || mc.isPaused()) return;
		Fx.Shape style = Fx.shape(particle.get());
		boolean glow = style == Fx.Shape.GLOW;
		int age = mc.player.tickCount;
		if (glow && age % 2 != 0) return;
		float phase = (age % 240) / 40f;
		for (int i = 0, n = Modules.ADAPTIVE.scale(density.i()); i < n; i++) {
			float t = (float) i / n;
			Vec3 p = position(mc.player.position(), phase, t, helix() ? (phase * 0.5f + t) % 1 : 0);
			float s = size.f() * (glow ? 0.08f : 0.14f);
			Fx.spawn(glow && (age / 2 + i) % 5 == 0 ? Fx.Shape.SPARKLE : style, p.x, p.y, p.z, rainbow.on() ? Fx.rainbow(t) : color.rgb(), s, glow ? 10 : 16)
				.ambient().velocity(0, 0.012, 0).spin(0.08f).twinkle(0.3f);
		}
	}

	public void extract(Ribbons frame, float partial) {
		if (!visible() || !particle.is("Свечение")) return;
		Vec3 center = mc.player.getPosition(partial);
		float phase = (mc.player.tickCount % 240 + partial) / 40f;
		boolean helix = helix();
		int count = helix ? (shape.is("Спираль") ? 1 : 2) : density.i();
		int segments = Math.max(8, Modules.ADAPTIVE.scale(helix ? 56 : Math.max(10, 56 / count)));
		int base = color.rgb();
		for (int i = 0; i < count; i++) {
			frame.begin(segments + 1);
			float offset = (float) i / count;
			for (int j = 0; j <= segments; j++) {
				float t = (float) j / segments;
				float a = helix ? Mth.sin(t * Mth.PI) : Math.min(1, t * 12) * (1 - t * t);
				int rgb = rainbow.on() ? Fx.rainbow(1 + offset - t * 0.28f) : base;
				frame.point(position(center, phase, offset, t), size.f() * (0.035f + 0.06f * a), rgb, Math.max(0, a));
			}
		}
	}

	private boolean helix() {
		return shape.is("Спираль") || shape.is("Двойная спираль");
	}

	private Vec3 position(Vec3 center, float phase, float offset, float t) {
		float h = mc.player.getBbHeight(), r = radius.f();
		float angle = (phase + offset - t * 0.88f / density.i()) * Mth.TWO_PI;
		float y;
		switch (shape.get()) {
			case "Спираль", "Двойная спираль" -> {
				float strand = shape.is("Двойная спираль") && offset >= 0.5f ? 0.5f : 0;
				angle = (phase + strand - t * 1.3f) * Mth.TWO_PI;
				y = h * (0.05f + t);
			}
			case "Нимб" -> {
				y = h + 0.24f + Mth.sin(phase * Mth.PI) * 0.04f;
				r *= 0.48f;
			}
			case "Восьмёрка" -> {
				return center.add(r * Mth.cos(angle), h * (0.55f + 0.27f * Mth.sin(angle)), r * 0.65f * Mth.sin(2 * angle));
			}
			case "Сатурн" -> {
				float tilt = 0.55f * Mth.sin(angle + phase * Mth.PI);
				y = h * 0.55f + tilt * r;
				r *= Mth.sqrt(1 - tilt * tilt);
			}
			case "Сфера" -> {
				float tilt = offset * Mth.TWO_PI + phase * Mth.PI;
				float z = Mth.sin(angle) * r;
				return center.add(Mth.cos(angle) * r, h / 2 + z * Mth.sin(tilt), z * Mth.cos(tilt));
			}
			default -> y = h * 0.46f + 0.2f * Mth.sin(angle + phase * Mth.PI);
		}
		return center.add(Mth.cos(angle) * r, y, Mth.sin(angle) * r);
	}
}
