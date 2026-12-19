package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.DuckMesh;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Ribbons;
import dev.utya.client.util.Theme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class DuckParade extends Module {
	private static final int[] PASTEL = {0xFFFFCF70, 0xFFFFAABD, 0xFF79E2CF, 0xFFA6B9FF, 0xFFD7ABFF};
	private final NumSetting count = add(new NumSetting("Количество", 3, 1, 5, 1));
	private final ModeSetting palette = add(new ModeSetting("Палитра", "Утиная", "Пастель", "Цвет темы"));
	private final BoolSetting sparks = add(new BoolSetting("Искры", true));
	private final List<Vec3> path = new ArrayList<>(97);

	public DuckParade() {
		super("Утиный парад", "Утята идут за тобой по следам. Видны от третьего лица", Category.VISUAL, Icons.BIRD);
	}

	private boolean visible() {
		return enabled && mc.player != null && !mc.options.getCameraType().isFirstPerson() && !Modules.FOCUS.hidesAmbient();
	}

	@Override
	public void tick() {
		if (!visible() || mc.player.tickCount <= 1) {
			path.clear();
			return;
		}
		if (mc.isPaused()) return;
		Vec3 p = mc.player.position();
		if (!path.isEmpty() && path.getLast().distanceToSqr(p) > 16) path.clear();
		if (!path.isEmpty() && path.getLast().distanceToSqr(p) < 0.0025) return;
		path.add(p);
		if (path.size() > 96) path.removeFirst();
		if (sparks.on() && mc.player.tickCount % 6 == 0)
			Fx.spawn(Fx.Shape.SPARKLE, p.x, p.y + 0.12, p.z, color(0), 0.085f, 14).ambient().velocity(0, 0.025, 0).spin(0.12f);
	}

	private int color(int i) {
		return switch (palette.get()) {
			case "Пастель" -> PASTEL[i];
			case "Цвет темы" -> Theme.ACCENT;
			default -> 0xFFFFD34A;
		};
	}

	public void extract(Ribbons frame, float partial) {
		if (!visible() || path.size() < 2) return;
		Vec3 front = mc.player.getPosition(partial);
		float time = (mc.player.tickCount % 240 + partial) * Mth.TWO_PI / 24;
		double remaining = 0.82;
		int duck = 0;
		for (int j = path.size() - 2; j >= 0 && duck < count.i(); j--) {
			Vec3 back = path.get(j);
			double length = front.distanceTo(back);
			if (length < 1e-5) continue;
			while (remaining <= length && duck < count.i()) {
				Vec3 p = front.lerp(back, remaining / length);
				float phase = time - duck * 1.3f;
				float yaw = (float) Math.atan2(front.x - back.x, front.z - back.z) + 0.12f * Mth.sin(phase);
				frame.duck(new DuckMesh(p.subtract(frame.eye()).add(0, 0.065 + 0.045 * Mth.sin(phase * 2), 0), yaw, phase, color(duck)));
				remaining += 0.58;
				duck++;
			}
			remaining -= length;
			front = back;
		}
	}
}
