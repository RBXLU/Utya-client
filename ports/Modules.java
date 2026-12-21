package dev.utya.client;

import com.google.gson.*;
import dev.utya.client.module.Module;
import dev.utya.client.modules.*;
import dev.utya.client.util.Theme;
import dev.utya.client.widgets.*;
import java.nio.file.*;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;

public final class Modules {
	public static final EffectsWidget EFFECTS = new EffectsWidget();
	public static final IslandWidget ISLAND = new IslandWidget();
	public static final LastLifeWidget LAST_LIFE = new LastLifeWidget();
	public static final Crosshair CROSSHAIR = new Crosshair();
	public static final Focus FOCUS = new Focus();
	public static final Companion COMPANION = new Companion();
	public static final ToggleSounds TOGGLE_SOUNDS = new ToggleSounds();
	public static final HitSound SOUND = new HitSound();
	public static final Hitmarker HIT = new Hitmarker();
	public static final ResourcesWidget RESOURCES = new ResourcesWidget();
	public static final BankWidget BANK = new BankWidget();
	public static final BedMode ISLANDS = new BedMode();
	public static final AdaptiveEffects ADAPTIVE = new AdaptiveEffects();
	public static final Aura AURA = new Aura();
	public static final Trails TRAILS = new Trails();
	public static final JumpCircles JUMP = new JumpCircles();
	public static final DuckParade PARADE = new DuckParade();
	public static final HitParticles PARTICLES = new HitParticles();
	public static final KillEffect KILL = new KillEffect();
	public static final List<Module> ALL = List.of(COMPANION, CROSSHAIR, ISLAND, AURA, TRAILS, JUMP, PARADE,
		new Ambient(), PARTICLES, KILL, ADAPTIVE, new FrameWidget(), SOUND, HIT, FOCUS, TOGGLE_SOUNDS,
		new HealthPulse(), new InfoWidget(), new KeysWidget(), RESOURCES, BANK, LAST_LIFE, EFFECTS, new DeathPoint(),
		new TimerWidget(), new ArmorWidget(), new CompassWidget(), new InventoryWidget(), new TargetWidget(),
		new ModuleListWidget(), new ItemWear(), new BlockAlert(), new LowArmor(), new BagAlert());
	private static final Path config = FabricLoader.getInstance().getConfigDir().resolve("utya-preview.json");
	public static int theme;

	public static class BedMode {
		public boolean inBedWars() {
			var level = Minecraft.getInstance().level;
			if (level == null)
				return false;
			var sidebar = level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
			return sidebar != null
				&& sidebar.getDisplayName().getString().matches("(?iu).*(bed[ _-]*wars|бед[ _-]*варс).*");
		}
	}

	public static void load() {
		SOUND.enabled = HIT.enabled = TOGGLE_SOUNDS.enabled = true;
		for (Module m : ALL)
			if (m instanceof InfoWidget || m instanceof KeysWidget)
				m.enabled = true;
		if (!Files.exists(config))
			return;
		try {
			JsonObject root = JsonParser.parseString(Files.readString(config)).getAsJsonObject();
			theme = Math.floorMod(root.get("theme").getAsInt(), Theme.COLORS.length);
			Theme.accent(Theme.COLORS[theme], true);
			for (Module m : ALL)
				if (root.has(m.id)) {
					var data = root.getAsJsonObject(m.id);
					m.enabled = data.get("enabled").getAsBoolean();
					m.loadSettings(data.getAsJsonObject("settings"));
				}
		} catch (Exception e) {
			UtyaClient.LOG.warn("Utya config", e);
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();
		root.addProperty("theme", theme);
		for (Module m : ALL) {
			JsonObject data = new JsonObject();
			data.addProperty("enabled", m.enabled);
			data.add("settings", m.settingsJson());
			root.add(m.id, data);
		}
		try {
			var temp = Files.createTempFile(config.getParent(), "utya", ".tmp");
			Files.writeString(temp, root.toString());
			Files.move(temp, config, StandardCopyOption.REPLACE_EXISTING);
		} catch (Exception e) {
			UtyaClient.LOG.warn("Utya config", e);
		}
	}
}
