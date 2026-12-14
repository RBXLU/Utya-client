package dev.utya.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class Target {
	private static final long KEEP = 12_000, GONE = 2500;
	private static @Nullable Avatar player;
	private static long last;

	public static void interact(@Nullable Entity entity) {
		if (!(entity instanceof Avatar p) || p == Minecraft.getInstance().player) return;
		player = p;
		last = System.currentTimeMillis();
	}

	public static void damage(@Nullable Entity victim, @Nullable Entity cause) {
		Player me = Minecraft.getInstance().player;
		if (me != null && victim == me) interact(cause);
		else if (me != null && cause == me) interact(victim);
	}

	public static void tick(Minecraft mc) {
		if (player == null) return;
		if (player.level() != mc.level || System.currentTimeMillis() - last > KEEP) player = null;
		else if (player.isRemoved() || player.isDeadOrDying()) last = Math.min(last, System.currentTimeMillis() - KEEP + GONE);
		else if (mc.crosshairPickEntity == player) last = System.currentTimeMillis();
	}

	public static boolean fresh() {
		return System.currentTimeMillis() - last < 4000;
	}

	public static @Nullable Avatar get() {
		return player;
	}

	public static float distance() {
		Player me = Minecraft.getInstance().player;
		return player == null || me == null ? 0 : me.distanceTo(player);
	}
}
