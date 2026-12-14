package dev.utya.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;

public final class Tps {
	private static long lastGame = -1, lastTime;
	private static float value = 20;

	public static void onTime(long game) {
		long now = System.nanoTime();
		if (lastGame >= 0 && game > lastGame && game - lastGame < 200) value = value * 0.6f + Math.min(20, (game - lastGame) / ((now - lastTime) / 1e9f)) * 0.4f;
		lastGame = game;
		lastTime = now;
	}

	public static float get() {
		IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
		return server == null ? value : Math.min(20, 1000 / Math.max(server.getCurrentSmoothedTickTime(), 1));
	}
}
