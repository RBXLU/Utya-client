package dev.utya.client;

import com.google.common.hash.Hashing;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import dev.utya.client.gui.ClickGui;
import dev.utya.client.music.Media;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

public final class Hub {
	private static final URI URL = URI.create(System.getProperty("utya.hub", "wss://utya.hypede.xyz/hub"));
	private static final Path KEY = Path.of(System.getProperty("user.home"), ".utya-client");
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	private static final Minecraft mc = Minecraft.getInstance();
	private static final Gson GSON = new Gson();
	private static final Map<String, Song> SONGS = new HashMap<>();
	private static final Map<String, Long> SEEN = new HashMap<>();
	public static final List<Message> CHAT = new ArrayList<>();
	public static List<Invite> invites = List.of();
	public static List<Room> rooms = List.of();
	public static @Nullable Team team;
	public static boolean online;
	public static int taken = -1, session;
	private static @Nullable WebSocket socket;
	private static CompletableFuture<?> sending = CompletableFuture.completedFuture(null);
	private static boolean busy;
	private static String name = "";
	private static long next, pause = 3000, heard, pinged, asked;

	public record Team(int id, String name, boolean open, List<Member> members, List<String> invited, List<Mark> marks) {
		public boolean mine() {
			return members.stream().anyMatch(m -> m.owner && m.n.equals(Hub.name));
		}
	}

	public record Member(String n, boolean on, boolean owner) {}

	public record Mark(int id, String name, String author, int kind, int x, int y, int z, String world, String dim) {}

	public record Invite(int id, String name, String owner) {}

	public record Room(int id, String name, int n, int on) {}

	public record Message(String n, String m, long at) {}

	public record Song(long v, String title, String artist, int @Nullable [] cover, long length, long start) {}

	public static String name() {
		return name;
	}

	public static void tick() {
		long now = System.currentTimeMillis();
		boolean wanted = Modules.SQUAD.enabled || Modules.MUSIC.enabled || Modules.PLAYER.shares();
		if (socket == null) {
			if (wanted && !busy && now > next && (mc.level != null || mc.gui.screen() instanceof ClickGui)) connect();
		} else if (!wanted || now - heard > 75_000 || !name.equals(mc.getUser().getName())) {
			socket.abort();
			closed(0);
		} else if (now - pinged > 30_000) {
			pinged = now;
			text("ping");
		} else if (online && now - asked > 4000) askSongs(now);
	}

	private static void connect() {
		busy = true;
		name = mc.getUser().getName();
		HTTP.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10)).buildAsync(URL, new Listener()).whenComplete((ws, e) -> mc.execute(() -> {
			busy = false;
			if (ws == null) closed(0);
			else try {
				heard = pinged = System.currentTimeMillis();
				socket = ws;
				send("hello", "name", name, "key", key());
			} catch (IOException problem) {
				UtyaClient.LOG.warn("Не удалось сохранить ключ для команд", problem);
				ws.abort();
				closed(0);
			}
		}));
	}

	private static String key() throws IOException {
		if (!Files.exists(KEY) || Files.size(KEY) < 32) {
			byte[] key = new byte[32];
			new SecureRandom().nextBytes(key);
			Files.writeString(KEY, HexFormat.of().formatHex(key));
		}
		return Files.readString(KEY).strip();
	}

	private static void closed(int code) {
		socket = null;
		online = false;
		sending = CompletableFuture.completedFuture(null);
		pause = code == 4000 ? 300_000 : Math.min(pause * 2, 120_000);
		next = System.currentTimeMillis() + pause;
	}

	public static void send(String type, Object... pairs) {
		JsonObject o = new JsonObject();
		o.addProperty("t", type);
		for (int i = 0; i < pairs.length; i += 2) o.add((String) pairs[i], GSON.toJsonTree(pairs[i + 1]));
		text(o.toString());
	}

	private static void text(String text) {
		WebSocket ws = socket;
		if (ws != null) sending = sending.thenCompose(x -> ws.sendText(new String(text.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8), true)).handle((x, e) -> null);
	}

	private static void prove(String id) {
		CompletableFuture.supplyAsync(() -> {
			try {
				mc.services().sessionService().joinServer(mc.getUser().getProfileId(), mc.getUser().getAccessToken(), Hashing.sha1().hashString("utya" + id, StandardCharsets.UTF_8).toString());
				return true;
			} catch (Exception e) {
				return false;
			}
		}).thenAccept(ok -> mc.execute(() -> send("proof", "ok", ok)));
	}

	private static <T> List<T> list(JsonObject m, Class<T> type) {
		return GSON.fromJson(m.get("list"), TypeToken.getParameterized(List.class, type).getType());
	}

	private static void receive(JsonObject m) {
		switch (m.get("t").getAsString()) {
			case "prove" -> prove(m.get("id").getAsString());
			case "taken" -> taken = m.get("days").getAsInt();
			case "me" -> {
				online = true;
				taken = -1;
				pause = 3000;
				session++;
				team = null;
				CHAT.clear();
				SONGS.clear();
			}
			case "invites" -> {
				List<Invite> old = invites;
				invites = list(m, Invite.class);
				invites.stream().filter(i -> !old.contains(i)).forEach(i -> Toasts.push(Utya.LIKE, Lang.tr("%s зовёт в команду").formatted(i.owner), Lang.tr("«%s». Ответить можно в меню, в разделе «Команда»").formatted(i.name)));
			}
			case "team" -> {
				Team old = team;
				team = GSON.fromJson(m.get("team"), Team.class);
				Modules.SQUAD.changed(old, team);
			}
			case "chat" -> {
				CHAT.clear();
				CHAT.addAll(list(m, Message.class));
			}
			case "say" -> {
				Message message = GSON.fromJson(m, Message.class);
				CHAT.add(message);
				if (CHAT.size() > 100) CHAT.removeFirst();
				Modules.SQUAD.message(message);
			}
			case "list" -> rooms = list(m, Room.class);
			case "songs" -> m.getAsJsonObject("songs").entrySet().forEach(e -> SONGS.put(e.getKey(), song(e.getValue())));
			case "err" -> Modules.SQUAD.problem(m.get("e").getAsString());
			default -> {
			}
		}
	}

	private static @Nullable Song song(JsonElement json) {
		if (json.isJsonNull()) return null;
		JsonObject o = json.getAsJsonObject();
		return new Song(o.get("v").getAsLong(), o.get("title").getAsString(), o.get("artist").getAsString(), Media.Cover.pixels(o.get("art").getAsString()), o.get("length").getAsLong(), System.currentTimeMillis() - o.get("position").getAsLong());
	}

	public static @Nullable Song song(String name) {
		SEEN.put(name, System.currentTimeMillis());
		return SONGS.get(name);
	}

	private static void askSongs(long now) {
		SEEN.values().removeIf(at -> now - at > 30_000);
		SONGS.keySet().retainAll(SEEN.keySet());
		List<String> names = new ArrayList<>(SEEN.keySet());
		if (names.isEmpty() || now - asked < 10_000 && SONGS.keySet().containsAll(names)) return;
		asked = now;
		Collections.shuffle(names);
		names.sort(Comparator.comparing(SONGS::containsKey));
		Map<String, Long> query = new HashMap<>();
		for (String n : names.subList(0, Math.min(names.size(), 40))) {
			SONGS.putIfAbsent(n, null);
			query.put(n, SONGS.get(n) == null ? 0 : SONGS.get(n).v);
		}
		send("songs", "q", query);
	}

	private static final class Listener implements WebSocket.Listener {
		private final StringBuilder buffer = new StringBuilder();

		@Override
		public @Nullable CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
			buffer.append(data);
			ws.request(1);
			if (!last) return null;
			String text = buffer.toString();
			buffer.setLength(0);
			mc.execute(() -> {
				heard = System.currentTimeMillis();
				if (ws == socket && text.startsWith("{")) try {
					receive(JsonParser.parseString(text).getAsJsonObject());
				} catch (RuntimeException e) {
					UtyaClient.LOG.warn("Непонятный ответ сервера команд", e);
				}
			});
			return null;
		}

		@Override
		public @Nullable CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
			mc.execute(() -> {
				if (ws == socket) closed(code);
			});
			return null;
		}

		@Override
		public void onError(WebSocket ws, Throwable error) {
			onClose(ws, 0, "");
		}
	}
}
