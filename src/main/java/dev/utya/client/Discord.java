package dev.utya.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.utya.client.util.Lang;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

public final class Discord {
	private static final String APP = System.getProperty("utya.discord", ""), SITE = "https://utya.hypede.xyz";
	private static final String ICON = "https://raw.githubusercontent.com/RBXLU/Utya-client/main/src/main/resources/assets/utya/textures/gui/utya_cool.png";
	private static final long START = System.currentTimeMillis();
	private static volatile @Nullable JsonObject activity;
	private static String problem = "";
	private static int ticks;

	public static void start() {
		if (!APP.isEmpty()) Thread.ofPlatform().daemon().name("Utya Discord").start(Discord::run);
	}

	public static void tick(Minecraft mc) {
		if (!Modules.DISCORD.enabled) activity = null;
		else if (ticks++ % 20 == 0) activity = describe(mc);
	}

	private static JsonObject describe(Minecraft mc) {
		ServerData server = mc.getCurrentServer();
		String place = mc.level == null ? "В главном меню" : mc.hasSingleplayerServer() ? "Одиночный мир" : "На сервере";
		boolean mode = mc.level != null && Profiles.active != Profiles.Mode.NORMAL;
		JsonObject root = new JsonObject(), time = new JsonObject(), assets = new JsonObject(), button = new JsonObject();
		JsonArray buttons = new JsonArray();
		root.addProperty("details", mc.level != null && server != null && Modules.DISCORD.server.on() ? server.ip : Lang.tr(place));
		root.addProperty("state", mode ? Lang.tr(Profiles.active.title) : "Minecraft " + SharedConstants.getCurrentVersion().name());
		time.addProperty("start", START);
		assets.addProperty("large_image", ICON);
		assets.addProperty("large_text", "Utya Client");
		button.addProperty("label", Lang.tr("Скачать мод"));
		button.addProperty("url", SITE);
		buttons.add(button);
		root.add("timestamps", time);
		root.add("assets", assets);
		root.add("buttons", buttons);
		return root;
	}

	private static void run() {
		while (true) {
			for (String folder : folders()) for (int i = 0; i < 10 && activity != null; i++) {
				try {
					connect(folder + "discord-ipc-" + i);
				} catch (IOException ignored) {
				}
			}
			pause();
		}
	}

	private static List<String> folders() {
		if (Util.getPlatform() == Util.OS.WINDOWS) return List.of("\\\\.\\pipe\\");
		String root = Stream.of("XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP").map(System::getenv).filter(Objects::nonNull).findFirst().orElse("/tmp");
		return List.of(root + "/", root + "/app/com.discordapp.Discord/", root + "/snap.discord/");
	}

	private static void connect(String path) throws IOException {
		if (Util.getPlatform() == Util.OS.WINDOWS) {
			try (RandomAccessFile pipe = new RandomAccessFile(path, "rw")) {
				talk(pipe, pipe);
			}
			return;
		}
		try (SocketChannel socket = SocketChannel.open(UnixDomainSocketAddress.of(path))) {
			talk(new DataInputStream(Channels.newInputStream(socket)), new DataOutputStream(Channels.newOutputStream(socket)));
		}
	}

	private static void talk(DataInput in, DataOutput out) throws IOException {
		JsonObject hello = new JsonObject();
		hello.addProperty("v", 1);
		hello.addProperty("client_id", APP);
		send(in, out, 0, hello);
		for (JsonObject now; (now = activity) != null; pause()) {
			JsonObject root = new JsonObject(), args = new JsonObject();
			args.addProperty("pid", ProcessHandle.current().pid());
			args.add("activity", now);
			root.addProperty("cmd", "SET_ACTIVITY");
			root.add("args", args);
			root.addProperty("nonce", UUID.randomUUID().toString());
			send(in, out, 1, root);
		}
	}

	private static void send(DataInput in, DataOutput out, int code, JsonObject json) throws IOException {
		write(out, code, json.toString().getBytes(StandardCharsets.UTF_8));
		while (true) {
			int reply = Integer.reverseBytes(in.readInt());
			byte[] body = new byte[Integer.reverseBytes(in.readInt())];
			in.readFully(body);
			String text = new String(body, StandardCharsets.UTF_8);
			if ((reply == 2 || text.contains("\"evt\":\"ERROR\"")) && !text.equals(problem)) UtyaClient.LOG.warn("Discord: {}", problem = text);
			if (reply == 2) throw new IOException(text);
			if (reply != 3) return;
			write(out, 4, body);
		}
	}

	private static void write(DataOutput out, int code, byte[] body) throws IOException {
		out.write(ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN).putInt(code).putInt(body.length).put(body).array());
	}

	private static void pause() {
		try {
			Thread.sleep(10_000);
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}
}
