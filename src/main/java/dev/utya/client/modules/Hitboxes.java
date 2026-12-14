package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Hitboxes extends Module {
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final BoolSetting team = add(new BoolSetting("Цвет команды", true));
	private final NumSetting width = add(new NumSetting("Толщина", 2, 1, 5, 0.5));
	private final NumSetting fill = add(new NumSetting("Заливка", 0.1, 0, 0.5, 0.02));
	private final BoolSetting eyes = add(new BoolSetting("Линия глаз", true));
	private final BoolSetting look = add(new BoolSetting("Направление взгляда", true));

	public Hitboxes() {
		super("Хитбоксы", "Цвет, толщина и заливка рамок на F3+B вместо белых", Category.VISUAL, Icons.SCAN);
	}

	public boolean draw(Entity e, float pt) {
		if (!enabled) return false;
		Vec3 pos = e.getPosition(pt), eye = pos.add(0, e.getEyeHeight(), 0);
		AABB box = e.getBoundingBox().move(pos.subtract(e.position()));
		int tc = e.getTeamColor(), rgb = team.on() && tc != 0xFFFFFF ? tc : rainbow.on() ? Fx.rainbow(0) : color.rgb();
		Gizmos.cuboid(box, GizmoStyle.strokeAndFill(ARGB.opaque(rgb), width.f(), ARGB.color(Math.round(fill.f() * 255), rgb)));
		if (eyes.on() && e instanceof LivingEntity) Gizmos.cuboid(new AABB(box.minX, eye.y - 0.01, box.minZ, box.maxX, eye.y + 0.01, box.maxZ), GizmoStyle.stroke(ARGB.color(170, rgb), width.f() * 0.6f));
		if (look.on()) Gizmos.arrow(eye, eye.add(e.getViewVector(pt).scale(2)), ARGB.color(200, rgb), width.f() * 0.6f);
		return true;
	}
}
