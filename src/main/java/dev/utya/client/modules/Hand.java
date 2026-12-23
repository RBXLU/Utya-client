package dev.utya.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import net.minecraft.world.entity.HumanoidArm;

public class Hand extends Module {
	private final NumSetting fov = add(new NumSetting("Поле зрения руки", 70, 40, 110, 1, "°"));
	private final NumSetting scale = add(new NumSetting("Размер предмета", 1, 0.4, 1.5, 0.05));
	private final NumSetting x = add(new NumSetting("Сдвиг по X", 0, -0.6, 0.6, 0.02));
	private final NumSetting y = add(new NumSetting("Сдвиг по Y", 0, -0.6, 0.6, 0.02));
	private final NumSetting z = add(new NumSetting("Сдвиг по Z", 0, -0.6, 0.6, 0.02));
	private final NumSetting rx = add(new NumSetting("Наклон", 0, -90, 90, 1, "°"));
	private final NumSetting ry = add(new NumSetting("Поворот", 0, -90, 90, 1, "°"));
	private final NumSetting rz = add(new NumSetting("Крен", 0, -90, 90, 1, "°"));
	private final NumSetting offhand = add(new NumSetting("Опустить вторую руку", 0, 0, 0.5, 0.02));
	private final BoolSetting hideEmpty = add(new BoolSetting("Скрыть пустую руку", false));
	private final BoolSetting noBob = add(new BoolSetting("Без покачивания при ходьбе", false));

	public Hand() {
		super("Рука", "Положение, поворот и размер предмета, поле зрения руки, низкий щит", Category.VISUAL, Icons.HAND);
	}

	public void itemTransform(PoseStack pose, HumanoidArm arm) {
		if (!enabled) return;
		int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
		pose.translate(invert * x.f(), y.f() - (arm != mc.options.mainHand().get() ? offhand.f() : 0), z.f());
		pose.mulPose(Axis.XP.rotationDegrees(rx.f()));
		pose.mulPose(Axis.YP.rotationDegrees(invert * ry.f()));
		pose.mulPose(Axis.ZP.rotationDegrees(invert * rz.f()));
		pose.scale(scale.f(), scale.f(), scale.f());
	}

	public float fov(float base) {
		return enabled ? base * fov.f() / 70 : base;
	}

	public boolean hideEmpty() {
		return enabled && hideEmpty.on();
	}

	public boolean bob() {
		return !enabled || !noBob.on();
	}
}
