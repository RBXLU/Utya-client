package dev.utya.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.utya.client.Config;
import dev.utya.client.Modules;
import dev.utya.client.Presets;
import dev.utya.client.Profiles;
import dev.utya.client.UtyaClient;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.modules.Cape;
import dev.utya.client.modules.Interface;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.setting.Setting;
import dev.utya.client.setting.TextSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Utya;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public class ClickGui extends Screen {
	private static final float W = 640, H = 370, SIDE = 150, ROW = 40, TAB = 19, PAD = 16, CHIP = 13, CAP = 14, GAP = 8;
	private static final String[] GROUPS = {"ИГРА", "ГРАФИКА", "ДРУГОЕ"};
	private static final Map<Object, Anim> ANIMS = new HashMap<>();
	private static final Set<Module> EXPANDED = new HashSet<>();
	private static @Nullable Category selected;
	private static Page page = Page.MODULES;

	private final TeamPage team = new TeamPage(this);
	final List<Area> areas = new ArrayList<>();
	private final @Nullable Screen parent;
	private final Anim open = new Anim(0), scroll = new Anim(0), indicator = new Anim(-1), scrollbar = new Anim(0);
	private String query = "", listKey = "";
	private long listChanged, scrolled, switched;
	private int switchDir = 1, noteColor;
	private String note = "";
	private long noted, appliedAt;
	private Presets.@Nullable Preset applied;
	private float scrollTarget, listTop, listBottom, scale = 1;
	float mouseX, mouseY;
	private boolean closing, enabledOnly;
	private @Nullable Slider dragging;
	private @Nullable Module binding;
	@Nullable TextSetting typing;
	private @Nullable Runnable submit;

	private enum Page { MODULES, TEAM, LOOKS }

	public ClickGui(@Nullable Screen parent) {
		super(Component.literal("Utya Client"));
		this.parent = parent;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void init() {
		minecraft.textInputManager().startTextInput(this);
		closing = false;
		open.set(0);
	}

	@Override
	public void tick() {
		if (closing && open.get() < 0.03f) minecraft.gui.setScreen(parent);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		if (minecraft.level == null) extractPanorama(g);
		if (open.get() > 0.05f) extractBlurredBackground(g);
		g.fill(0, 0, width, height, ARGB.multiplyAlpha(0x8C07080B, open.get()));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		areas.clear();
		float t = open.update(closing ? 0 : 1, closing ? 0.3f : 0.18f);
		int gui = minecraft.getWindow().getGuiScale();
		int fit = Math.min((int) (minecraft.getWindow().getWidth() * 0.82f / W), (int) (minecraft.getWindow().getHeight() * 0.86f / H));
		scale = (float) Math.clamp(fit, 1, gui) / gui;
		mouseX = g.mouseX() / scale;
		mouseY = g.mouseY() / scale;
		float vw = width / scale, vh = height / scale, w = Math.min(W, vw - 16), h = Math.min(H, vh - 16);
		float x = Math.round((vw - w) / 2), y = Math.round((vh - h) / 2), k = 0.96f + 0.04f * t;
		g.pose().pushMatrix();
		g.pose().scale(scale, scale);
		g.pose().translate(vw / 2, vh / 2 + (1 - t) * 10);
		g.pose().scale(k, k);
		g.pose().translate(-vw / 2, -vh / 2);
		Render2D.push(t);
		Render2D.shadow(g, x, y + 6, w, h, 24, 0x99000000);
		Render2D.roundRect(g, x, y, w, h, 14, Theme.PANEL);
		sidebar(g, x, y, h);
		List<Module> shown = shown();
		header(g, x + SIDE + PAD, y, w - SIDE - PAD * 2, shown);
		list(g, x + SIDE + PAD, y + 54, w - SIDE - PAD - 8, h - 64, shown);
		Render2D.border(g, x, y, w, h, 14, Theme.BORDER);
		Render2D.pop();
		g.pose().popMatrix();
		if (!closing && areas.stream().anyMatch(a -> a.hit(mouseX, mouseY))) g.requestCursor(CursorTypes.POINTING_HAND);
	}

	private void sidebar(GuiGraphicsExtractor g, float x, float y, float h) {
		Render2D.roundRect(g, x, y, SIDE, h, 14, Theme.SIDEBAR);
		Render2D.rect(g, x + SIDE - 14, y, 14, h, Theme.SIDEBAR);
		Render2D.rect(g, x + SIDE, y, 0.5f, h, Theme.BORDER);
		Utya.COOL.draw(g, x + 12, y + 10, 30, 1);
		Font2D.BOLD.draw(g, "Utya", x + 47, y + 21, 10, Theme.TEXT);
		Font2D.MEDIUM.draw(g, "Visual client", x + 47, y + 32, 7, Theme.DIM);
		float top = y + 48;
		int pages = Category.values().length + 1, index = !query.isEmpty() ? -1 : page != Page.MODULES ? pages + page.ordinal() - 1 : selected == null ? 0 : selected.ordinal() + 1;
		for (int i = 0; i < GROUPS.length; i++) {
			float cy = tabY(top, new int[] {0, Category.VISUAL.ordinal() + 1, pages}[i]) - CAP / 2 - 1, tw = Font2D.BOLD.width(GROUPS[i], 5.5f);
			Font2D.BOLD.draw(g, GROUPS[i], x + 16, cy, 5.5f, Theme.DIM);
			Render2D.rect(g, x + 22 + tw, cy, SIDE - 38 - tw, 0.5f, Theme.BORDER);
		}
		float target = tabY(top, Math.max(index, 0));
		if (indicator.get() < 0) indicator.set(target);
		float iy = indicator.update(target, 0.22f), ia = anim("indicator").update(index >= 0 ? 1 : 0, 0.25f);
		Render2D.shadow(g, x + 8, iy, SIDE - 16, TAB, 6, Render2D.alpha(Theme.ACCENT, ia * 0.18f));
		Render2D.roundRect(g, x + 8, iy, SIDE - 16, TAB, 7, Render2D.alpha(Theme.ELEVATED, ia));
		Render2D.roundRect(g, x + 8, iy + 5, 2.5f, TAB - 10, 1.25f, Render2D.alpha(Theme.ACCENT, ia));
		tab(g, "Все модули", Icons.LAYERS, x + 8, tabY(top, 0), index == 0, on(null), () -> open(null, Page.MODULES));
		for (Category c : Category.values()) tab(g, c.title, c.icon, x + 8, tabY(top, c.ordinal() + 1), index == c.ordinal() + 1, on(c), () -> open(c, Page.MODULES));
		tab(g, "Команда", Icons.USERS, x + 8, tabY(top, pages), index == pages, TeamPage.count(), () -> open(selected, Page.TEAM));
		tab(g, "Оформление", Icons.BRUSH, x + 8, tabY(top, pages + 1), index == pages + 1, -1, () -> open(selected, Page.LOOKS));
		profile(g, x + 10, y + h - 82);
		button(g, x + 10, y + h - 40, SIDE - 20, 24, Icons.MOVE, "Редактор HUD", () -> minecraft.gui.setScreen(new HudEditor(this)));
	}

	private static float tabY(float top, int i) {
		return top + i * (TAB + 2) + CAP * (1 + (i > Category.WIDGETS.ordinal() + 1 ? 2 : i > Category.UTIL.ordinal() + 1 ? 1 : 0));
	}

	private static long on(@Nullable Category c) {
		return Modules.ALL.stream().filter(m -> (c == null || m.category == c) && m.enabled).count();
	}

	private void open(@Nullable Category c, Page to) {
		selected = c;
		page = to;
		query = "";
		scrollTarget = 0;
	}

	private void tab(GuiGraphicsExtractor g, String title, char icon, float x, float y, boolean active, long on, Runnable select) {
		boolean hover = !active && inside(x, y, SIDE - 16, TAB);
		float hv = anim(title).update(hover ? 1 : 0, 0.3f), a = anim(title + "#a").update(active ? 1 : 0, 0.25f);
		Render2D.roundRect(g, x, y, SIDE - 16, TAB, 7, Render2D.alpha(Theme.CARD, hv));
		Font2D.ICON.icon(g, icon, x + 13, y + TAB / 2, 9, 0, ARGB.srgbLerp(a, ARGB.srgbLerp(hv, Theme.DIM, Theme.MUTED), Theme.ACCENT));
		Font2D.MEDIUM.draw(g, title, x + 25, y + TAB / 2, 7.5f, ARGB.srgbLerp(Math.max(a, hv * 0.7f), Theme.MUTED, Theme.TEXT));
		String n = String.valueOf(on);
		float nw = Math.max(Font2D.BOLD.width(n, 6.5f) + 8, 14), nx = x + SIDE - 22 - nw;
		if (on > 0) Render2D.roundRect(g, nx, y + TAB / 2 - 5.5f, nw, 11, 5.5f, Render2D.alpha(Theme.ACCENT, 0.14f));
		if (on >= 0) Font2D.BOLD.drawCentered(g, n, nx + nw / 2, y + TAB / 2, 6.5f, on > 0 ? Theme.ACCENT : Theme.DIM);
		areas.add(new Area(x, y, SIDE - 16, TAB, false, select, null));
	}

	private void profile(GuiGraphicsExtractor g, float x, float y) {
		float w = SIDE - 20, a = anim("auto").update(Profiles.auto ? 1 : 0, 0.25f), sy = y + 10, sh = 24, cy = sy + sh / 2;
		boolean copy = inside(x + w - 65, y - 3, 10, 10), paste = inside(x + w - 54, y - 3, 10, 10);
		float na = Math.clamp((1800 - (System.currentTimeMillis() - noted)) / 300f, 0, 1);
		String label = na > 0 ? note : copy ? "КОПИРОВАТЬ" : paste ? "ВСТАВИТЬ" : "ПРОФИЛЬ";
		Font2D.BOLD.draw(g, label, x + 6, y + 2, 5.5f, na > 0 ? Render2D.alpha(noteColor, na) : copy || paste ? Theme.MUTED : Theme.DIM);
		if (na == 0) {
			shareIcon(g, Icons.COPY, x + w - 60, y + 2, copy, () -> {
				minecraft.keyboardHandler.setClipboard(Profiles.export());
				note("СКОПИРОВАНО", Theme.GOOD);
			});
			shareIcon(g, Icons.PASTE, x + w - 49, y + 2, paste, () -> {
				boolean ok = Profiles.importCode(minecraft.keyboardHandler.getClipboard());
				note(ok ? "ПРОФИЛЬ ЗАГРУЖЕН" : "НЕТ КОДА", ok ? Theme.GOOD : Theme.BAD);
				if (ok) switched = System.currentTimeMillis();
			});
		}
		Font2D.MEDIUM.drawRight(g, "Авто", x + w - 21, y + 2, 6.5f, ARGB.srgbLerp(a, Theme.DIM, Theme.MUTED));
		toggle(g, x + w - 17, y - 2.5f, 17, 9, a);
		areas.add(new Area(x + w - 44, y - 5, 44, 14, false, () -> Profiles.auto = !Profiles.auto, null));
		float t = anim("profile").update(inside(x, sy, w, sh) ? 1 : 0, 0.3f), e = Anim.since(switched, 260);
		Render2D.roundRect(g, x, sy, w, sh, 8, ARGB.srgbLerp(t, Theme.CARD, Theme.ELEVATED));
		Render2D.border(g, x, sy, w, sh, 8, ARGB.srgbLerp(t, Theme.BORDER, Render2D.alpha(Theme.ACCENT, 0.4f)));
		Font2D.ICON.icon(g, Profiles.active.icon, x + 14, cy, 8.5f, 0, Theme.ACCENT);
		g.enableScissor((int) x + 24, (int) sy, (int) (x + w - 18), (int) (sy + sh));
		Font2D.MEDIUM.draw(g, Profiles.active.title, x + 26 + (1 - e) * 8 * switchDir, cy, 7.5f, Render2D.alpha(Theme.TEXT, e));
		g.disableScissor();
		Font2D.ICON.icon(g, Icons.CHEVRON, x + w - 11, cy, 7, 0, ARGB.srgbLerp(t, Theme.DIM, Theme.MUTED));
		areas.add(new Area(x, sy, w, sh, false, () -> cycleProfile(1), () -> cycleProfile(-1)));
	}

	private void shareIcon(GuiGraphicsExtractor g, char icon, float cx, float cy, boolean hover, Runnable action) {
		Font2D.ICON.icon(g, icon, cx, cy, 6.5f, 0, hover ? Theme.ACCENT : Theme.DIM);
		areas.add(new Area(cx - 5, cy - 5, 10, 10, false, action, null));
	}

	private void note(String text, int color) {
		note = text;
		noteColor = color;
		noted = System.currentTimeMillis();
	}

	private void cycleProfile(int dir) {
		Profiles.Mode[] modes = Profiles.Mode.values();
		Profiles.select(modes[Math.floorMod(Profiles.active.ordinal() + dir, modes.length)]);
		switched = System.currentTimeMillis();
		switchDir = dir;
	}

	private void button(GuiGraphicsExtractor g, float x, float y, float w, float h, char icon, String text, Runnable action) {
		float t = anim(text).update(inside(x, y, w, h) ? 1 : 0, 0.3f);
		Render2D.roundRect(g, x, y, w, h, 8, ARGB.srgbLerp(t, Theme.CARD, Theme.ELEVATED));
		Render2D.border(g, x, y, w, h, 8, ARGB.srgbLerp(t, Theme.BORDER, Render2D.alpha(Theme.ACCENT, 0.4f)));
		Font2D.ICON.icon(g, icon, x + 14, y + h / 2, 8.5f, 0, ARGB.srgbLerp(t, Theme.MUTED, Theme.ACCENT));
		Font2D.MEDIUM.draw(g, text, x + 26, y + h / 2, 7.5f, Theme.TEXT);
		areas.add(new Area(x, y, w, h, false, action, null));
	}

	private void header(GuiGraphicsExtractor g, float x, float y, float w, List<Module> shown) {
		long on = shown.stream().filter(m -> m.enabled).count();
		Page now = query.isEmpty() ? page : Page.MODULES;
		String title = !query.isEmpty() ? "Поиск" : now == Page.LOOKS ? "Оформление" : now == Page.TEAM ? team.title() : selected == null ? "Все модули" : selected.title;
		String sub = !query.isEmpty() ? Lang.tr("Найдено: %d").formatted(shown.size()) : now == Page.LOOKS ? "Тема, плащ и готовые конфиги" : now == Page.TEAM ? team.hint() : Lang.tr("%d %s · включено %d").formatted(shown.size(), Lang.plural(shown.size(), "модуль|модуля|модулей"), on);
		char icon = !query.isEmpty() ? Icons.SEARCH : now == Page.LOOKS ? Icons.BRUSH : now == Page.TEAM ? Icons.USERS : selected == null ? Icons.LAYERS : selected.icon;
		Render2D.shadow(g, x, y + 17, 26, 26, 6, Render2D.alpha(Theme.ACCENT, 0.15f));
		Render2D.roundRect(g, x, y + 17, 26, 26, 8, Theme.ELEVATED);
		Font2D.ICON.icon(g, icon, x + 13, y + 30, 11, 0, Theme.ACCENT);
		Font2D.BOLD.draw(g, Font2D.BOLD.ellipsis(title, 12.5f, w - 230), x + 34, y + 24, 12.5f, Theme.TEXT);
		Font2D.MEDIUM.draw(g, sub, x + 34, y + 37, 7, Theme.DIM);
		float sw = 158, sh = 24, sx = x + w - sw, sy = y + 18, cy = sy + sh / 2;
		float focus = anim("search").update(query.isEmpty() ? 0 : 1, 0.25f);
		Render2D.roundRect(g, sx, sy, sw, sh, 8, Theme.FIELD);
		Render2D.border(g, sx, sy, sw, sh, 8, ARGB.srgbLerp(focus, Theme.BORDER, Render2D.alpha(Theme.ACCENT, 0.5f)));
		Font2D.ICON.icon(g, Icons.SEARCH, sx + 13, cy, 8.5f, 0, ARGB.srgbLerp(focus, Theme.DIM, Theme.ACCENT));
		if (query.isEmpty()) {
			Font2D.MEDIUM.draw(g, "Начни печатать…", sx + 25, cy, 7.5f, Theme.DIM);
		} else {
			String text = query;
			while (Font2D.MEDIUM.width(text, 7.5f) > sw - 50) text = text.substring(1);
			Font2D.MEDIUM.draw(g, text, sx + 25, cy, 7.5f, Theme.TEXT);
			float blink = Math.clamp(Mth.cos(System.currentTimeMillis() % 100_000 / 320f) * 1.5f + 0.5f, 0, 1);
			Render2D.rect(g, sx + 25.5f + Font2D.MEDIUM.width(text, 7.5f), sy + 7, 0.8f, sh - 14, Render2D.alpha(Theme.ACCENT, blink));
			areas.add(new Area(sx + sw - 22, sy, 22, sh, false, () -> query = "", null));
		}
		Render2D.push(focus);
		Font2D.ICON.icon(g, Icons.CLOSE, sx + sw - 12, cy, 8, (1 - focus) * Mth.HALF_PI, inside(sx + sw - 22, sy, 22, sh) ? Theme.TEXT : Theme.MUTED);
		Render2D.pop();
		if (now != Page.MODULES) return;
		float fx = sx - sh - 6, fa = anim("enabledOnly").update(enabledOnly ? 1 : 0, 0.25f);
		Render2D.roundRect(g, fx, sy, sh, sh, 8, ARGB.srgbLerp(fa, Theme.FIELD, Render2D.alpha(Theme.ACCENT, 0.16f)));
		Render2D.border(g, fx, sy, sh, sh, 8, ARGB.srgbLerp(fa, Theme.BORDER, Render2D.alpha(Theme.ACCENT, 0.5f)));
		Font2D.ICON.icon(g, Icons.POWER, fx + sh / 2, cy, 8.5f, 0, ARGB.srgbLerp(fa, inside(fx, sy, sh, sh) ? Theme.MUTED : Theme.DIM, Theme.ACCENT));
		areas.add(new Area(fx, sy, sh, sh, false, () -> enabledOnly = !enabledOnly, null));
	}

	private List<Module> shown() {
		return Modules.ALL.stream().filter(m -> (!enabledOnly || m.enabled) && (query.isEmpty() ? selected == null || m.category == selected : m.matches(query))).toList();
	}

	private void list(GuiGraphicsExtractor g, float x, float y, float w, float h, List<Module> shown) {
		listTop = y;
		listBottom = y + h;
		String key = query + "|" + selected + "|" + page + "|" + enabledOnly;
		Page now = query.isEmpty() ? page : Page.MODULES;
		if (!key.equals(listKey)) {
			listKey = key;
			listChanged = System.currentTimeMillis();
		}
		if (shown.isEmpty() && now == Page.MODULES) {
			float e = Anim.since(listChanged, 350);
			Render2D.push(e);
			Utya.WOW.draw(g, x + w / 2 - 30, y + h / 2 - 60 + (1 - e) * 8, 60, 1);
			Font2D.BOLD.drawCentered(g, "Ничего не нашлось", x + w / 2, y + h / 2 + 12, 9.5f, Theme.TEXT);
			Font2D.MEDIUM.drawCentered(g, "Утя поискала везде. Попробуй другое слово", x + w / 2, y + h / 2 + 26, 7.5f, Theme.MUTED);
			Render2D.pop();
			return;
		}
		g.enableScissor((int) x - 4, (int) y, (int) (x + w + 4), (int) (y + h));
		float offset = scroll.update(scrollTarget, 0.25f), cw = (w - 8 - GAP) / 2, cy = now == Page.LOOKS ? page(g, x, y - offset, w - 8) : now == Page.TEAM ? team.draw(g, x, y, offset, w - 8, h) : y - offset;
		float[] col = {cy, cy};
		for (int i = 0; i < (now == Page.MODULES ? shown.size() : 0); i++) {
			float e = Anim.since(listChanged + Math.min(i, 10) * 18L, 340);
			Render2D.push(e);
			col[i % 2] += card(g, shown.get(i), x + i % 2 * (cw + GAP), col[i % 2] + (1 - e) * 12, cw) + 6;
			Render2D.pop();
		}
		if (now == Page.MODULES) cy = Math.max(col[0], col[1]);
		g.disableScissor();
		float content = cy + offset - y - 6, max = Math.max(0, content - h);
		scrollTarget = Math.clamp(scrollTarget, 0, max);
		if (max > 0) {
			float vis = scrollbar.update(inside(x, y, w, h) || System.currentTimeMillis() - scrolled < 900 ? 1 : 0.3f, 0.15f);
			float th = Math.max(24, h * h / content), ty = y + (h - th) * Math.clamp(offset / max, 0, 1);
			Render2D.roundRect(g, x + w - 3, ty, 3, th, 1.5f, Render2D.alpha(0xFF3A3F49, vis));
		}
	}

	private float page(GuiGraphicsExtractor g, float x, float y, float w) {
		for (int i = 0; i < 3 + Presets.ALL.size(); i++) {
			float e = Anim.since(listChanged + Math.min(i, 10) * 18L, 340), oy = y + (1 - e) * 12;
			Render2D.push(e);
			y += 6 + switch (i) {
				case 0 -> themes(g, x, oy, w);
				case 1 -> capes(g, x, oy, w);
				case 2 -> label(g, "ГОТОВЫЕ КОНФИГИ", x, oy);
				default -> preset(g, Presets.ALL.get(i - 3), x, oy, w);
			};
			Render2D.pop();
		}
		return y;
	}

	private float themes(GuiGraphicsExtractor g, float x, float y, float w) {
		Interface ui = Modules.UI;
		float ex = anim("custom").update(ui.theme.is("Свой цвет") ? 1 : 0, 0.22f), h = 62 + 32 * ex, step = (w - 20) / Theme.NAMES.length;
		panel(g, x, y, w, h);
		Font2D.BOLD.draw(g, "Тема", x + 14, y + 15, 8.5f, Theme.TEXT);
		Font2D.MEDIUM.drawRight(g, ui.theme.get(), x + w - 14, y + 15, 7, Theme.ACCENT);
		for (int i = 0; i < Theme.NAMES.length; i++) {
			String name = Theme.NAMES[i];
			float cx = x + 10 + step * (i + 0.5f), cy = y + 40;
			float sel = anim("t" + name).update(ui.theme.is(name) ? 1 : 0, 0.25f), hv = anim("th" + name).update(inside(cx - 12, cy - 12, 24, 24) ? 1 : 0, 0.3f);
			Render2D.circle(g, cx, cy, 12.5f, Render2D.alpha(Theme.TEXT, sel));
			Render2D.circle(g, cx, cy, 11, Theme.CARD);
			Render2D.circle(g, cx, cy, 8.5f + hv + sel, i < Theme.COLORS.length ? Theme.COLORS[i] : 0xFF000000 | ui.custom.rgb());
			if (i == Theme.COLORS.length) Font2D.ICON.icon(g, Icons.PALETTE, cx, cy, 8, 0, 0xB3000000);
			areas.add(new Area(cx - 12, cy - 12, 24, 24, true, () -> ui.theme.set(name), null));
		}
		if (ex > 0.01f) {
			g.enableScissor((int) x, (int) (y + 54), (int) (x + w), (int) (y + h));
			Render2D.push(ex);
			setting(g, ui.custom, x + 14, y + 58, w - 28, ex > 0.9f);
			Render2D.pop();
			g.disableScissor();
		}
		return h;
	}

	private float capes(GuiGraphicsExtractor g, float x, float y, float w) {
		Cape cape = Modules.CAPE;
		int n = Cape.TEXTURES.size();
		float cell = (w - 20) / n, tw = Math.min(cell - 8, 48), th = tw * 1.6f, h = 60 + th;
		panel(g, x, y, w, h);
		Font2D.BOLD.draw(g, "Плащ", x + 14, y + 15, 8.5f, Theme.TEXT);
		Font2D.MEDIUM.draw(g, "Виден только тебе, остальные видят твой обычный", x + 14, y + 27, 7, Theme.MUTED);
		toggle(g, x + w - 40, y + 13.5f, 26, 13, anim("cape").update(cape.enabled ? 1 : 0, 0.25f));
		areas.add(new Area(x + w - 46, y + 6, 40, 28, true, cape::toggle, null));
		for (int i = 0; i < n; i++) {
			String style = cape.style.modes.get(i);
			float cx = x + 10 + cell * (i + 0.5f), tx = cx - tw / 2, ty = y + 40;
			float hv = anim("c" + style).update(inside(tx, ty, tw, th + 16) ? 1 : 0, 0.3f), sel = anim("cs" + style).update(cape.enabled && cape.style.is(style) ? 1 : 0, 0.25f);
			ty -= hv * 2;
			Render2D.roundRect(g, tx - 2, ty - 2, tw + 4, th + 4, 5, ARGB.srgbLerp(sel, Theme.ELEVATED, Theme.ACCENT));
			Render2D.image(g, Cape.TEXTURES.get(i).texturePath(), tx, ty, tw, th, 16, 16, 160, 256, 1024, 512, 0xFFFFFFFF);
			Font2D.MEDIUM.drawCentered(g, style, cx, y + 48 + th, 6.5f, ARGB.srgbLerp(Math.max(sel, hv), Theme.MUTED, Theme.TEXT));
			areas.add(new Area(tx, y + 38, tw, th + 18, true, () -> {
				cape.style.set(style);
				cape.enabled = true;
			}, null));
		}
		return h;
	}

	float label(GuiGraphicsExtractor g, String text, float x, float y) {
		Font2D.BOLD.draw(g, text, x + 4, y + 8, 5.5f, Theme.DIM);
		return 10;
	}

	private float preset(GuiGraphicsExtractor g, Presets.Preset p, float x, float y, float w) {
		if (y >= listBottom || y + ROW <= listTop) return ROW;
		float hv = anim(p).update(inside(x, y, w, ROW) && mouseY >= listTop && mouseY < listBottom ? 1 : 0, 0.3f);
		float done = applied == p ? Math.clamp((1500 - (System.currentTimeMillis() - appliedAt)) / 250f, 0, 1) : 0, t = Math.max(hv, done), bx = x + w - 82;
		panel(g, x, y, w, ROW);
		float tx = x + 43;
		if (p.scene() != null) {
			PresetPreview.draw(g, p.scene(), x + 7, y + 5);
			tx = x + 71;
		} else {
			Render2D.roundRect(g, x + 9, y + 8, 24, 24, 7, Theme.ELEVATED);
			Font2D.ICON.icon(g, p.icon(), x + 21, y + 20, 10, 0, Theme.ACCENT);
		}
		Font2D.BOLD.draw(g, Font2D.BOLD.ellipsis(p.title(), 8.5f, bx - tx - 8), tx, y + 15, 8.5f, Theme.TEXT);
		Font2D.MEDIUM.draw(g, Font2D.MEDIUM.ellipsis(p.hint(), 7, bx - tx - 8), tx, y + 27, 7, Theme.MUTED);
		Render2D.roundRect(g, bx, y + 11, 72, 18, 9, ARGB.srgbLerp(t, Theme.ELEVATED, Theme.ACCENT));
		Font2D.MEDIUM.drawCentered(g, done > 0 ? "Готово" : "Применить", bx + 36, y + 20, 7, ARGB.srgbLerp(t, Theme.TEXT, Theme.ON_ACCENT));
		areas.add(new Area(x, y, w, ROW, true, () -> {
			p.use();
			applied = p;
			appliedAt = System.currentTimeMillis();
		}, null));
		return ROW;
	}

	void panel(GuiGraphicsExtractor g, float x, float y, float w, float h) {
		Render2D.roundRect(g, x, y, w, h, 10, Theme.CARD);
		Render2D.border(g, x, y, w, h, 10, Theme.BORDER);
	}

	private float card(GuiGraphicsExtractor g, Module m, float x, float y, float w) {
		float ex = anim(m.id + "#e").update(EXPANDED.contains(m) ? 1 : 0, 0.22f), on = anim(m.id + "#s").update(m.enabled ? 1 : 0, 0.25f);
		float h = ex > 0.01f ? ROW + settingsHeight(m, w - 28) * ex : ROW;
		if (y >= listBottom || y + h <= listTop) return h;
		boolean hover = !closing && inside(x, y, w, ROW) && mouseY >= listTop && mouseY < listBottom;
		float hv = anim(m.id + "#h").update(hover ? 1 : 0, 0.3f);
		Render2D.roundRect(g, x, y, w, h, 10, ARGB.srgbLerp(hv, Theme.CARD, Theme.CARD_HOVER));
		Render2D.border(g, x, y, w, h, 10, Theme.BORDER);
		Render2D.roundRect(g, x + 9, y + 8, 24, 24, 7, Theme.ELEVATED);
		Render2D.roundRect(g, x + 9, y + 8, 24, 24, 7, Render2D.alpha(Theme.ACCENT, on * 0.16f));
		Font2D.ICON.icon(g, m.icon, x + 21, y + 20, 10, 0, ARGB.srgbLerp(on, Theme.MUTED, Theme.ACCENT));
		float tx = x + 43;
		Font2D.BOLD.draw(g, m.name, tx, y + 15, 8.5f, Theme.TEXT);
		String c = m.category.title;
		float cw = Font2D.MEDIUM.width(c, 6) + 9, nx = tx + Font2D.BOLD.width(m.name, 8.5f) + 6;
		if ((!query.isEmpty() || selected == null) && nx + cw < x + w - 62) {
			Render2D.roundRect(g, nx, y + 10, cw, 10, 5, Theme.ELEVATED);
			Font2D.MEDIUM.draw(g, c, nx + 4.5f, y + 15, 6, Theme.MUTED);
		}
		Font2D.MEDIUM.draw(g, Font2D.MEDIUM.ellipsis(m.description, 7, w - 104), tx, y + 27, 7, Theme.MUTED);
		Font2D.ICON.icon(g, Icons.CHEVRON, x + w - 54, y + ROW / 2, 9, ex * Mth.HALF_PI, ARGB.srgbLerp(Math.max(hv, ex), Theme.DIM, Theme.MUTED));
		toggle(g, x + w - 38, y + 13.5f, 26, 13, on);
		areas.add(new Area(x + w - 44, y, 44, ROW, true, m::toggle, m::toggle));
		areas.add(new Area(x, y, w - 44, ROW, true, () -> {
			if (!EXPANDED.remove(m)) EXPANDED.add(m);
		}, m::toggle));
		if (ex > 0.01f) {
			g.enableScissor((int) x, (int) (y + ROW), (int) (x + w), (int) (y + h));
			Render2D.rect(g, x + 12, y + ROW, w - 24, 0.5f, Theme.BORDER);
			Render2D.push(ex);
			float sy = y + ROW + 5;
			if (hasPreview(m)) {
				if (sy < listBottom && sy + 48 > listTop) preview(g, m, x + 14, sy, w - 28);
				sy += 52;
			}
			boolean active = ex > 0.9f;
			for (Setting<?> s : m.settings) if (!s.hidden) sy += setting(g, s, x + 14, sy, w - 28, active);
			bind(g, m, x + 14, sy, w - 28, active);
			Render2D.pop();
			g.disableScissor();
		}
		return h;
	}

	private boolean hasPreview(Module m) {
		return m == Modules.CROSSHAIR || m == Modules.HITMARKER;
	}

	private void preview(GuiGraphicsExtractor g, Module m, float x, float y, float w) {
		long now = System.currentTimeMillis();
		float width = (w - 5) / 2;
		for (int i = 0; i < 2; i++) {
			float left = x + i * (width + 5), cx = left + width / 2;
			Render2D.roundRect(g, left, y, width, 48, 7, i == 0 ? 0xFF18243A : 0xFFB7D6E9);
			if (m == Modules.CROSSHAIR) Modules.CROSSHAIR.preview(g, cx, y + 24, now);
			else Modules.HITMARKER.preview(g, cx, y + 24, now);
		}
	}

	private float settingsHeight(Module m, float w) {
		return (hasPreview(m) ? 57 : 5) + (float) m.settings.stream().filter(s -> !s.hidden).mapToDouble(s -> height(s, w)).sum() + 20 + 7;
	}

	private float height(Setting<?> s, float w) {
		if (s instanceof ModeSetting mode && !segmented(mode, w)) return 25 + chips(null, mode, 0, 0, w, false);
		return s instanceof NumSetting || s instanceof ColorSetting ? 30 : 20;
	}

	private float setting(GuiGraphicsExtractor g, Setting<?> s, float x, float y, float w, boolean active) {
		float h = height(s, w);
		float hv = anim(s).update(active && inside(x - 4, y, w + 8, h) ? 1 : 0, 0.3f);
		Font2D.MEDIUM.draw(g, s.name, x, y + 10, 7.5f, ARGB.srgbLerp(hv, Theme.MUTED, Theme.TEXT));
		switch (s) {
			case BoolSetting b -> {
				toggle(g, x + w - 20, y + 4.5f, 20, 11, anim(b.name + System.identityHashCode(b)).update(b.on() ? 1 : 0, 0.25f));
				if (active) areas.add(new Area(x - 4, y, w + 8, h, true, b::toggle, null));
			}
			case ModeSetting mode -> mode(g, mode, x, y, w, active);
			case NumSetting n -> {
				Font2D.BOLD.drawRight(g, n.text(), x + w, y + 10, 7.5f, Theme.TEXT);
				float p = anim(n.name + System.identityHashCode(n)).update((float) n.progress(), 0.3f), ty = y + 22;
				float grow = anim("k" + System.identityHashCode(n)).update(dragging != null && dragging.owner == n ? 1 : hv * 0.5f, 0.3f), r = 4 + grow * 1.3f;
				Render2D.roundRect(g, x, ty - 1.5f, w, 3, 1.5f, Theme.OFF);
				Render2D.roundRect(g, x, ty - 1.5f, Math.max(3, w * p), 3, 1.5f, Theme.ACCENT);
				knob(g, x + w * p, ty, r, Theme.TEXT);
				if (active) slider(n, x, ty - 7, w, v -> n.set(n.min + v * (n.max - n.min)));
			}
			case ColorSetting c -> {
				Render2D.circle(g, x + w - 5, y + 10, 4.5f, 0xFF000000 | c.rgb());
				float ty = y + 22;
				int steps = 40;
				Render2D.circle(g, x + 2, ty, 2, 0xFF000000 | Mth.hsvToRgb(0, 0.7f, 1));
				Render2D.circle(g, x + w - 2, ty, 2, 0xFF000000 | Mth.hsvToRgb(1, 0.7f, 1));
				for (int i = 0; i < steps; i++) Render2D.rect(g, x + 2 + (w - 4) * i / steps, ty - 2, (w - 4) / steps, 4, 0xFF000000 | Mth.hsvToRgb((float) i / steps, 0.7f, 1));
				knob(g, x + w * c.get(), ty, 5, Theme.TEXT);
				Render2D.circle(g, x + w * c.get(), ty, 3.3f, 0xFF000000 | c.rgb());
				if (active) slider(c, x, ty - 7, w, v -> c.set((float) v));
			}
			case TextSetting text -> {
				field(g, text, "", x + w * 0.32f, y + 3, w * 0.68f, 14);
				if (active) areas.add(new Area(x - 4, y, w + 8, h, true, () -> type(text, null), () -> text.set("")));
			}
			default -> {
			}
		}
		return h;
	}

	void type(TextSetting text, @Nullable Runnable action) {
		typing = text;
		submit = action;
	}

	void field(GuiGraphicsExtractor g, TextSetting text, String hint, float x, float y, float w, float h) {
		boolean focus = typing == text;
		float size = h > 16 ? 7.5f : 6.5f;
		String v = focus ? text.get() : Font2D.MEDIUM.ellipsis(text.get(), size, w - 14);
		while (Font2D.MEDIUM.width(v, size) > w - 14) v = v.substring(1);
		Render2D.roundRect(g, x, y, w, h, 7, Theme.FIELD);
		Render2D.border(g, x, y, w, h, 7, focus ? Theme.ACCENT : Theme.BORDER);
		Font2D.MEDIUM.draw(g, v.isEmpty() && !focus ? hint : v, x + 7, y + h / 2, size, v.isEmpty() ? Theme.DIM : focus ? Theme.TEXT : Theme.MUTED);
		if (focus) Render2D.rect(g, x + 7.5f + Font2D.MEDIUM.width(v, size), y + h / 2 - 4, 0.8f, 8, Theme.ACCENT);
	}

	private static float segment(ModeSetting mode) {
		float seg = 0;
		for (String s : mode.modes) seg = Math.max(seg, Font2D.MEDIUM.width(s, 6.5f) + 14);
		return seg;
	}

	private static boolean segmented(ModeSetting mode, float w) {
		return mode.modes.size() <= 3 && segment(mode) * mode.modes.size() <= w * 0.6f;
	}

	private void selectMode(ModeSetting mode, String value) {
		mode.set(value);
		Modules.HIT_SOUND.preview(mode);
	}

	private void mode(GuiGraphicsExtractor g, ModeSetting mode, float x, float y, float w, boolean active) {
		if (!segmented(mode, w)) {
			chips(g, mode, x, y + 21, w, active);
			return;
		}
		List<String> modes = mode.modes;
		float seg = segment(mode), sy = y + 3, sh = 14, total = seg * modes.size(), sx = x + w - total, pos = anim("m" + System.identityHashCode(mode)).update(mode.index(), 0.3f);
		Render2D.roundRect(g, sx, sy, total, sh, 7, Theme.FIELD);
		Render2D.roundRect(g, sx + 1.5f + pos * seg, sy + 1.5f, seg - 3, sh - 3, 5.5f, Theme.ELEVATED);
		for (int i = 0; i < modes.size(); i++) {
			String value = modes.get(i);
			Font2D.MEDIUM.drawCentered(g, value, sx + seg * i + seg / 2, sy + sh / 2, 6.5f, ARGB.srgbLerp(Math.clamp(1 - Math.abs(pos - i), 0, 1), Theme.MUTED, Theme.TEXT));
			if (active) areas.add(new Area(sx + seg * i, sy, seg, sh, true, () -> selectMode(mode, value), null));
		}
	}

	private float chips(@Nullable GuiGraphicsExtractor g, ModeSetting mode, float x, float y, float w, boolean active) {
		float cx = 0, cy = 0;
		for (int i = 0; i < mode.modes.size(); i++) {
			String value = mode.modes.get(i);
			float cw = Font2D.MEDIUM.width(value, 6.5f) + 14;
			if (cx > 0 && cx + cw > w) {
				cx = 0;
				cy += CHIP + 4;
			}
			if (g != null) {
				float sel = anim("c" + i + System.identityHashCode(mode)).update(mode.index() == i ? 1 : 0, 0.3f);
				float hv = anim("h" + i + System.identityHashCode(mode)).update(active && inside(x + cx, y + cy, cw, CHIP) ? 1 : 0, 0.3f);
				Render2D.roundRect(g, x + cx, y + cy, cw, CHIP, CHIP / 2, ARGB.srgbLerp(hv, Theme.FIELD, Theme.ELEVATED));
				Render2D.roundRect(g, x + cx, y + cy, cw, CHIP, CHIP / 2, Render2D.alpha(Theme.ACCENT, sel * 0.2f));
				Font2D.MEDIUM.drawCentered(g, value, x + cx + cw / 2, y + cy + CHIP / 2, 6.5f, ARGB.srgbLerp(sel, ARGB.srgbLerp(hv, Theme.MUTED, Theme.TEXT), Theme.ACCENT));
				if (active) areas.add(new Area(x + cx, y + cy, cw, CHIP, true, () -> selectMode(mode, value), null));
			}
			cx += cw + 4;
		}
		return cy + CHIP;
	}

	private void bind(GuiGraphicsExtractor g, Module m, float x, float y, float w, boolean active) {
		boolean listen = binding == m;
		Font2D.MEDIUM.draw(g, "Клавиша", x, y + 10, 7.5f, Theme.MUTED);
		String v = listen ? "Нажми клавишу" : m.key == -1 ? "Нет" : InputConstants.Type.KEYBOARD.getOrCreate(m.key).getDisplayName().getString();
		float vw = Font2D.MEDIUM.width(v, 6.5f) + 24, sx = x + w - vw, sy = y + 3;
		float pulse = listen ? 0.5f + 0.5f * Mth.sin(System.currentTimeMillis() % 100_000 / 150f) : 0;
		Render2D.roundRect(g, sx, sy, vw, 14, 7, Theme.FIELD);
		Render2D.border(g, sx, sy, vw, 14, 7, listen ? Render2D.alpha(Theme.ACCENT, 0.35f + 0.65f * pulse) : Theme.BORDER);
		Font2D.ICON.icon(g, Icons.KEYBOARD, sx + 9.5f, sy + 7, 7.5f, 0, listen ? Theme.ACCENT : Theme.DIM);
		Font2D.MEDIUM.draw(g, v, sx + 17, sy + 7, 6.5f, listen ? Theme.ACCENT : m.key == -1 ? Theme.DIM : Theme.TEXT);
		if (active) areas.add(new Area(x - 4, y, w + 8, 20, true, () -> binding = m, () -> m.key = -1));
	}

	void toggle(GuiGraphicsExtractor g, float x, float y, float w, float h, float t) {
		Render2D.shadow(g, x, y, w, h, h * 0.6f, Render2D.alpha(Theme.ACCENT, t * 0.55f));
		Render2D.roundRect(g, x, y, w, h, h / 2, ARGB.srgbLerp(t, Theme.OFF, Theme.ACCENT));
		float r = h / 2 - 2, kx = x + h / 2 + (w - h) * t;
		Render2D.shadow(g, kx - r, y + 2.5f, r * 2, r * 2, 1.5f, 0x4D000000);
		Render2D.circle(g, kx, y + h / 2, r, ARGB.srgbLerp(t, 0xFFB4BAC4, 0xFFFFFFFF));
	}

	private void knob(GuiGraphicsExtractor g, float cx, float cy, float r, int color) {
		Render2D.shadow(g, cx - r, cy - r + 0.8f, r * 2, r * 2, 2, 0x66000000);
		Render2D.circle(g, cx, cy, r, color);
	}

	private void slider(Object owner, float x, float y, float w, DoubleConsumer set) {
		Slider s = new Slider(owner, x, w, set);
		areas.add(new Area(x - 5, y, w + 10, 14, true, () -> {
			dragging = s;
			s.apply(mouseX);
		}, null));
	}

	Anim anim(Object key) {
		return ANIMS.computeIfAbsent(key, k -> new Anim(0));
	}

	boolean inside(float x, float y, float w, float h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (closing) return true;
		typing = null;
		mouseX = (float) event.x() / scale;
		mouseY = (float) event.y() / scale;
		for (Area a : areas.reversed()) {
			if (!a.hit(mouseX, mouseY) || a.inList && (mouseY < listTop || mouseY >= listBottom)) continue;
			Runnable action = event.isRightMouse() ? a.right : event.isLeftMouse() ? a.left : null;
			if (action != null) action.run();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null) dragging.apply(event.x() / scale);
		return dragging != null;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		return false;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (page == Page.TEAM && query.isEmpty() && team.scroll((float) scrollY * 24)) return true;
		scrollTarget -= (float) scrollY * 36;
		scrolled = System.currentTimeMillis();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (closing) return true;
		if (binding != null) {
			binding.key = key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_BACKSPACE || key == InputConstants.KEY_DELETE ? -1 : key;
			binding = null;
		} else if (typing != null) {
			String text = typing.get();
			if (key == InputConstants.KEY_BACKSPACE) typing.set(event.hasControlDown() || text.isEmpty() ? "" : text.substring(0, text.offsetByCodePoints(text.length(), -1)));
			else if (event.isPaste()) typing.set(text + minecraft.keyboardHandler.getClipboard());
			else if (event.isConfirmation() && submit != null) submit.run();
			else if (event.isEscape() || event.isConfirmation()) typing = null;
		} else if (key == InputConstants.KEY_ESCAPE) {
			if (query.isEmpty()) onClose();
			query = "";
		} else if (key == InputConstants.KEY_BACKSPACE && !query.isEmpty()) {
			query = event.hasControlDown() ? "" : query.substring(0, query.length() - 1);
		} else if (UtyaClient.menuKey().matches(event) && query.isEmpty()) {
			onClose();
		} else return false;
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (typing == null && page == Page.TEAM && query.isEmpty() && !closing) team.focus();
		if (typing != null) typing.set(typing.get() + Character.toString(event.codepoint()));
		if (closing || typing != null || binding != null || Character.isISOControl(event.codepoint()) || query.length() > 24) return false;
		query += Character.toString(event.codepoint());
		scrollTarget = 0;
		return true;
	}

	@Override
	public void onClose() {
		if (closing) return;
		closing = true;
		binding = null;
		Config.save();
	}

	record Area(float x, float y, float w, float h, boolean inList, @Nullable Runnable left, @Nullable Runnable right) {
		boolean hit(float mx, float my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private record Slider(Object owner, float x, float w, DoubleConsumer set) {
		void apply(double mx) {
			set.accept(Math.clamp((mx - x) / w, 0, 1));
		}
	}

}
