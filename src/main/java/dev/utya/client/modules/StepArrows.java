package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import net.minecraft.util.Mth;

public class StepArrows extends Module {
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.53f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final NumSetting duration = add(new NumSetting("Длительность", 1, 0.5, 3, 0.1, "x"));
	private double walked;
	private int side = 1;

	public StepArrows() {
		super("Стрелки шагов", "Светящиеся стрелки на земле показывают, куда ты идёшь", Category.VISUAL, Icons.ARROWS);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || !mc.player.onGround() || Modules.FOCUS.hidesAmbient()) return;
		double dx = mc.player.getX() - mc.player.xo, dz = mc.player.getZ() - mc.player.zo, d = Math.hypot(dx, dz);
		if (d < 0.01 || (walked += d) < 0.8) return;
		walked = 0;
		side = -side;
		double ox = -dz / d * 0.2 * side, oz = dx / d * 0.2 * side;
		Fx.spawn(Fx.Shape.CHEVRON, mc.player.getX() + ox, mc.player.getY() + 0.02, mc.player.getZ() + oz, rainbow.on() ? Fx.rainbow(0) : color.rgb(), 0.22f * size.f(), Math.round(30 * duration.f()))
			.ground((float) Mth.atan2(-dx, -dz));
	}
}
