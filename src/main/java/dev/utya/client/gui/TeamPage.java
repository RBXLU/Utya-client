package dev.utya.client.gui;

import dev.utya.client.Hub;
import dev.utya.client.Modules;
import dev.utya.client.gui.ClickGui.Area;
import dev.utya.client.setting.TextSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.NameMask;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Utya;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

final class TeamPage {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
	private static final float LEFT = 172, GAP = 8, ROW = 22, TEXT = 7.5f, LINE = 10;
	private final ClickGui gui;
	private final TextSetting name = new TextSetting("", "", 24), friend = new TextSetting("", "", 16), find = new TextSetting("", "", 24), message = new TextSetting("", "", 200);
	private final Map<Hub.Message, List<String>> lines = new HashMap<>();
	private final Anim chat = new Anim(0), people = new Anim(0);
	private float chatTarget, peopleTarget, split;
	private boolean open;
	private String asked = "";
	private long listed, leaving;

	TeamPage(ClickGui gui) {
		this.gui = gui;
	}

	static long count() {
		return Hub.team != null ? Hub.team.members().stream().filter(Hub.Member::on).count() : Hub.invites.isEmpty() ? -1 : Hub.invites.size();
	}

	private static String people(int n) {
		return n + " " + Lang.plural(n, "участник|участника|участников");
	}

	String title() {
		return Hub.team == null ? "Команда" : Hub.team.name();
	}

	String hint() {
		return Hub.team == null ? "Общие метки, свой чат и музыка друзей" : Lang.tr(Hub.team.open() ? "Публичная" : "Закрытая") + " · " + people(Hub.team.members().size()) + " · " + Lang.tr("%d в сети").formatted(count());
	}

	void focus() {
		if (Hub.team != null && Hub.online) gui.type(message, this::say);
	}

	boolean scroll(float amount) {
		if (Hub.team == null) return false;
		if (gui.mouseX < split) peopleTarget -= amount;
		else chatTarget += amount;
		return true;
	}

	float draw(GuiGraphicsExtractor g, float x, float y, float offset, float w, float h) {
		float end = y - offset;
		if (!Modules.SQUAD.enabled) empty(g, x + w / 2, y + h / 2, Utya.WOW, "Команды выключены", "Включи модуль «Команда» в утилитах");
		else if (!Hub.online && Hub.taken >= 0) empty(g, x + w / 2, y + h / 2, Utya.CRY, Lang.tr("Ник %s занят").formatted(Hub.name()), Hub.taken == 0 ? "Он принадлежит лицензионному аккаунту" : Lang.tr("Он освободится, если владелец не зайдёт ещё %d дн.").formatted(Hub.taken));
		else if (!Hub.online) empty(g, x + w / 2, y + h / 2, Utya.WOW, "Подключаюсь к серверу команд", "Если это надолго, проверь интернет");
		else if (Hub.team == null) end = lobby(g, x, y - offset, w);
		else team(g, Hub.team, x, y, w, h);
		float left = Math.clamp((3500 - (System.currentTimeMillis() - Modules.SQUAD.failed)) / 300f, 0, 1), tw = Font2D.MEDIUM.width(Modules.SQUAD.problem, 7.5f) + 24;
		if (left > 0) {
			Render2D.push(left);
			Render2D.shadow(g, x + (w - tw) / 2, y + 7, tw, 20, 8, 0x99000000);
			Render2D.roundRect(g, x + (w - tw) / 2, y + 6, tw, 20, 10, Theme.BAD);
			Font2D.MEDIUM.drawCentered(g, Modules.SQUAD.problem, x + w / 2, y + 16, 7.5f, 0xFF2A0B0B);
			Render2D.pop();
		}
		return end;
	}

	private void empty(GuiGraphicsExtractor g, float cx, float cy, Utya utya, String title, String text) {
		utya.draw(g, cx - 30, cy - 60, 60, 1);
		Font2D.BOLD.drawCentered(g, title, cx, cy + 12, 9.5f, Theme.TEXT);
		Font2D.MEDIUM.drawCentered(g, text, cx, cy + 26, 7.5f, Theme.MUTED);
	}

	private float chip(GuiGraphicsExtractor g, String key, String text, float right, float cy, boolean main, Runnable action) {
		float w = Font2D.MEDIUM.width(text, 7) + 22, x = right - w, t = gui.anim(key).update(gui.inside(x, cy - 9, w, 18) ? 1 : 0, 0.3f);
		Render2D.roundRect(g, x, cy - 9, w, 18, 9, main ? Render2D.alpha(Theme.ACCENT, 0.85f + 0.15f * t) : ARGB.srgbLerp(t, Theme.ELEVATED, Theme.OFF));
		Font2D.MEDIUM.drawCentered(g, text, x + w / 2, cy, 7, main ? Theme.ON_ACCENT : Theme.TEXT);
		gui.areas.add(new Area(x, cy - 9, w, 18, true, action, null));
		return x - 6;
	}

	private float cross(GuiGraphicsExtractor g, float cx, float cy, Runnable action) {
		Font2D.ICON.icon(g, Icons.CLOSE, cx, cy, 8, 0, gui.inside(cx - 8, cy - 8, 16, 16) ? Theme.BAD : Theme.DIM);
		gui.areas.add(new Area(cx - 8, cy - 8, 16, 16, true, action, null));
		return cx - 14;
	}

	private void input(GuiGraphicsExtractor g, TextSetting text, String hint, float x, float y, float w, @Nullable Runnable submit) {
		gui.field(g, text, hint, x, y, w, 20);
		gui.areas.add(new Area(x, y, w, 20, true, () -> gui.type(text, submit), () -> text.set("")));
	}

	private float lobby(GuiGraphicsExtractor g, float x, float y, float w) {
		if (!Hub.invites.isEmpty()) y += gui.label(g, "ПРИГЛАШЕНИЯ", x, y) + 6;
		for (Hub.Invite i : Hub.invites) {
			row(g, x, y, w, i.name(), Lang.tr("Приглашение от %s").formatted(i.owner()));
			chip(g, "join" + i.id(), "Вступить", cross(g, x + w - 16, y + 16, () -> Hub.send("decline", "id", i.id())), y + 16, true, () -> Hub.send("join", "id", i.id()));
			y += 38;
		}
		float on = gui.anim("team open").update(open ? 1 : 0, 0.25f);
		gui.panel(g, x, y, w, 66);
		Font2D.BOLD.draw(g, "Своя команда", x + 14, y + 15, 8.5f, Theme.TEXT);
		Font2D.MEDIUM.draw(g, open ? "Зайти сможет любой игрок с Utya Client" : "Зайдут только те, кого ты позовёшь", x + 14 + Font2D.BOLD.width("Своя команда", 8.5f) + 8, y + 15.5f, 7, Theme.MUTED);
		input(g, name, "Название", x + 12, y + 32, w - 220, this::create);
		Font2D.MEDIUM.drawRight(g, "Публичная", x + w - 120, y + 42, TEXT, ARGB.srgbLerp(on, Theme.MUTED, Theme.TEXT));
		gui.toggle(g, x + w - 113, y + 35.5f, 26, 13, on);
		gui.areas.add(new Area(x + w - 180, y + 32, 98, 20, true, () -> open = !open, null));
		chip(g, "create", "Создать", x + w - 12, y + 42, true, this::create);
		y += 72;
		long now = System.currentTimeMillis();
		if (now - listed > (find.get().equals(asked) ? 5000 : 800)) {
			listed = now;
			asked = find.get();
			Hub.send("list", "q", asked);
		}
		gui.label(g, "ПУБЛИЧНЫЕ КОМАНДЫ", x, y + 6);
		input(g, find, "Найти", x + w - 130, y, 130, null);
		y += 26;
		if (Hub.rooms.isEmpty()) {
			Font2D.MEDIUM.drawCentered(g, asked.isEmpty() ? "Публичных команд пока нет. Создай первую" : "Такой команды нет", x + w / 2, y + 24, TEXT, Theme.MUTED);
			return y + 48;
		}
		for (Hub.Room r : Hub.rooms) {
			row(g, x, y, w, r.name(), people(r.n()) + " · " + Lang.tr("%d в сети").formatted(r.on()));
			chip(g, "room" + r.id(), "Зайти", x + w - 12, y + 16, false, () -> Hub.send("join", "id", r.id()));
			y += 38;
		}
		return y;
	}

	private void row(GuiGraphicsExtractor g, float x, float y, float w, String title, String sub) {
		gui.panel(g, x, y, w, 32);
		avatar(g, title, x + 8, y + 7, 18);
		Font2D.BOLD.draw(g, title, x + 34, y + 11.5f, 8, Theme.TEXT);
		Font2D.MEDIUM.draw(g, sub, x + 34, y + 22, 6.5f, Theme.MUTED);
	}

	private static int color(String name) {
		return 0xFF000000 | Mth.hsvToRgb(Math.floorMod(name.toLowerCase(Locale.ROOT).hashCode(), 360) / 360f, 0.42f, 1);
	}

	private static void avatar(GuiGraphicsExtractor g, String name, float x, float y, float size) {
		PlayerInfo info = Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getPlayerInfo(name);
		if (info != null) PlayerFaceExtractor.extractRenderState(g, info.getSkin(), Math.round(x), Math.round(y), Math.round(size), Render2D.tint(0xFFFFFFFF));
		else {
			Render2D.roundRect(g, x, y, size, size, size * 0.3f, Render2D.alpha(color(name), 0.2f));
			Font2D.BOLD.drawCentered(g, name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT), x + size / 2, y + size / 2, size * 0.5f, color(name));
		}
	}

	private void create() {
		Hub.send("create", "name", name.get(), "open", open);
		gui.typing = null;
	}

	private void invite() {
		if (!friend.get().isBlank()) Hub.send("invite", "name", friend.get().strip());
		friend.set("");
	}

	private void say() {
		if (!message.get().isBlank()) Hub.send("say", "text", message.get());
		message.set("");
		chatTarget = 0;
	}

	private void leave() {
		if (System.currentTimeMillis() - leaving < 3000) Hub.send("leave");
		leaving = System.currentTimeMillis();
	}

	private void team(GuiGraphicsExtractor g, Hub.Team team, float x, float y, float w, float h) {
		split = x + LEFT + GAP / 2;
		boolean mine = team.mine();
		float foot = mine ? 54 : 26, listH = h - foot, by = y + h - 20;
		members(g, team, mine, x, y, LEFT, listH);
		if (mine) {
			input(g, friend, "Ник друга", x, by - 28, LEFT - 26, this::invite);
			Render2D.roundRect(g, x + LEFT - 20, by - 28, 20, 20, 7, Render2D.alpha(Theme.ACCENT, 0.16f));
			Font2D.ICON.icon(g, Icons.INVITE, x + LEFT - 10, by - 18, 9, 0, Theme.ACCENT);
			gui.areas.add(new Area(x + LEFT - 20, by - 28, 20, 20, true, this::invite, null));
			float on = gui.anim("team open").update(team.open() ? 1 : 0, 0.25f);
			gui.toggle(g, x + 2, by + 4, 22, 12, on);
			Font2D.MEDIUM.draw(g, "Публичная", x + 30, by + 10, 7, ARGB.srgbLerp(on, Theme.MUTED, Theme.TEXT));
			gui.areas.add(new Area(x, by, 90, 20, true, () -> Hub.send("open", "open", !team.open()), null));
		}
		chip(g, "leave", System.currentTimeMillis() - leaving < 3000 ? "Точно выйти?" : "Выйти", x + LEFT, by + 10, false, this::leave);
		chat(g, x + LEFT + GAP, y, w - LEFT - GAP, h);
	}

	private void members(GuiGraphicsExtractor g, Hub.Team team, boolean mine, float x, float y, float w, float h) {
		gui.panel(g, x, y, w, h);
		int rows = team.members().size() + team.invited().size();
		peopleTarget = Math.clamp(peopleTarget, 0, Math.max(0, rows * ROW + 8 - h));
		float py = y + 4 - people.update(peopleTarget, 0.25f);
		g.enableScissor((int) x, (int) y + 3, (int) (x + w), (int) (y + h) - 1);
		for (Hub.Member m : team.members()) {
			boolean visible = py > y - ROW && py < y + h, hover = visible && gui.inside(x, py, w, ROW) && gui.inside(x, y, w, h);
			if (visible) {
				Render2D.push(m.on() ? 1 : 0.5f);
				avatar(g, m.n(), x + 8, py + 4, 14);
				Font2D.MEDIUM.draw(g, NameMask.apply(m.n()), x + 29, py + ROW / 2, TEXT, Theme.TEXT);
				if (m.owner()) Font2D.ICON.icon(g, Icons.CROWN, x + 38 + Font2D.MEDIUM.width(NameMask.apply(m.n()), TEXT), py + ROW / 2, 7.5f, 0, Theme.ACCENT);
				Render2D.pop();
				if (hover && mine && !m.owner()) cross(g, x + w - 13, py + ROW / 2, () -> Hub.send("kick", "name", m.n()));
				else Render2D.circle(g, x + w - 13, py + ROW / 2, 2.2f, m.on() ? Theme.GOOD : Theme.OFF);
			}
			py += ROW;
		}
		for (String n : team.invited()) {
			if (py > y - ROW && py < y + h) {
				Font2D.ICON.icon(g, Icons.HOURGLASS, x + 15, py + ROW / 2, 8, 0, Theme.DIM);
				Font2D.MEDIUM.draw(g, n, x + 29, py + ROW / 2, TEXT, Theme.DIM);
				if (mine && gui.inside(x, y, w, h)) cross(g, x + w - 13, py + ROW / 2, () -> Hub.send("cancel", "name", n));
			}
			py += ROW;
		}
		g.disableScissor();
	}

	private void chat(GuiGraphicsExtractor g, float x, float y, float w, float h) {
		float foot = 28, top = y + 3, bottom = y + h - foot, total = 6;
		gui.panel(g, x, y, w, h);
		if (lines.size() > 300) lines.clear();
		for (int i = 0; i < Hub.CHAT.size(); i++) total += height(i, w);
		chatTarget = Math.clamp(chatTarget, 0, Math.max(0, total - (bottom - top)));
		float py = bottom + chat.update(chatTarget, 0.3f);
		g.enableScissor((int) x, (int) top, (int) (x + w), (int) bottom);
		for (int i = Hub.CHAT.size() - 1; i >= 0 && py > top; i--) {
			py -= height(i, w);
			if (py < bottom) bubble(g, i, x, py, w);
		}
		g.disableScissor();
		if (Hub.CHAT.isEmpty()) Font2D.MEDIUM.drawCentered(g, "Напиши первым", x + w / 2, (top + bottom) / 2, TEXT, Theme.DIM);
		input(g, message, "Сообщение команде", x + 6, y + h - 26, w - 36, this::say);
		Font2D.ICON.icon(g, Icons.SEND, x + w - 16, y + h - 16, 10, 0, message.get().isBlank() ? Theme.DIM : Theme.ACCENT);
		gui.areas.add(new Area(x + w - 28, y + h - 26, 24, 20, true, () -> {
			say();
			focus();
		}, null));
	}

	private boolean head(int i) {
		Hub.Message m = Hub.CHAT.get(i), old = i == 0 ? null : Hub.CHAT.get(i - 1);
		return old == null || !old.n().equals(m.n()) || m.at() - old.at() > 300_000;
	}

	private List<String> lines(int i, float w) {
		return lines.computeIfAbsent(Hub.CHAT.get(i), m -> wrap(m.m(), w * 0.74f));
	}

	private float height(int i, float w) {
		boolean named = head(i) && !Hub.CHAT.get(i).n().equals(Hub.name());
		return lines(i, w).size() * LINE + 6 + (named ? 10 : 0) + (head(i) ? 6 : 2);
	}

	private void bubble(GuiGraphicsExtractor g, int i, float x, float y, float w) {
		Hub.Message m = Hub.CHAT.get(i);
		boolean me = m.n().equals(Hub.name()), named = head(i) && !me;
		List<String> text = lines(i, w);
		String time = TIME.format(Instant.ofEpochMilli(m.at()));
		float tw = Font2D.MEDIUM.width(text.getLast(), TEXT) + 6 + Font2D.MEDIUM.width(time, 5.5f), h = height(i, w) - (head(i) ? 6 : 2);
		for (String s : text) tw = Math.max(tw, Font2D.MEDIUM.width(s, TEXT));
		if (named) tw = Math.max(tw, Font2D.BOLD.width(m.n(), 7));
		float bx = me ? x + w - tw - 20 : x + 8, by = y + (head(i) ? 6 : 2);
		Render2D.roundRect(g, bx, by, tw + 12, h, 7, me ? ARGB.srgbLerp(0.24f, Theme.CARD, Theme.ACCENT) : Theme.ELEVATED);
		if (named) Font2D.BOLD.draw(g, m.n(), bx + 6, by + 8, 7, color(m.n()));
		for (int j = 0; j < text.size(); j++) Font2D.MEDIUM.draw(g, text.get(j), bx + 6, by + (named ? 10 : 0) + 8 + j * LINE, TEXT, Theme.TEXT);
		Font2D.MEDIUM.drawRight(g, time, bx + tw + 7, by + h - 6, 5.5f, me ? Theme.MUTED : Theme.DIM);
	}

	private static List<String> wrap(String text, float max) {
		List<String> out = new ArrayList<>();
		String line = "";
		for (String word : text.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;
			if (!line.isEmpty() && Font2D.MEDIUM.width(next, TEXT) > max) {
				out.add(line);
				next = word;
			}
			while (Font2D.MEDIUM.width(next, TEXT) > max) {
				int end = next.length() - 1;
				while (Font2D.MEDIUM.width(next.substring(0, end), TEXT) > max) end--;
				if (Character.isLowSurrogate(next.charAt(end))) end--;
				out.add(next.substring(0, end));
				next = next.substring(end);
			}
			line = next;
		}
		out.add(line);
		return out;
	}
}
