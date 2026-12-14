package dev.utya.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

public final class Online {
	private static final URI URL = URI.create(System.getProperty("utya.online", "https://utya.hypede.xyz/sync"));
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
	private static volatile Map<UUID, String> users = Map.of();
	private static volatile boolean busy;
	private static long next;

	public static void tick(Minecraft mc) {
		ClientPacketListener net = mc.getConnection();
		if (!Modules.BADGE.enabled || net == null || mc.player == null) {
			users = Map.of();
			next = System.currentTimeMillis() + 3000;
			return;
		}
		if (busy || System.currentTimeMillis() < next) return;
		next = System.currentTimeMillis() + 30000;
		busy = true;
		JsonObject body = new JsonObject();
		JsonArray query = new JsonArray();
		net.getOnlinePlayerIds().stream().limit(500).forEach(id -> query.add(id.toString()));
		body.addProperty("id", mc.player.getUUID().toString());
		body.addProperty("c", Modules.COSMETICS.code());
		body.add("q", query);
		HttpRequest request = HttpRequest.newBuilder(URL).timeout(Duration.ofSeconds(10)).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
		HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenAccept(r -> {
			if (r.statusCode() != 200) return;
			Map<UUID, String> map = new HashMap<>();
			JsonParser.parseString(r.body()).getAsJsonObject().entrySet().forEach(e -> map.put(UUID.fromString(e.getKey()), e.getValue().getAsString()));
			users = map;
		}).whenComplete((r, e) -> busy = false);
	}

	public static boolean user(UUID id) {
		return users.containsKey(id);
	}

	public static String cosmetic(UUID id) {
		return users.getOrDefault(id, "");
	}
}
