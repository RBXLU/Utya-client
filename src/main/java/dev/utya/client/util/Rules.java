package dev.utya.client.util;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class Rules {
	public static boolean strict() {
		ServerData server = Minecraft.getInstance().getCurrentServer();
		return server != null && server.ip.toLowerCase(Locale.ROOT).contains("hypixel");
	}
}
