package dev.utya.client.widgets;

import dev.utya.client.Modules;
import dev.utya.client.module.Widget;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Clicks;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

public class InfoWidget extends Widget {
	private static final float ROW = 12, PAD = 6, TEXT = 7.5f;
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
	private final BoolSetting fps = add(new BoolSetting("FPS", true));
	private final BoolSetting ping = add(new BoolSetting("Пинг", true));
	private final BoolSetting cps = add(new BoolSetting("CPS", true));
	private final BoolSetting coords = add(new BoolSetting("Координаты", false));
	private final BoolSetting facing = add(new BoolSetting("Сторона света", false));
	private final BoolSetting biome = add(new BoolSetting("Биом", false));
	private final BoolSetting speed = add(new BoolSetting("Скорость", false));
	private final BoolSetting clock = add(new BoolSetting("Часы", false));
	private final BoolSetting beds = add(new BoolSetting("Живые кровати врагов", true));
	private final Map<String, Anim> presence = new HashMap<>();
	private final Anim width = new Anim(70);
	private List<Row> rows = List.of();
	private long refreshed;
	private boolean wasPreview;
	private float targetWidth;

	public InfoWidget() {
		super("Инфо", "FPS, пинг, CPS, координаты, биом, скорость и кровати врагов", Icons.ACTIVITY, 0.008, 0.015);
		enabled = true;
	}

	private List<Row> collect(boolean preview) {
		PlayerInfo info = !ping.on() || mc.getConnection() == null || mc.player == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
		BlockPos pos = mc.player == null ? BlockPos.ZERO : mc.player.blockPosition();
		int alive = beds.on() ? Modules.ISLANDS.alive() : 0;
		List<Row> list = new ArrayList<>();
		list.add(new Row("FPS", String.valueOf(mc.getFps()), fps.on()));
		list.add(new Row("Пинг", ping.on() ? Lang.tr("%d мс").formatted(info == null ? 0 : info.getLatency()) : "", ping.on() && (info != null || preview)));
		list.add(new Row("CPS", cps.on() ? Clicks.cps(true) + " · " + Clicks.cps(false) : "", cps.on()));
		list.add(new Row("XYZ", coords.on() ? pos.getX() + " " + pos.getY() + " " + pos.getZ() : "", coords.on()));
		list.add(new Row("Сторона", facing(), facing.on()));
		list.add(new Row("Биом", biome.on() ? mc.level == null ? "Равнины" : mc.level.getBiome(pos).unwrapKey().map(k -> Component.translatable(k.identifier().toLanguageKey("biome")).getString()).orElse("?") : "", biome.on()));
		list.add(new Row("Скорость", speed.on() ? String.format(Lang.tr("%.1f м/с"), mc.player == null ? 0 : Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo) * 20) : "", speed.on()));
		list.add(new Row("Время", clock.on() ? LocalTime.now().format(CLOCK) : "", clock.on()));
		list.add(new Row("Кровати", String.valueOf(preview && alive == 0 ? 3 : alive), beds.on() && (alive > 0 || preview)));
		return list;
	}

	@Override
	protected float w(boolean preview) {
		long now = System.nanoTime();
		if (rows.isEmpty() || preview != wasPreview || now - refreshed >= 50_000_000L) {
			refreshed = now;
			wasPreview = preview;
			rows = collect(preview);
			targetWidth = 56;
			for (Row r : rows) if (r.on) targetWidth = Math.max(targetWidth, Font2D.MEDIUM.width(r.label, TEXT) + Font2D.BOLD.width(r.value, TEXT) + 18);
		}
		return width.update(targetWidth + PAD * 2, 0.2f);
	}

	@Override
	protected float h(boolean preview) {
		float h = 0;
		for (Row r : rows) h += presence.computeIfAbsent(r.label, k -> new Anim(r.on ? 1 : 0)).update(r.on ? 1 : 0, 0.2f) * ROW;
		return Math.max(h, 4) + PAD * 2 - 2;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		g.enableScissor(0, 0, (int) Math.ceil(w), (int) Math.ceil(h));
		float y = PAD - 1;
		for (Row r : rows) {
			float a = presence.get(r.label).get();
			if (a < 0.01f) continue;
			Render2D.push(a);
			Font2D.MEDIUM.draw(g, r.label, PAD + 2, y + ROW / 2, TEXT, Theme.MUTED);
			Font2D.BOLD.drawRight(g, r.value, w - PAD - 2, y + ROW / 2, TEXT, Theme.TEXT);
			Render2D.pop();
			y += ROW * a;
		}
		g.disableScissor();
	}

	private String facing() {
		return switch (mc.player == null ? Direction.NORTH : mc.player.getDirection()) {
			case SOUTH -> "Юг +Z";
			case EAST -> "Восток +X";
			case WEST -> "Запад −X";
			default -> "Север −Z";
		};
	}

	private record Row(String label, String value, boolean on) {
	}
}
