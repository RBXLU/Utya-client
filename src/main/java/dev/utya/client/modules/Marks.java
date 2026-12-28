package dev.utya.client.modules;

import com.google.common.hash.Hashing;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.utya.client.Hub;
import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import dev.utya.client.util.Wheel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class Marks extends Module {
	private static final double RANGE = 160;
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("utya-marks.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	public static KeyMapping key;
	private final ModeSetting where = add(new ModeSetting("Ставить", "Под прицелом", "Под ногами"));
	private final BoolSetting share = add(new BoolSetting("Показывать команде", true));
	private final BoolSetting distance = add(new BoolSetting("Расстояние", true));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.6, 1.6, 0.05));
	private final Wheel wheel = new Wheel(() -> Stream.of(Kind.values()).map(k -> new Wheel.Item(k.title, k.icon, k.color)).toList());
	private final Set<String> same = new HashSet<>();
	private Map<String, List<Mark>> all = new HashMap<>();

	private enum Kind {
		POINT("Метка", Icons.PIN, Theme.COLORS[0]),
		HOME("Дом", Icons.HOUSE, Theme.COLORS[3]),
		ENEMY("Враг", Icons.SWORDS, Theme.BAD),
		LOOT("Лут", Icons.GEM, Theme.COLORS[4]),
		DANGER("Опасно", Icons.ALERT, Theme.COLORS[5]),
		MEET("Сбор", Icons.USERS, Theme.COLORS[1]),
		ERASE("Убрать", Icons.ERASER, Theme.MUTED);

		final String title;
		final char icon;
		final int color;

		Kind(String title, char icon, int color) {
			this.title = title;
			this.icon = icon;
			this.color = color;
		}
	}

	public record Mark(String name, int x, int y, int z, String dimension, int color, int kind, int id, @Nullable String author) {
		Vec3 top() {
			return new Vec3(x + 0.5, y + 1.2, z + 0.5);
		}

		boolean mine() {
			return id == 0 || Hub.name().equals(author);
		}

		Kind type() {
			return Kind.values()[Math.clamp(kind, 0, Kind.ERASE.ordinal() - 1)];
		}

		String title() {
			return name.isEmpty() ? Lang.tr(type().title) : name;
		}
	}

	public Marks() {
		super("Метки", "Точки в мире, которые видно с любого расстояния. Нажми B, чтобы поставить, или удерживай, чтобы выбрать вид. Управлять ими можно командой /mark", Category.WORLD, Icons.FLAG);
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

	private String shared() {
		IntegratedServer local = mc.getSingleplayerServer();
		if (!Modules.SQUAD.on() || local != null && !local.isPublished()) return "";
		return Hashing.sha256().hashString(Hub.team.id() + (local == null ? "" : Hub.name()) + world().toLowerCase(Locale.ROOT).replaceFirst("\\.?(:25565)?$", ""), StandardCharsets.UTF_8).toString().substring(0, 16);
	}

	private String dimension() {
		return mc.level.dimension().identifier().toString();
	}

	private List<Mark> marks() {
		return all.computeIfAbsent(world(), k -> new ArrayList<>());
	}

	private List<Mark> everything() {
		List<Mark> list = new ArrayList<>(marks());
		String world = shared();
		if (!world.isEmpty()) for (Hub.Mark m : Hub.team.marks()) if (m.world().equals(world) || same.contains(world + m.world())) list.add(new Mark(m.name(), m.x(), m.y(), m.z(), m.dim(), 0, m.kind(), m.id(), m.author()));
		return list;
	}

	private List<Mark> here() {
		return everything().stream().filter(m -> m.dimension.equals(dimension())).toList();
	}

	private boolean removable(Mark m) {
		return m.id == 0 || Hub.online && (m.mine() || Hub.team.mine());
	}

	public void fresh(Hub.Mark m) {
		if (mc.getConnection() == null || mc.player == null || m.author().equals(Hub.name())) return;
		if (mc.getConnection().getPlayerInfo(m.author()) != null) same.add(shared() + m.world());
		if (enabled) here().stream().filter(o -> o.id == m.id()).forEach(o -> Toasts.push(Utya.WOW, m.author() + ": " + o.title(), m.x() + " " + m.y() + " " + m.z()));
	}

	private BlockPos target() {
		HitResult hit = mc.player.pick(RANGE, 1, false);
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(mc.player, mc.player.getEyePosition(), hit.getLocation(), new AABB(mc.player.getEyePosition(), hit.getLocation()).inflate(1), e -> e.isPickable() && !e.isInvisible(), RANGE * RANGE);
		if (where.is("Под ногами")) return mc.player.blockPosition();
		return entity != null ? entity.getEntity().blockPosition() : hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult block ? block.getBlockPos().relative(block.getDirection()) : mc.player.blockPosition();
	}

	private String free(String title) {
		return IntStream.iterate(1, i -> i + 1).mapToObj(i -> title + " " + i).filter(n -> marks().stream().noneMatch(m -> m.name.equalsIgnoreCase(n))).findFirst().orElseThrow();
	}

	private int place(Kind kind, @Nullable String name) {
		if (mc.player == null) return 0;
		String world = share.on() && Hub.online ? shared() : "", title = name != null ? name.strip() : world.isEmpty() ? free(Lang.tr(kind.title)) : Lang.tr(kind.title);
		BlockPos p = target();
		here().stream().filter(m -> m.mine() && m.x == p.getX() && m.y == p.getY() && m.z == p.getZ()).forEach(this::drop);
		if (!world.isEmpty()) Hub.send("mark", "name", name == null ? "" : title, "kind", kind.ordinal(), "x", p.getX(), "y", p.getY(), "z", p.getZ(), "world", world, "dim", dimension());
		else {
			List<Mark> list = marks();
			list.removeIf(m -> m.name.equalsIgnoreCase(title));
			list.add(new Mark(title, p.getX(), p.getY(), p.getZ(), dimension(), kind == Kind.POINT ? Theme.COLORS[list.size() % Theme.COLORS.length] : 0, kind.ordinal(), 0, null));
			save();
		}
		Toasts.push(Utya.LIKE, world.isEmpty() ? "Метка поставлена" : "Метку видит команда", title + " · " + p.getX() + " " + p.getY() + " " + p.getZ());
		return 1;
	}

	private void drop(Mark m) {
		if (m.id == 0) marks().remove(m);
		else Hub.send("unmark", "id", m.id);
		save();
	}

	private int delete(Optional<Mark> target) {
		if (target.isEmpty()) Toasts.push(Utya.CRY, "Метка не найдена", "");
		target.ifPresent(m -> {
			drop(m);
			Toasts.push(Utya.WOW, "Метка удалена", m.title());
		});
		return target.isEmpty() ? 0 : 1;
	}

	private int deleteNearest() {
		return mc.player == null ? 0 : delete(here().stream().filter(this::removable).min(Comparator.comparingDouble(m -> mc.player.distanceToSqr(m.top()))));
	}

	private int deleteNamed(String name) {
		return delete(everything().stream().filter(m -> removable(m) && m.title().equalsIgnoreCase(name.strip())).findFirst());
	}

	public LiteralArgumentBuilder<FabricClientCommandSource> command() {
		return literal("mark")
			.then(literal("add").executes(c -> place(Kind.POINT, null)).then(argument("name", StringArgumentType.greedyString()).executes(c -> place(Kind.POINT, StringArgumentType.getString(c, "name")))))
			.then(literal("remove").executes(c -> deleteNearest()).then(argument("name", StringArgumentType.greedyString()).suggests((c, b) -> {
				everything().stream().map(Mark::title).filter(n -> n.toLowerCase().startsWith(b.getRemainingLowerCase())).forEach(b::suggest);
				return b.buildFuture();
			}).executes(c -> deleteNamed(StringArgumentType.getString(c, "name")))))
			.then(literal("clear").executes(c -> {
				everything().stream().filter(Mark::mine).forEach(this::drop);
				Toasts.push(Utya.WOW, "Метки удалены", world());
				return 1;
			}))
			.then(literal("list").executes(c -> {
				List<Mark> list = everything();
				if (list.isEmpty()) c.getSource().sendFeedback(Component.literal(Lang.tr("Меток пока нет")));
				for (Mark m : list) c.getSource().sendFeedback(Component.literal(m.title() + (m.author == null ? "" : " · " + m.author) + " · " + m.x + " " + m.y + " " + m.z + " · " + m.dimension).withColor(color(m) & 0xFFFFFF));
				return 1;
			}));
	}

	private static int color(Mark m) {
		return m.color == 0 ? m.type().color : m.color;
	}

	public boolean turn(double dx, double dy) {
		return wheel.turn(dx, dy);
	}

	public boolean scroll(double amount) {
		if (!wheel.held()) return false;
		share.set(amount > 0);
		return true;
	}

	public void wheel(GuiGraphicsExtractor g) {
		wheel.draw(g, !Hub.online || shared().isEmpty() ? "" : share.on() ? "Увидит вся команда  ·  колёсико меняет" : "Увидишь только ты  ·  колёсико меняет");
	}

	@Override
	public void tick() {
		int i = wheel.tick(key, enabled);
		if (i == Kind.ERASE.ordinal()) delete(here().stream().filter(this::removable).min(Comparator.comparingDouble(this::offset)));
		else if (i >= 0) place(Kind.values()[i], null);
	}

	private float[] spot(Mark m) {
		float cx = mc.getWindow().getGuiScaledWidth() / 2f, cy = mc.getWindow().getGuiScaledHeight() / 2f;
		float[] d = Render2D.project(m.top(), cx, cy);
		float k = Math.min(1, Math.min((cx - 24) / Math.max(Math.abs(d[0]), 1e-3f), (d[1] > 0 ? cy - 64 : cy - 30) / Math.max(Math.abs(d[1]), 1e-3f)));
		return new float[]{d[0] * k, d[1] * k, k};
	}

	private double offset(Mark m) {
		return Math.hypot(spot(m)[0], spot(m)[1]);
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		if (mc.player == null || mc.level == null) return;
		List<Mark> list = new ArrayList<>(here());
		list.sort(Comparator.comparingDouble(m -> -mc.player.distanceToSqr(m.top())));
		for (Mark m : list) {
			float[] d = spot(m);
			String far = Lang.tr("%d м").formatted((int) Math.sqrt(mc.player.distanceToSqr(m.top())));
			g.pose().pushMatrix();
			g.pose().translate(g.guiWidth() / 2f + d[0], g.guiHeight() / 2f + d[1]);
			g.pose().scale(size.f(), size.f());
			String text = d[2] < 1 ? "" : m.title() + (m.mine() ? "" : " · " + m.author) + (distance.on() ? " · " + far : "");
			float w = text.isEmpty() ? 17 : Font2D.MEDIUM.width(text, 7) + 28, h = text.isEmpty() ? 17 : 15;
			Render2D.shadow(g, -w / 2, -h / 2 + 1, w, h, 4, 0x4D000000);
			Render2D.roundRect(g, -w / 2, -h / 2, w, h, h / 2, Theme.WIDGET);
			Render2D.border(g, -w / 2, -h / 2, w, h, h / 2, Render2D.alpha(color(m), 0.6f));
			Font2D.ICON.icon(g, m.type().icon, text.isEmpty() ? 0 : -w / 2 + 11, 0, 9, 0, color(m));
			Font2D.MEDIUM.draw(g, text, -w / 2 + 19, 0, 7, Theme.TEXT);
			if (text.isEmpty() && distance.on()) Font2D.MEDIUM.drawCentered(g, far, 0, 14, 6, Theme.TEXT);
			g.pose().popMatrix();
		}
	}
}
