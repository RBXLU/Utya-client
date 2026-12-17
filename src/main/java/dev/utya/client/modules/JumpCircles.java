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

public class JumpCircles extends Module {
	private final ModeSetting style = add(new ModeSetting("Стиль", "Кольцо", "Двойное кольцо", "Свечение"));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final NumSetting duration = add(new NumSetting("Длительность", 1, 0.5, 2, 0.1, "x"));
	private final BoolSetting landing = add(new BoolSetting("И при приземлении", false));
	private boolean ground = true;
	private double floor;

	public JumpCircles() {
		super("Круги от прыжка", "Мягкое кольцо расходится по земле, когда прыгаешь", Category.VISUAL, Icons.JUMP);
	}

	@Override
	public void tick() {
		if (mc.player == null) return;
		boolean now = mc.player.onGround();
		if (enabled && !Modules.FOCUS.hidesAmbient() && now != ground && (now ? landing.on() : mc.player.getDeltaMovement().y > 0)) spawn(mc.player.getX(), now ? mc.player.getY() : floor, mc.player.getZ());
		if (now) floor = mc.player.getY();
		ground = now;
	}

	private void spawn(double x, double y, double z) {
		int rgb = rainbow.on() ? Fx.rainbow(0) : color.rgb(), life = Math.round(22 * duration.f());
		float s = 0.6f * size.f();
		Fx.spawn(style.is("Свечение") ? Fx.Shape.GLOW : Fx.Shape.RING, x, y + 0.02, z, rgb, s, life).flat();
		if (style.is("Двойное кольцо")) Fx.spawn(Fx.Shape.RING, x, y + 0.03, z, rgb, s * 0.6f, life * 3 / 2).flat();
	}
}
