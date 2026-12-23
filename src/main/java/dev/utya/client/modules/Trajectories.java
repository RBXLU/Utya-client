package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Rules;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class Trajectories extends Module {
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting glow = add(new BoolSetting("Подсветка цели", true));
	private @Nullable Entity aimed;
	private boolean landed;

	public Trajectories() {
		super("Траектория", "Куда полетит стрела, трезубец, жемчуг, снежок или зелье. Игрок, в которого попадёшь, светится. На Hypixel выключена", Category.UTIL, Icons.ROUTE);
	}

	private float[] throwing(ItemStack stack) {
		if (stack.is(Items.BOW)) return mc.player.isUsingItem() ? new float[] {BowItem.getPowerForTime(mc.player.getTicksUsingItem()) * 3, 0.05f, 0} : null;
		if (stack.is(Items.CROSSBOW)) return CrossbowItem.isCharged(stack) ? new float[] {3.15f, 0.05f, 0} : null;
		if (stack.is(Items.TRIDENT)) return mc.player.isUsingItem() ? new float[] {2.5f, 0.05f, 0} : null;
		if (stack.is(Items.ENDER_PEARL) || stack.is(Items.SNOWBALL) || stack.is(Items.EGG)) return new float[] {1.5f, 0.03f, 0};
		if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) return new float[] {0.5f, 0.05f, -20};
		if (stack.is(Items.EXPERIENCE_BOTTLE)) return new float[] {0.7f, 0.07f, -20};
		return null;
	}

	public int outline(Entity entity) {
		return entity == aimed && glow.on() && !Rules.funtime() ? color.rgb() : 0;
	}

	private boolean visible(Entity e) {
		return e instanceof Avatar && !e.isSpectator() && !e.isInvisibleTo(mc.player) && mc.player.hasLineOfSight(e);
	}

	@Override
	public void tick() {
		trace();
	}

	private List<Vec3> trace() {
		aimed = null;
		landed = false;
		if (!enabled || Rules.strict() || mc.player == null || mc.level == null) return List.of();
		float[] p = throwing(mc.player.getItemInHand(InteractionHand.MAIN_HAND));
		if (p == null) p = throwing(mc.player.getItemInHand(InteractionHand.OFF_HAND));
		if (p == null) return List.of();
		float yaw = mc.player.getYRot() * Mth.DEG_TO_RAD, pitch = mc.player.getXRot() * Mth.DEG_TO_RAD, lift = (mc.player.getXRot() + p[2]) * Mth.DEG_TO_RAD;
		Vec3 pos = mc.player.getEyePosition().add(0, -0.1, 0), vel = new Vec3(-Mth.sin(yaw) * Mth.cos(pitch), -Mth.sin(lift), Mth.cos(yaw) * Mth.cos(pitch)).normalize().scale(p[0]);
		vel = vel.add(mc.player.getDeltaMovement().x, mc.player.onGround() ? 0 : mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z);
		List<Vec3> path = new ArrayList<>(List.of(pos));
		for (int i = 0; i < 200 && !landed; i++) {
			Vec3 next = pos.add(vel);
			BlockHitResult hit = mc.level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
			landed = hit.getType() == HitResult.Type.BLOCK;
			Vec3 end = landed ? hit.getLocation() : next;
			EntityHitResult target = ProjectileUtil.getEntityHitResult(mc.level, mc.player, pos, end, new AABB(pos, end).inflate(1), this::visible, Math.clamp((i - 2) / 20f, 0, 0.3f));
			if (target != null) {
				aimed = target.getEntity();
				end = target.getLocation();
				landed = true;
			}
			for (int j = 1; i < 4 && j < 6; j++) path.add(pos.lerp(end, j / 6.0));
			path.add(pos = end);
			vel = vel.scale(0.99).add(0, -p[1], 0);
		}
		return path;
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		List<Vec3> path = trace();
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		int c = ARGB.opaque(color.rgb());
		float[] prev = null;
		Vec3 eye = mc.player.getEyePosition();
		boolean hand = mc.options.getCameraType().isFirstPerson();
		float side = mc.player.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
		for (Vec3 v : path) {
			if (hand && v != path.getFirst() && v.distanceTo(eye) < 2) continue;
			float[] s = hand && v == path.getFirst() ? new float[2] : Render2D.project(v, cx, cy);
			float k = hand ? Mth.square(Math.max(0, 1 - (float) v.distanceTo(eye) / 8)) : 0;
			s[0] += k * side * cx * 0.35f;
			s[1] += k * cy * 0.55f;
			boolean ok = Math.abs(s[0]) < cx * 3 && Math.abs(s[1]) < cy * 3;
			if (prev != null && ok) Render2D.line(g, cx + prev[0], cy + prev[1], cx + s[0], cy + s[1], 1.5f, c);
			prev = ok ? s : null;
		}
		if (landed && prev != null) Render2D.circle(g, cx + prev[0], cy + prev[1], 3.5f, c);
	}
}
