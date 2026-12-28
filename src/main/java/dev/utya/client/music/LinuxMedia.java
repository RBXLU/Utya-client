package dev.utya.client.music;

import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

final class LinuxMedia implements Media.Source {
	private static final NativeLibrary LIB = NativeLibrary.getInstance("libgio-2.0.so.0");
	private static final String PLAYER = "org.mpris.MediaPlayer2.Player";
	private final List<Pointer> held = new ArrayList<>();
	private final Pointer bus = LIB.getFunction("g_bus_get_sync").invokePointer(new Object[] {2, null, null});
	private String player = "", art = "";

	LinuxMedia() throws IOException {
		if (bus == null) throw new IOException("No session bus");
		LIB.getFunction("g_dbus_connection_set_exit_on_close").invokeVoid(new Object[] {bus, 0});
	}

	private @Nullable Pointer value(String function, Object... args) {
		Pointer p = LIB.getFunction(function).invokePointer(args);
		if (p != null) held.add(p);
		return p;
	}

	private @Nullable Pointer ask(String name, String path, String type, String method, String... args) {
		Pointer[] list = new Pointer[args.length];
		for (int i = 0; i < args.length; i++) list[i] = LIB.getFunction("g_variant_new_string").invokePointer(new Object[] {args[i]});
		Pointer tuple = args.length == 0 ? null : LIB.getFunction("g_variant_new_tuple").invokePointer(new Object[] {list, (long) args.length});
		Pointer reply = value("g_dbus_connection_call_sync", bus, name, path, type, method, tuple, null, 0, 1000, null, null);
		return reply == null || LIB.getFunction("g_variant_n_children").invokeLong(new Object[] {reply}) == 0 ? null : value("g_variant_get_child_value", reply, 0L);
	}

	private String text(@Nullable Pointer value) {
		if (value == null) return "";
		String type = LIB.getFunction("g_variant_get_type_string").invokePointer(new Object[] {value}).getString(0);
		if (type.equals("as")) return LIB.getFunction("g_variant_n_children").invokeLong(new Object[] {value}) == 0 ? "" : text(value("g_variant_get_child_value", value, 0L));
		if (type.equals("s")) return LIB.getFunction("g_variant_get_string").invokePointer(new Object[] {value, null}).getString(0, "UTF-8");
		Pointer printed = LIB.getFunction("g_variant_print").invokePointer(new Object[] {value, 0});
		String out = printed.getString(0, "UTF-8");
		LIB.getFunction("g_free").invokeVoid(new Object[] {printed});
		return out;
	}

	private String text(@Nullable Pointer map, String key) {
		return map == null ? "" : text(value("g_variant_lookup_value", map, key, null));
	}

	private static long millis(String micros) {
		String digits = micros.replaceAll("\\..*|[^0-9]", "");
		return digits.isEmpty() ? 0 : Long.parseLong(digits) / 1000;
	}

	@Override
	public Media.@Nullable Track read() {
		Media.Track best = null;
		String last = player;
		try {
			Pointer names = ask("org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus", "ListNames");
			long count = names == null ? 0 : LIB.getFunction("g_variant_n_children").invokeLong(new Object[] {names});
			for (long i = 0; i < count; i++) {
				String name = text(value("g_variant_get_child_value", names, i));
				if (!name.startsWith("org.mpris.MediaPlayer2.")) continue;
				Pointer all = ask(name, "/org/mpris/MediaPlayer2", "org.freedesktop.DBus.Properties", "GetAll", PLAYER), song = all == null ? null : value("g_variant_lookup_value", all, "Metadata", null);
				String title = text(song, "xesam:title");
				boolean playing = text(all, "PlaybackStatus").equals("Playing");
				if (title.isBlank() || best != null && (best.playing() || !playing && !name.equals(last))) continue;
				best = new Media.Track(title, text(song, "xesam:artist"), playing, millis(text(song, "mpris:length")), millis(text(all, "Position")), System.currentTimeMillis(), null);
				player = name;
				art = text(song, "mpris:artUrl");
			}
		} finally {
			held.forEach(p -> LIB.getFunction("g_variant_unref").invokeVoid(new Object[] {p}));
			held.clear();
		}
		return best;
	}

	@Override
	public byte @Nullable [] cover() {
		if (!art.matches("(file|https?):.*")) return null;
		try {
			URLConnection c = URI.create(art).toURL().openConnection();
			c.setConnectTimeout(3000);
			c.setReadTimeout(3000);
			try (InputStream in = c.getInputStream()) {
				return in.readNBytes(1 << 23);
			}
		} catch (IOException | IllegalArgumentException e) {
			return null;
		}
	}

	@Override
	public void press(Media.Button button) {
		ask(player, "/org/mpris/MediaPlayer2", PLAYER, switch (button) {
			case PREVIOUS -> "Previous";
			case TOGGLE -> "PlayPause";
			case NEXT -> "Next";
		});
	}
}
