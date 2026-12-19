package dev.utya.client.widgets;

import dev.utya.client.module.Widget;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Target;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Tps;
import dev.utya.client.util.Utya;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public class IslandWidget extends Widget {
	private static final float H = 18, BIG = 38, PAD = 7, TEXT = 7.5f, UTYA = 14, GAP = 10;
	private static final long SHOW = 3800;
	private final BoolSetting utya = add(new BoolSetting("Утя", true));
	private final BoolSetting clock = add(new BoolSetting("Время", true));
	private final BoolSetting music = add(new BoolSetting("Что играет", true));
	private final BoolSetting fps = add(new BoolSetting("FPS", true));
	private final BoolSetting tps = add(new BoolSetting("TPS", false));
	private final BoolSetting ping = add(new BoolSetting("Пинг", false));
	private final BoolSetting target = add(new BoolSetting("До цели", true));
	private final BoolSetting coords = add(new BoolSetting("Координаты", false));
	private final BoolSetting notices = add(new BoolSetting("Уведомления в острове", true));
	private final Anim small = new Anim(40), expand = new Anim(0);
	private final ArrayDeque<Notice> queue = new ArrayDeque<>();
	private @Nullable Notice active, shown;
	private @Nullable String track, record;
	private long recordEnd;
	private List<Segment> segments = List.of();
	private long refreshed;
	private boolean wasPreview;
	private float content;

	public IslandWidget() {
		super("Динамический остров", "Пилюля сверху: Утя, время, музыка, FPS, TPS, пинг, дистанция до цели. Раскрывается для уведомлений", Icons.PHONE, 0.5, 0.006);
		enabled = true;
	}

	public boolean toast(Utya utya, String title, String text) {
		if (!enabled || !notices.on() || mc.player == null) return false;
		queue.add(new Notice(utya, title, text));
		return true;
	}

	public void onRecord(@Nullable String name, float seconds) {
		record = name;
		recordEnd = System.currentTimeMillis() + (long) (seconds * 1000);
	}

	@Override
	public void tick() {
		String key = mc.getMusicManager().getCurrentMusicTranslationKey();
		if (record != null && System.currentTimeMillis() > recordEnd) record = null;
		String now = record != null ? record : key == null ? null : Component.translatable(key.replace("/", ".")).getString();
		if (now != null && !now.equals(track) && enabled && music.on() && mc.player != null) queue.add(new Notice(Utya.WOW, "Сейчас играет", now));
		track = now;
	}

	private List<Segment> segments(boolean preview) {
		List<Segment> list = new ArrayList<>();
		if (utya.on()) list.add(new Segment('\0', ""));
		if (clock.on()) list.add(new Segment(Icons.CLOCK, LocalTime.now().toString().substring(0, 5)));
		if (music.on() && (track != null || preview)) list.add(new Segment(Icons.MUSIC, Font2D.MEDIUM.ellipsis(track == null ? "C418 — Sweden" : track, TEXT, 90)));
		if (fps.on()) list.add(new Segment(Icons.GAUGE, mc.getFps() + " fps"));
		if (tps.on()) list.add(new Segment(Icons.SERVER, String.format(Locale.ROOT, "%.1f tps", Tps.get())));
		PlayerInfo info = mc.player == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
		if (ping.on() && (info != null || preview)) list.add(new Segment(Icons.WIFI, Lang.tr("%d мс").formatted(info == null ? 42 : info.getLatency())));
		if (target.on() && (Target.get() != null || preview)) list.add(new Segment(Icons.RULER, String.format(Locale.ROOT, Lang.tr("%.1f м"), Target.get() == null ? 4.2f : Target.distance())));
		if (coords.on() && mc.player != null) list.add(new Segment(Icons.PIN, mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ()));
		return list;
	}

	private static float width(Segment s) {
		return s.icon == '\0' ? UTYA : 11 + Font2D.MEDIUM.width(s.text, TEXT);
	}

	private void update() {
		long now = System.currentTimeMillis();
		if (active != null && now - active.start > SHOW) active = null;
		if (active == null && !queue.isEmpty() && expand.get() < 0.05f) {
			active = shown = queue.poll();
			active.start = now;
		}
	}

	@Override
	protected float w(boolean preview) {
		update();
		long now = System.nanoTime();
		if (refreshed == 0 || wasPreview != preview || now - refreshed >= 50_000_000L) {
			refreshed = now;
			wasPreview = preview;
			segments = segments(preview);
			content = -GAP;
			for (Segment s : segments) content += width(s) + GAP;
		}
		float collapsed = small.update(Math.max(40, content + PAD * 2), 0.25f), e = expand.update(active != null ? 1 : 0, 0.16f);
		if (shown == null) return collapsed;
		float big = Math.max(Font2D.BOLD.width(shown.title, 8), Font2D.MEDIUM.width(shown.text, 7)) + PAD * 2 + 36;
		return Mth.lerp(e, collapsed, Math.max(collapsed, big));
	}

	@Override
	protected float h(boolean preview) {
		return Mth.lerp(expand.get(), H, BIG);
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		float r = Math.min(h / 2, 13), e = expand.get();
		Render2D.shadow(g, 0, 1, w, h, 7, 0x66000000);
		Render2D.roundRect(g, 0, 0, w, h, r, 0xF2090A0D);
		Render2D.border(g, 0, 0, w, h, r, Theme.BORDER);
		g.enableScissor(0, 0, (int) Math.ceil(w), (int) Math.ceil(h));
		if (e < 0.6f) {
			Render2D.push(1 - e / 0.6f);
			pills(g, h);
			Render2D.pop();
		}
		if (e > 0.4f && shown != null) {
			Render2D.push((e - 0.4f) / 0.6f);
			notice(g, shown, w, h);
			Render2D.pop();
		}
		g.disableScissor();
	}

	private void pills(GuiGraphicsExtractor g, float h) {
		float x = PAD, cy = h / 2;
		for (int i = 0; i < segments.size(); i++) {
			Segment s = segments.get(i);
			if (i > 0) Render2D.circle(g, x - GAP / 2, cy, 0.9f, Theme.DIM);
			if (s.icon == '\0') mood().draw(g, x, cy - UTYA / 2, UTYA, 1);
			else {
				Font2D.ICON.icon(g, s.icon, x + 4, cy, 8, 0, Theme.ACCENT);
				Font2D.MEDIUM.draw(g, s.text, x + 11, cy, TEXT, Theme.TEXT);
			}
			x += width(s) + GAP;
		}
	}

	private void notice(GuiGraphicsExtractor g, Notice n, float w, float h) {
		float tx = PAD + 34, p = Math.clamp((System.currentTimeMillis() - n.start) / (float) SHOW, 0, 1);
		n.utya.draw(g, PAD, h / 2 - 14, 28, 1);
		Font2D.BOLD.draw(g, n.title, tx, h / 2 - 5, 8, Theme.TEXT);
		Font2D.MEDIUM.draw(g, n.text, tx, h / 2 + 6, 7, Theme.MUTED);
		Render2D.roundRect(g, tx, h - 4.5f, (w - tx - PAD) * (1 - p), 1.5f, 0.75f, Render2D.alpha(Theme.ACCENT, 0.6f));
	}

	private Utya mood() {
		if (mc.player != null && mc.player.getHealth() <= 6) return Utya.CRY;
		return Target.get() != null ? Utya.COOL : Utya.LIKE;
	}

	private record Segment(char icon, String text) {
	}

	private static final class Notice {
		final Utya utya;
		final String title, text;
		long start;

		Notice(Utya utya, String title, String text) {
			this.utya = utya;
			this.title = title;
			this.text = text;
		}
	}
}
