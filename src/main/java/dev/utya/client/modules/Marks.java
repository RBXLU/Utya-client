package dev.utya.client.modules;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class Marks extends Module {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("utya-marks.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	public static KeyMapping key;
	private final BoolSetting distance = add(new BoolSetting("Расстояние", true));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.6, 1.6, 0.05));
	private Map<String, List<Mark>> all = new HashMap<>();

	public record Mark(String name, int x, int y, int z, String dimension, int color) {
		Vec3 top() {
			return new Vec3(x + 0.5, y + 1.2, z + 0.5);
		}
	}

	public Marks() {
		super("Метки", "Свои точки в мире с названием и расстоянием. B ставит метку, /mark управляет ими", Category.WORLD, Icons.FLAG);
		enabled = true;
		try {
			if (Files.exists(FILE)) all = GSON.fromJson(Files.readString(FILE), new TypeToken<Map<String, List<Mark>>>() {}.getType());
		} catch (Exception ignored) {
		}
	}

	private void save() {
		try {
			Files.writeString(FILE, GSON.toJson(all));
		} catch (Exception ignored) {
		}
	}

	private String world() {
		IntegratedServer local = mc.getSingleplayerServer();
		ServerData server = mc.getCurrentServer();
		return local != null ? "local:" + local.getWorldData().getLevelName() : server != null ? server.ip : "unknown";
	}

	private String dimension() {
		return mc.level.dimension().identifier().toString();
	}

	private List<Mark> marks() {
		return all.computeIfAbsent(world(), k -> new ArrayList<>());
	}

	private List<Mark> here() {
		return marks().stream().filter(m -> m.dimension.equals(dimension())).toList();
	}

	private int place(@Nullable String name) {
		if (mc.player == null) return 0;
		List<Mark> list = marks();
		BlockPos p = mc.player.blockPosition();
		String n = name == null ? Lang.tr("Метка %d").formatted(list.size() + 1) : name.strip();
		list.removeIf(m -> m.name.equalsIgnoreCase(n));
		list.add(new Mark(n, p.getX(), p.getY(), p.getZ(), dimension(), Theme.COLORS[list.size() % Theme.COLORS.length]));
		save();
		Toasts.push(Utya.LIKE, "Метка поставлена", n + " · " + p.getX() + " " + p.getY() + " " + p.getZ());
		return 1;
	}

	private int delete(@Nullable String name) {
		if (mc.player == null) return 0;
		Mark target = name == null
			? here().stream().min(Comparator.comparingDouble(m -> mc.player.distanceToSqr(m.top()))).orElse(null)
			: marks().stream().filter(m -> m.name.equalsIgnoreCase(name.strip())).findFirst().orElse(null);
		if (target == null) {
			Toasts.push(Utya.CRY, "Метка не найдена", name == null ? "" : name);
			return 0;
		}
		marks().remove(target);
		save();
		Toasts.push(Utya.WOW, "Метка удалена", target.name);
		return 1;
	}

	public LiteralArgumentBuilder<FabricClientCommandSource> command() {
		return literal("mark")
			.then(literal("add").executes(c -> place(null)).then(argument("name", StringArgumentType.greedyString()).executes(c -> place(StringArgumentType.getString(c, "name")))))
			.then(literal("remove").executes(c -> delete(null)).then(argument("name", StringArgumentType.greedyString()).suggests((c, b) -> {
				marks().stream().map(Mark::name).filter(n -> n.toLowerCase().startsWith(b.getRemainingLowerCase())).forEach(b::suggest);
				return b.buildFuture();
			}).executes(c -> delete(StringArgumentType.getString(c, "name")))))
			.then(literal("clear").executes(c -> {
				marks().clear();
				save();
				Toasts.push(Utya.WOW, "Метки удалены", world());
				return 1;
			}))
			.then(literal("list").executes(c -> {
				if (marks().isEmpty()) c.getSource().sendFeedback(Component.literal(Lang.tr("Меток пока нет")));
				for (Mark m : marks()) c.getSource().sendFeedback(Component.literal(m.name + " · " + m.x + " " + m.y + " " + m.z + " · " + m.dimension).withColor(m.color & 0xFFFFFF));
				return 1;
			}));
	}

	@Override
	public void tick() {
		while (key.consumeClick()) if (enabled && mc.gui.screen() == null) place(null);
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		if (!enabled || mc.player == null || mc.level == null) return;
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f, s = size.f();
		List<Mark> list = new ArrayList<>(here());
		list.sort(Comparator.comparingDouble(m -> -mc.player.distanceToSqr(m.top())));
		for (Mark m : list) {
			float[] d = Render2D.project(m.top(), cx, cy);
			float k = Math.min(1, Math.min((cx - 40) / Math.max(Math.abs(d[0]), 1e-3f), (d[1] > 0 ? cy - 64 : cy - 30) / Math.max(Math.abs(d[1]), 1e-3f)));
			String text = distance.on() ? m.name + " · " + Lang.tr("%d м").formatted((int) Math.sqrt(mc.player.distanceToSqr(m.top()))) : m.name;
			float w = Font2D.MEDIUM.width(text, 7) + 24, h = 15;
			g.pose().pushMatrix();
			g.pose().translate(cx + d[0] * k, cy + d[1] * k);
			g.pose().scale(s, s);
			Render2D.shadow(g, -w / 2, -h / 2 + 1, w, h, 4, 0x4D000000);
			Render2D.roundRect(g, -w / 2, -h / 2, w, h, h / 2, Theme.WIDGET);
			Render2D.border(g, -w / 2, -h / 2, w, h, h / 2, Render2D.alpha(m.color, 0.6f));
			Render2D.circle(g, -w / 2 + 9, 0, 3, m.color);
			Font2D.MEDIUM.draw(g, text, -w / 2 + 16, 0, 7, Theme.TEXT);
			g.pose().popMatrix();
		}
	}
}
