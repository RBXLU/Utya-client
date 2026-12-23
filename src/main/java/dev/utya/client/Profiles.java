package dev.utya.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.utya.client.module.Module;
import dev.utya.client.module.Widget;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;

import static dev.utya.client.Modules.*;

public final class Profiles {
	private static final Pattern PVP = Pattern.compile("duel|sky ?wars|bridge|pvp|пвп|uhc|the pit|sumo|boxing|egg ?wars|дуэл|скай ?варс", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
	private static final String CODE = "utya:";
	private static final int STABLE = 40;
	private static final Map<Mode, JsonObject> STATES = new EnumMap<>(Mode.class);
	public static Mode active = Mode.NORMAL;
	public static boolean auto = true;
	private static @Nullable Mode detected, candidate;
	private static int stable;

	public enum Mode {
		NORMAL("Обычный", "Выживание, лобби и всё остальное", Icons.HOUSE),
		BEDWARS("Bed Wars", "Острова, кровати и ресурсы", Icons.BED),
		PVP("PvP", "Дуэли, SkyWars, The Bridge и другие бои", Icons.SWORDS),
		CREATIVE("Креатив", "Минимум HUD, яркость и компас", Icons.BOX);

		public final String title, hint;
		public final char icon;

		Mode(String title, String hint, char icon) {
			this.title = title;
			this.hint = hint;
			this.icon = icon;
		}
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			detected = candidate = null;
			return;
		}
		Mode now = detect(mc);
		stable = now == candidate ? stable + 1 : 0;
		candidate = now;
		if (stable < STABLE || now == detected) return;
		detected = now;
		if (auto && now != active) {
			select(now);
			Toasts.push(Utya.COOL, Lang.tr("Профиль: %s").formatted(Lang.tr(now.title)), now.hint);
		}
	}

	public static void select(Mode mode) {
		if (mode == active) return;
		STATES.put(active, snapshot());
		active = mode;
		JsonObject state = STATES.get(mode);
		if (state == null) preset(mode);
		else apply(state);
		Config.save();
	}

	private static Mode detect(Minecraft mc) {
		if (mc.player.isCreative()) return Mode.CREATIVE;
		Scoreboard board = mc.level.getScoreboard();
		Objective sidebar = board.getDisplayObjective(DisplaySlot.SIDEBAR);
		String title = sidebar == null ? "" : sidebar.getDisplayName().getString();
		if (PVP.matcher(title).find()) return Mode.PVP;
		if (ISLANDS.inBedWars()) return Mode.BEDWARS;
		if (sidebar != null && board.listPlayerScores(sidebar).stream().anyMatch(e -> PVP.matcher(PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()), e.ownerName()).getString()).find())) return Mode.PVP;
		return Mode.NORMAL;
	}

	public static String export() {
		JsonObject root = new JsonObject(), settings = new JsonObject();
		root.addProperty("mode", active.name());
		root.add("state", snapshot());
		ALL.stream().filter(m -> m != PHRASES).forEach(m -> settings.add(m.id, m.settingsJson()));
		root.add("settings", settings);
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (OutputStream out = new DeflaterOutputStream(bytes)) {
			out.write(root.toString().getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		return CODE + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
	}

	public static boolean importCode(String code) {
		code = code.strip();
		if (!code.startsWith(CODE)) return false;
		try (InflaterInputStream in = new InflaterInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(code.substring(CODE.length()))))) {
			JsonObject root = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
			JsonObject settings = root.getAsJsonObject("settings"), state = root.getAsJsonObject("state");
			select(Mode.valueOf(root.get("mode").getAsString()));
			ALL.stream().filter(m -> m != PHRASES && settings.has(m.id)).forEach(m -> m.loadSettings(settings.getAsJsonObject(m.id)));
			apply(state);
			Config.save();
			return true;
		} catch (IOException | RuntimeException e) {
			return false;
		}
	}

	private static void preset(Mode mode) {
		switch (mode) {
			case NORMAL -> {
				set(false, ISLANDS, TEAM, BEDS, RESOURCES, KEYS);
				set(true, ARMOR, EFFECTS, COMPASS, DEATH);
			}
			case BEDWARS -> {
				set(false, COMPASS, DEATH);
				set(true, ISLANDS, BEDS, RESOURCES, TARGET, KEYS, ARMOR, LOW_FIRE);
			}
			case PVP -> {
				set(false, ISLANDS, TEAM, BEDS, RESOURCES, COMPASS, DEATH);
				set(true, TARGET, KEYS, ARMOR, EFFECTS, HITMARKER, LOW_FIRE);
			}
			case CREATIVE -> {
				set(false, ISLANDS, TEAM, BEDS, RESOURCES, KEYS, TARGET, ARMOR, DEATH);
				set(true, COMPASS, FULLBRIGHT);
			}
		}
		if (ISLAND.enabled && COMPASS.y.get() < 0.09) COMPASS.y.set(0.09);
	}

	static void set(boolean on, Module... modules) {
		for (Module m : modules) m.enabled = on;
	}

	private static JsonObject snapshot() {
		JsonObject o = new JsonObject();
		for (Module m : ALL) {
			o.addProperty(m.id, m.enabled);
			if (m instanceof Widget w) {
				o.addProperty(m.id + "#x", w.x.get());
				o.addProperty(m.id + "#y", w.y.get());
				o.addProperty(m.id + "#size", w.size.get());
			}
		}
		return o;
	}

	private static void apply(JsonObject o) {
		for (Module m : ALL) {
			if (o.has(m.id)) m.enabled = o.get(m.id).getAsBoolean();
			if (m instanceof Widget w && o.has(m.id + "#x")) {
				w.x.set(o.get(m.id + "#x").getAsDouble());
				w.y.set(o.get(m.id + "#y").getAsDouble());
				w.size.set(o.get(m.id + "#size").getAsDouble());
			}
		}
		if (TARGET.x.get() == 0.5 && TARGET.y.get() == 0.66) TARGET.x.set(0.92);
	}

	static JsonObject save() {
		STATES.put(active, snapshot());
		JsonObject root = new JsonObject(), states = new JsonObject();
		root.addProperty("active", active.name());
		root.addProperty("auto", auto);
		STATES.forEach((mode, state) -> states.add(mode.name(), state));
		root.add("states", states);
		return root;
	}

	static void load(@Nullable JsonElement element) {
		STATES.clear();
		if (element == null) {
			preset(active);
			return;
		}
		JsonObject root = element.getAsJsonObject();
		active = Mode.valueOf(root.get("active").getAsString());
		auto = root.get("auto").getAsBoolean();
		root.getAsJsonObject("states").entrySet().forEach(e -> STATES.put(Mode.valueOf(e.getKey()), e.getValue().getAsJsonObject()));
	}
}
