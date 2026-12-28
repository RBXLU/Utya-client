package dev.utya.client.widgets;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.utya.client.Hub;
import dev.utya.client.gui.UtyaPauseScreen;
import dev.utya.client.mixin.AbstractContainerScreenAccessor;
import dev.utya.client.module.Widget;
import dev.utya.client.music.Media;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Covers;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

public class PlayerWidget extends Widget {
	private static final float W = 144, H = 44, COVER = 32, PAD = 6, TX = PAD + COVER + 8;
	private static final Media.Track SAMPLE = new Media.Track("Sweden", "C418", false, 215_000, 74_000, 0, null);
	private final ModeSetting who = add(new ModeSetting("Кому видно песню", "Всем", "Команде", "Никому"));
	private final BoolSetting told = add(new BoolSetting("Предупреждение", false));
	private final Anim hover = new Anim(0), progress = new Anim(0);
	private final Anim[] buttons = {new Anim(0), new Anim(0), new Anim(0)};
	private Media.Track shown = SAMPLE;
	private String title = "", sent = "", wanted = "";
	private long changed, played, asked, start;
	private int session;

	public PlayerWidget() {
		super("Плеер", "Песня с компьютера: обложка, название и время. Чтобы переключать, открой чат и наведи на плеер", Icons.HEADPHONES, 0.008, 0.31);
		enabled = true;
		told.hidden = true;
	}

	public boolean shares() {
		return enabled && !who.is("Никому");
	}

	public boolean over() {
		return mc.level != null && Math.abs(left + width / 2 - mc.getWindow().getGuiScaledWidth() / 2f) > width / 2 + switch (mc.screen) {
			case ChatScreen s -> -width;
			case AbstractContainerScreen<?> s -> ((AbstractContainerScreenAccessor) s).utya$left() + ((AbstractContainerScreenAccessor) s).utya$width() - s.width / 2f;
			case UtyaPauseScreen s -> 118;
			case null, default -> Float.MAX_VALUE;
		};
	}

	public Hub.@Nullable Song song() {
		Media.Track t = Media.track();
		return sent.isEmpty() || t == null ? null : new Hub.Song(0, t.title(), t.artist(), t.cover() == null ? null : t.cover().pixels(), t.length(), System.currentTimeMillis() - t.now());
	}

	public void share() {
		Media.Track t = Media.track();
		long now = System.currentTimeMillis();
		if (t != null && t.playing()) played = now;
		String next = !shares() || t == null || now - played > 3000 || t.artist().isBlank() || t.artist().matches("(?i)([a-z0-9-]+\\.)+[a-z]{2,}") ? "" : who.get() + t.title() + "\n" + t.artist() + (t.cover() != null);
		if (!next.equals(wanted)) asked = now;
		wanted = next;
		if (!Hub.online || now - asked < 1500 || next.equals(sent) && session == Hub.session && (next.isEmpty() || !t.playing() || Math.abs(now - t.now() - start) < 3000)) return;
		sent = next;
		session = Hub.session;
		if (next.isEmpty()) Hub.send("song");
		else {
			start = now - t.now();
			Hub.send("song", "title", t.title(), "artist", t.artist(), "art", t.cover() == null ? "" : t.cover().art(), "length", t.length(), "position", t.now(), "team", who.is("Команде"));
			if (!told.on()) Toasts.push(Utya.COOL, "Твою песню видят другие", "Поменять можно в меню: Виджеты → Плеер");
			told.set(true);
		}
	}

	@Override
	protected boolean visible() {
		return Media.track() != null && (over() || System.currentTimeMillis() - played < 20_000);
	}

	@Override
	protected float w(boolean preview) {
		return W;
	}

	@Override
	protected float h(boolean preview) {
		return H;
	}

	private float row() {
		return shown.length() > 0 ? 22.5f : 28;
	}

	private int button(double mx, double my) {
		float x = ((float) mx - left) / size.f() - TX, y = ((float) my - top) / size.f() - row();
		return Math.abs(y) > 8 || x < -6 || x >= 60 ? -1 : (int) (x + 6) / 22;
	}

	public boolean click(MouseButtonEvent event) {
		int i = !over() || !shown() || event.button() != 0 ? -1 : button(event.x(), event.y());
		if (i >= 0) Media.press(Media.Button.values()[i]);
		return i >= 0;
	}

	private static String time(long ms) {
		long s = ms / 1000;
		return s < 3600 ? String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60) : String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
	}

	@Override
	protected void render(GuiGraphics g, float w, float h, boolean preview) {
		if (Media.track() != null) shown = Media.track();
		else if (preview) shown = SAMPLE;
		if (!title.equals(shown.title())) changed = System.currentTimeMillis();
		title = shown.title();
		double mx = mc.mouseHandler.getScaledXPos(mc.getWindow()), my = mc.mouseHandler.getScaledYPos(mc.getWindow());
		boolean inside = over() && mx >= left && mx < left + width && my >= top && my < top + height;
		float t = hover.update(inside ? 1 : 0, 0.25f), e = Anim.since(changed, 350), room = w - TX - PAD;
		panel(g, w, h);
		Covers.draw(g, shown.cover() == null ? null : shown.cover().pixels(), PAD, PAD, COVER);
		Render2D.push(e);
		Font2D.BOLD.draw(g, Font2D.BOLD.ellipsis(shown.title(), 8, room), TX + (1 - e) * 6, row() - 11, 8, Theme.TEXT);
		Render2D.push(1 - t);
		Font2D.MEDIUM.draw(g, Font2D.MEDIUM.ellipsis(shown.artist(), 7, room), TX + (1 - e) * 6, row(), 7, Theme.MUTED);
		Render2D.pop();
		Render2D.pop();
		if (t > 0.01f) {
			int hit = inside ? button(mx, my) : -1;
			char[] icons = {Icons.PREVIOUS, shown.playing() ? Icons.PAUSE : Icons.PLAY, Icons.NEXT};
			Render2D.push(t);
			for (int i = 0; i < 3; i++) Font2D.ICON.icon(g, icons[i], TX + 5 + i * 22, row() + (1 - t) * 4, i == 1 ? 11 : 10, 0, ARGB.srgbLerp(buttons[i].update(hit == i ? 1 : 0, 0.35f), Theme.TEXT, Theme.ACCENT));
			Render2D.pop();
			if (hit >= 0) g.requestCursor(CursorTypes.POINTING_HAND);
		}
		if (shown.length() <= 0) return;
		String now = time(shown.now()), end = time(shown.length());
		float a = Font2D.MEDIUM.width(end, 6), x = TX + a + 5, bar = w - PAD - a - 5 - x, y = h - PAD - 3;
		Font2D.MEDIUM.draw(g, now, TX, y, 6, Theme.MUTED);
		Font2D.MEDIUM.drawRight(g, end, w - PAD, y, 6, Theme.DIM);
		Render2D.roundRect(g, x, y - 1.25f, bar, 2.5f, 1.25f, 0x26FFFFFF);
		Render2D.roundRect(g, x, y - 1.25f, bar * progress.update((float) shown.now() / shown.length(), 0.3f), 2.5f, 1.25f, shown.playing() ? Theme.ACCENT : Theme.DIM);
	}
}
