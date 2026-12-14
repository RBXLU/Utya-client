package dev.utya.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class Target {
	private static final long KEEP = 12_000, GONE = 2500;
	private static final Slot PLAYER = new Slot(), FIGHT = new Slot();

	public static void interact(@Nullable Entity entity) {
		if (entity instanceof Avatar p && p != Minecraft.getInstance().player) PLAYER.set(p);
	}

	public static void attack(@Nullable Entity entity) {
		if (!(entity instanceof LivingEntity e) || e == Minecraft.getInstance().player) return;
		FIGHT.set(e);
		interact(e);
	}

	public static void damage(@Nullable Entity victim, @Nullable Entity cause) {
		Player me = Minecraft.getInstance().player;
		if (me != null && victim == me) attack(cause);
		else if (me != null && cause == me) attack(victim);
	}

	public static void tick(Minecraft mc) {
		PLAYER.tick(mc);
		FIGHT.tick(mc);
	}

	public static boolean fresh() {
		return System.currentTimeMillis() - FIGHT.at < 4000;
	}

	public static @Nullable Avatar get() {
		return (Avatar) PLAYER.entity;
	}

	public static @Nullable LivingEntity fight() {
		return FIGHT.entity;
	}

	public static float distance() {
		Player me = Minecraft.getInstance().player;
		return PLAYER.entity == null || me == null ? 0 : me.distanceTo(PLAYER.entity);
	}

	private static final class Slot {
		private @Nullable LivingEntity entity;
		private long at;

		private void set(LivingEntity e) {
			entity = e;
			at = System.currentTimeMillis();
		}

		private void tick(Minecraft mc) {
			if (entity == null) return;
			if (entity.level() != mc.level || System.currentTimeMillis() - at > KEEP) entity = null;
			else if (entity.isRemoved() || entity.isDeadOrDying()) at = Math.min(at, System.currentTimeMillis() - KEEP + GONE);
			else if (mc.crosshairPickEntity == entity) at = System.currentTimeMillis();
		}
	}
}
