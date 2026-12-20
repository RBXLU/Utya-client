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
import net.minecraft.world.phys.Vec3;

public class JumpCircles extends Module {
	private final ModeSetting style = add(new ModeSetting("Стиль", "Кольцо", "Двойное кольцо", "Свечение", "Лотос"));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final NumSetting duration = add(new NumSetting("Длительность", 1, 0.5, 2, 0.1, "x"));
	private final BoolSetting landing = add(new BoolSetting("И при приземлении", false));
	private final List<Wave> waves = new ArrayList<>();
	private boolean ground, ready;
	private double floor;

	public JumpCircles() {
		super("Круги от прыжка", "Мягкое кольцо расходится по земле, когда прыгаешь", Category.VISUAL, Icons.JUMP);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || Modules.FOCUS.hidesAmbient() || mc.player.tickCount <= 1) {
			waves.clear();
			ready = false;
			return;
		}
		if (mc.isPaused()) return;
		int tick = mc.player.tickCount;
		waves.removeIf(w -> tick - w.start >= w.life);
		boolean now = mc.player.onGround();
		if (ready && now != ground && (now ? landing.on() : mc.player.getDeltaMovement().y > 0)) {
			Vec3 p = new Vec3(mc.player.getX(), (now ? mc.player.getY() : floor) + 0.025, mc.player.getZ());
			spawn(p, tick);
		}
		if (now) floor = mc.player.getY();
		ground = now;
		ready = true;
	}

	private void spawn(Vec3 p, int tick) {
		int life = Math.round(22 * duration.f()), rgb = rainbow.on() ? Fx.rainbow(0) : color.rgb();
		if (style.is("Свечение")) {
			Fx.spawn(Fx.Shape.GLOW, p.x, p.y, p.z, rgb, 0.6f * size.f(), life).ambient().flat();
			return;
		}
		waves.add(new Wave(p, tick, life, size.f(), style.is("Двойное кольцо"), style.is("Лотос")));
		for (int i = 0; i < 10; i++) {
			float a = Mth.TWO_PI * i / 10, vx = Mth.cos(a), vz = Mth.sin(a);
			Fx.spawn(i % 3 == 0 ? Fx.Shape.SPARKLE : Fx.Shape.GLOW, p.x + vx * 0.18, p.y, p.z + vz * 0.18, rainbow.on() ? Fx.rainbow(i / 10f) : rgb, 0.075f * size.f(), life / 2 + i % 4)
				.ambient().velocity(vx * 0.105 * size.f(), 0.04 + (i % 3) * 0.02, vz * 0.105 * size.f()).gravity(0.09f, 0.9f).spin(0.12f);
		}
	}

	public void extract(Ribbons frame, float partial) {
		if (!enabled) return;
		for (Wave w : waves) {
			float t = (mc.player.tickCount - w.start + partial) / w.life;
			ring(frame, w, t);
			if (w.echo && t > 0.2f) ring(frame, w, (t - 0.2f) / 0.8f);
		}
	}

	private void ring(Ribbons frame, Wave w, float t) {
		float r = w.size * (0.14f + 1.1f * t * (2 - t)), fade = Math.min(1, t * 12) * (1 - t * t);
		int n = Math.max(w.lotus ? 36 : 20, Modules.ADAPTIVE.scale(64));
		frame.begin(n + 1);
		int base = color.rgb();
		for (int i = 0; i <= n; i++) {
			float u = (float) i / n, angle = u * Mth.TWO_PI;
			float radius = w.lotus ? r * (0.8f + 0.2f * Mth.cos(6 * angle - t * Mth.PI)) : r;
			float pulse = 0.8f + 0.2f * Mth.cos(angle * 4 - t * Mth.TWO_PI);
			frame.point(w.center.x + Mth.cos(angle) * radius, w.center.y, w.center.z + Mth.sin(angle) * radius, 0.095f * w.size * pulse, rainbow.on() ? Fx.rainbow(u) : base, fade * pulse);
		}
	}

	private record Wave(Vec3 center, int start, int life, float size, boolean echo, boolean lotus) {
	}
}
