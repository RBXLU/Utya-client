package dev.utya.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.utya.client.module.Module;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("utya.json");

	public static void load() {
		if (!Files.exists(FILE)) {
			Profiles.load(null);
			return;
		}
		try {
			JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
			if (!root.has(Modules.HAND.id) && root.has(Modules.HIT_ANIMATION.id)) {
				JsonObject hand = root.getAsJsonObject(Modules.HIT_ANIMATION.id).deepCopy();
				hand.addProperty("key", -1);
				root.add(Modules.HAND.id, hand);
			}
			for (Module m : Modules.ALL) {
				if (!root.has(m.id)) continue;
				JsonObject o = root.getAsJsonObject(m.id);
				m.enabled = o.get("enabled").getAsBoolean();
				m.key = o.get("key").getAsInt();
				m.loadSettings(o.getAsJsonObject("settings"));
			}
			Profiles.load(root.get("profiles"));
		} catch (IOException | RuntimeException e) {
			UtyaClient.LOG.warn("Не удалось прочитать конфиг", e);
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();
		for (Module m : Modules.ALL) {
			JsonObject o = new JsonObject();
			o.addProperty("enabled", m.enabled);
			o.addProperty("key", m.key);
			o.add("settings", m.settingsJson());
			root.add(m.id, o);
		}
		root.add("profiles", Profiles.save());
		try {
			Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(root));
		} catch (IOException e) {
			UtyaClient.LOG.warn("Не удалось сохранить конфиг", e);
		}
	}
}
