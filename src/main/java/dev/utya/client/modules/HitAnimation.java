package dev.utya.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import net.minecraft.util.Mth;

public class HitAnimation extends Module {
	private final ModeSetting style = add(new ModeSetting("Стиль", "Ванилла", "1.7", "Плавная", "Рубящая", "Вращение", "Выпад", "Блокхит", "Боковая", "Толчок вниз", "Кувырок", "Пружина"));
	private final NumSetting speed = add(new NumSetting("Длительность взмаха", 1, 0.5, 3, 0.1, "x"));
	private final NumSetting power = add(new NumSetting("Сила взмаха", 1, 0, 2, 0.05, "x"));
	private final BoolSetting steady = add(new BoolSetting("Спешка не ускоряет взмах", false));
	public final BoolSetting noDip = add(new BoolSetting("Не опускать предмет после удара", true));
	public final BoolSetting noEquip = add(new BoolSetting("Без анимации смены предмета", false));

	public HitAnimation() {
		super("Анимация удара", "Стиль, сила и длительность взмаха руки", Category.COMBAT, Icons.SWORD);
	}

	public int swingDuration(int ticks, int base) {
		return enabled ? Math.max(2, Math.round((steady.on() ? base : ticks) * speed.f())) : ticks;
	}

	public boolean swing(PoseStack pose, float a, int invert) {
		if (!enabled) return false;
		float k = power.f(), arc = Mth.sin(Mth.sqrt(a) * Mth.PI) * k, half = Mth.sin(a * Mth.PI) * k;
		switch (style.get()) {
			case "Ванилла" -> {
				pose.translate(invert * -0.4f * arc, 0.2f * Mth.sin(Mth.sqrt(a) * Mth.TWO_PI) * k, -0.2f * half);
				classic(pose, a, arc, k, invert);
			}
			case "1.7" -> classic(pose, a, arc, k, invert);
			case "Плавная" -> {
				pose.translate(invert * -0.1f * arc, 0.05f * arc, -0.1f * half);
				pose.mulPose(Axis.XP.rotationDegrees(arc * -50));
				pose.mulPose(Axis.YP.rotationDegrees(invert * arc * 12));
			}
			case "Рубящая" -> {
				pose.translate(0, 0.15f, 0);
				pose.mulPose(Axis.XP.rotationDegrees(-half * 110));
				pose.translate(0, -0.15f, 0);
			}
			case "Вращение" -> pose.mulPose(Axis.YP.rotationDegrees(invert * a * 360 * k));
			case "Блокхит" -> {
				block(pose, invert, a);
				pose.mulPose(Axis.XP.rotationDegrees(-arc * 20));
			}
			case "Боковая" -> {
				pose.translate(invert * -0.3f * arc, 0, -0.3f * half);
				pose.mulPose(Axis.YP.rotationDegrees(invert * arc * 60));
				pose.mulPose(Axis.ZP.rotationDegrees(invert * arc * 50));
			}
			case "Толчок вниз" -> {
				pose.translate(0, -0.3f * half, -0.1f * half);
				block(pose, invert, a);
				pose.mulPose(Axis.XP.rotationDegrees(arc * 20));
			}
			case "Кувырок" -> {
				pose.translate(0, 0.15f * half, 0);
				pose.mulPose(Axis.XP.rotationDegrees(-360 * (1 - (1 - a) * (1 - a) * (1 - a))));
			}
			case "Пружина" -> {
				float d = Mth.sin(a * 3 * Mth.PI) * (1 - a) * (1 - a) * k;
				pose.translate(0, 0.05f * d, -0.25f * d);
				pose.mulPose(Axis.XP.rotationDegrees(d * -25));
			}
			default -> pose.translate(invert * -0.05f * arc, 0.05f * arc, -0.5f * half);
		}
		return true;
	}

	private static void classic(PoseStack pose, float a, float arc, float k, int invert) {
		pose.mulPose(Axis.YP.rotationDegrees(invert * (45 - Mth.sin(a * a * Mth.PI) * 20 * k)));
		pose.mulPose(Axis.ZP.rotationDegrees(invert * arc * -20));
		pose.mulPose(Axis.XP.rotationDegrees(arc * -80));
		pose.mulPose(Axis.YP.rotationDegrees(invert * -45));
	}

	private static void block(PoseStack pose, int invert, float a) {
		float w = Math.min(1, Mth.sin(a * Mth.PI) * 4);
		pose.translate(0, 0.15f * w, 0);
		pose.mulPose(Axis.ZP.rotationDegrees(invert * 80 * w));
		pose.mulPose(Axis.YP.rotationDegrees(invert * 90 * w));
	}
}
