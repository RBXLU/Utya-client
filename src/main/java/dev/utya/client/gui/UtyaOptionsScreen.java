package dev.utya.client.gui;

import dev.utya.client.mixin.OptionInstanceAccessor;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.telemetry.TelemetryInfoScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class UtyaOptionsScreen extends UiScreen {
	private static final float W = 500, H = 316, SIDE = 134, PAD = 16, TAB = 22;
	private static int selected;

	private final Screen parent;
	private final Options options;
	private final Map<OptionInstance<?>, Double> pending = new HashMap<>();
	private final Anim scroll = new Anim(0), indicator = new Anim(-1);
	private List<Section> sections = List.of();
	private float scrollTarget, listTop, listBottom;
	private long switched;

	public UtyaOptionsScreen(Screen parent, Options options) {
		super(Component.translatable("options.title"), W + 16, H + 16);
		this.parent = parent;
		this.options = options;
	}

	@Override
	protected void init() {
		super.init();
		Options o = options;
		List<Row> sound = new ArrayList<>();
		for (SoundSource source : SoundSource.values()) sound.add(new Opt(o.getSoundSourceOptionInstance(source)));
		sound.add(new Opt(o.showSubtitles()));
		sound.add(new Link(Icons.VOLUME, "Устройство и остальное", "Выбор динамиков, музыка, тосты", () -> new SoundOptionsScreen(this, o)));
		List<Row> other = new ArrayList<>(List.of(
			new Link(Icons.SHIRT, "Скин", "Части скина и основная рука", () -> new SkinCustomizationScreen(this, o)),
			new Link(Icons.LANGUAGES, "Язык", "Язык игры и шрифт", () -> new LanguageSelectScreen(this, o, minecraft.getLanguageManager())),
			new Link(Icons.PACKAGE, "Ресурс-паки", "Текстуры, звуки и шрифты", this::packs),
			new Link(Icons.ACCESS, "Доступность", "Субтитры, контраст, эффекты экрана", () -> new AccessibilityOptionsScreen(this, o)),
			new Link(Icons.GLOBE, "Онлайн", "Realms, друзья и сервера", () -> new OnlineOptionsScreen(this, o))));
		if (minecraft.allowsTelemetry()) other.add(new Link(Icons.SHIELD, "Телеметрия", "Какие данные получает Mojang", () -> new TelemetryInfoScreen(this, o)));
		other.add(new Link(Icons.INFO, "Авторы и лицензии", "Кто сделал игру", () -> new CreditsAndAttributionScreen(this)));
		sections = List.of(
			new Section("Основное", "Самое нужное на одном экране", Icons.SLIDERS, List.of(new Opt(o.fov()), new Opt(o.sensitivity()), new Opt(o.guiScale()),
				new Opt(o.gamma()), new Opt(o.getSoundSourceOptionInstance(SoundSource.MASTER)), new Opt(o.bobView()))),
			new Section("Графика", "Дальность, FPS и качество картинки", Icons.MONITOR, List.of(new Opt(o.renderDistance()), new Opt(o.framerateLimit()),
				new Opt(o.enableVsync()), new Opt(o.fullscreen()), new Opt(o.graphicsPreset()), new Opt(o.particles()), new Opt(o.cloudStatus()),
				new Opt(o.entityShadows()), new Opt(o.ambientOcclusion()),
				new Link(Icons.MONITOR, "Все настройки графики", "Мипмапы, фильтрация, анимации", () -> new VideoSettingsScreen(this, minecraft, o)))),
			new Section("Звук", "Громкость по категориям", Icons.VOLUME, sound),
			new Section("Управление", "Мышь, прыжки, присед и бег", Icons.MOUSE, List.of(new Opt(o.invertMouseY()), new Opt(o.toggleSprint()),
				new Opt(o.toggleCrouch()), new Opt(o.autoJump()), new Opt(o.mouseWheelSensitivity()),
				new Link(Icons.KEYBOARD, "Клавиши", "Назначить кнопки на действия", () -> new KeyBindsScreen(this, o)),
				new Link(Icons.MOUSE, "Все настройки управления", "Мышь и прочее", () -> new ControlsScreen(this, o)))),
			new Section("Чат", "Видимость, размер и прозрачность", Icons.CHAT, List.of(new Opt(o.chatVisibility()), new Opt(o.chatColors()),
				new Opt(o.chatLinks()), new Opt(o.chatOpacity()), new Opt(o.textBackgroundOpacity()), new Opt(o.chatScale()), new Opt(o.chatWidth()),
				new Link(Icons.CHAT, "Все настройки чата", "Высота, задержка, фильтры", () -> new ChatOptionsScreen(this, o)))),
			new Section("Прочее", "Скин, язык, ресурс-паки и другое", Icons.PACKAGE, other));
	}

	private Screen packs() {
		return new PackSelectionScreen(minecraft.getResourcePackRepository(), repo -> {
			options.updateResourcePacks(repo);
			minecraft.gui.setScreen(this);
		}, minecraft.getResourcePackDirectory(), Component.translatable("resourcePack.title"));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		if (minecraft.level == null) extractPanorama(g);
		extractBlurredBackground(g);
		g.fill(0, 0, width, height, ARGB.multiplyAlpha(0x8C07080B, open.get()));
	}

	@Override
	protected void draw(GuiGraphicsExtractor g) {
		float t = open.get(), x = Math.round((vw - W) / 2), y = Math.round((vh - H) / 2), k = 0.96f + 0.04f * t;
		g.pose().pushMatrix();
		g.pose().translate(vw / 2, vh / 2 + (1 - t) * 10);
		g.pose().scale(k, k);
		g.pose().translate(-vw / 2, -vh / 2);
		Render2D.push(t);
		Render2D.shadow(g, x, y + 6, W, H, 24, 0x99000000);
		Render2D.roundRect(g, x, y, W, H, 14, Theme.PANEL);
		sidebar(g, x, y);
		Section s = sections.get(selected);
		float cx = x + SIDE + PAD, cw = W - SIDE - PAD * 2;
		Font2D.BOLD.draw(g, s.title, cx, y + 24, 12.5f, Theme.TEXT);
		Font2D.MEDIUM.draw(g, s.sub, cx, y + 37, 7, Theme.DIM);
		float close = hover("close", x + W - 38, y + 14, 24, 24);
		Render2D.roundRect(g, x + W - 38, y + 14, 24, 24, 8, Render2D.alpha(Theme.ELEVATED, close));
		Font2D.ICON.icon(g, Icons.CLOSE, x + W - 26, y + 26, 9, close * Mth.HALF_PI, ARGB.srgbLerp(close, Theme.MUTED, Theme.TEXT));
		click(x + W - 38, y + 14, 24, 24, this::onClose);
		list(g, s, cx, y + 54, cw + 8, H - 64);
		Render2D.border(g, x, y, W, H, 14, Theme.BORDER);
		Render2D.pop();
		g.pose().popMatrix();
	}

	private void sidebar(GuiGraphicsExtractor g, float x, float y) {
		Render2D.roundRect(g, x, y, SIDE, H, 14, Theme.SIDEBAR);
		Render2D.rect(g, x + SIDE - 14, y, 14, H, Theme.SIDEBAR);
		Render2D.rect(g, x + SIDE, y, 0.5f, H, Theme.BORDER);
		Render2D.roundRect(g, x + 14, y + 14, 28, 28, 9, Render2D.alpha(Theme.ACCENT, 0.14f));
		Font2D.ICON.icon(g, Icons.SETTINGS, x + 28, y + 28, 12, (System.currentTimeMillis() % 12000) / 12000f * Mth.TWO_PI, Theme.ACCENT);
		Font2D.BOLD.draw(g, "Настройки", x + 49, y + 23, 10, Theme.TEXT);
		Font2D.MEDIUM.draw(g, "Minecraft " + SharedConstants.getCurrentVersion().name(), x + 49, y + 34, 7, Theme.DIM);
		Font2D.BOLD.draw(g, "РАЗДЕЛЫ", x + 16, y + 59, 5.5f, Theme.DIM);
		float top = y + 67, target = top + selected * (TAB + 2);
		if (indicator.get() < 0) indicator.set(target);
		float iy = indicator.update(target, 0.22f);
		Render2D.roundRect(g, x + 8, iy, SIDE - 16, TAB, 7, Theme.ELEVATED);
		Render2D.roundRect(g, x + 8, iy + 6, 2.5f, TAB - 12, 1.25f, Theme.ACCENT);
		for (int i = 0; i < sections.size(); i++) {
			Section s = sections.get(i);
			float ty = top + i * (TAB + 2), hv = i == selected ? 0 : hover(s, x + 8, ty, SIDE - 16, TAB), a = anim(s.title).update(i == selected ? 1 : 0, 0.25f);
			Render2D.roundRect(g, x + 8, ty, SIDE - 16, TAB, 7, Render2D.alpha(Theme.CARD, hv));
			Font2D.ICON.icon(g, s.icon, x + 21, ty + TAB / 2, 9, 0, ARGB.srgbLerp(a, ARGB.srgbLerp(hv, Theme.DIM, Theme.MUTED), Theme.ACCENT));
			Font2D.MEDIUM.draw(g, s.title, x + 33, ty + TAB / 2, 7.5f, ARGB.srgbLerp(Math.max(a, hv * 0.7f), Theme.MUTED, Theme.TEXT));
			int index = i;
			click(x + 8, ty, SIDE - 16, TAB, () -> {
				selected = index;
				scrollTarget = 0;
				scroll.set(0);
				switched = System.currentTimeMillis();
			});
		}
		Font2D.MEDIUM.draw(g, "Esc — назад", x + 16, y + H - 15, 6.5f, Theme.DIM);
	}

	private void list(GuiGraphicsExtractor g, Section s, float x, float y, float w, float h) {
		listTop = y;
		listBottom = y + h;
		g.enableScissor((int) x - 4, (int) y, (int) (x + w + 4), (int) (y + h));
		float offset = scroll.update(scrollTarget, 0.25f), cy = y - offset;
		for (int i = 0; i < s.rows.size(); i++) {
			float e = Anim.since(Math.max(switched, opened) + i * 25L, 320);
			Render2D.push(e);
			cy += row(g, s.rows.get(i), x, cy + (1 - e) * 10, w - 8) + 6;
			Render2D.pop();
		}
		g.disableScissor();
		float content = cy + offset - y - 6, max = Math.max(0, content - h);
		scrollTarget = Math.clamp(scrollTarget, 0, max);
		if (max > 0) {
			float th = Math.max(24, h * h / content), ty = y + (h - th) * Math.clamp(offset / max, 0, 1);
			Render2D.roundRect(g, x + w - 3, ty, 3, th, 1.5f, 0xFF3A3F49);
		}
	}

	private float row(GuiGraphicsExtractor g, Row row, float x, float y, float w) {
		if (row instanceof Link link) return link(g, link, x, y, w);
		OptionInstance<?> o = ((Opt) row).option;
		boolean slider = o.values() instanceof OptionInstance.SliderableValueSet<?> && !(o.values() instanceof OptionInstance.SliderableEnum<?>);
		float h = slider ? 40 : 30, t = clipped(x, y, w, h) ? hover(o, x, y, w, h) : 0;
		Render2D.roundRect(g, x, y, w, h, 9, ARGB.srgbLerp(t, Theme.CARD, Theme.CARD_HOVER));
		Render2D.border(g, x, y, w, h, 9, Theme.BORDER);
		Font2D.MEDIUM.draw(g, Font2D.MEDIUM.ellipsis(o.toString(), 7.5f, w * 0.55f), x + 14, y + 15, 7.5f, Theme.TEXT);
		if (o.get() instanceof Boolean on) {
			toggle(g, o.toString() + "#t", x + w - 36, y + 9, on);
			area(x, y, w, h, () -> flip(o));
		} else if (slider) {
			slider(g, o, x + 14, y, w - 28);
		} else {
			stepper(g, o, x + w - 14, y + h / 2);
		}
		return h;
	}

	@SuppressWarnings("unchecked")
	private static <T> void flip(OptionInstance<T> o) {
		((OptionInstance<Boolean>) o).set(!(Boolean) o.get());
	}

	private <T> void slider(GuiGraphicsExtractor g, OptionInstance<T> o, float x, float y, float w) {
		OptionInstance.SliderableValueSet<T> set = (OptionInstance.SliderableValueSet<T>) o.values();
		double v = pending.getOrDefault(o, set.toSliderValue(o.get()));
		float ty = y + 29, fill = (float) (w * v), hv = anim(o.toString() + "#k").update(inside(x - 4, ty - 7, w + 8, 14) || pending.containsKey(o) ? 1 : 0, 0.3f);
		Font2D.MEDIUM.drawRight(g, text(o, set.fromSliderValue(v)), x + w, y + 15, 7, Theme.MUTED);
		Render2D.roundRect(g, x, ty - 2, w, 4, 2, Theme.OFF);
		Render2D.roundRect(g, x, ty - 2, Math.max(fill, 4), 4, 2, Theme.ACCENT);
		Render2D.shadow(g, x + fill - 4.5f, ty - 4, 9, 9, 3, 0x66000000);
		Render2D.circle(g, x + fill, ty, 4.5f + hv, 0xFFFFFFFF);
		if (clipped(x, ty - 7, w, 14)) drag(x, ty - 7, w, 14, nv -> pending.put(o, nv), () -> {
			Double p = pending.remove(o);
			if (p != null) o.set(set.fromSliderValue(p));
		});
	}

	private <T> void stepper(GuiGraphicsExtractor g, OptionInstance<T> o, float right, float cy) {
		String value = text(o, o.get());
		float sw = Math.max(70, Font2D.MEDIUM.width(value, 7) + 34), sx = right - sw;
		Render2D.roundRect(g, sx, cy - 9, sw, 18, 9, Theme.ELEVATED);
		Font2D.MEDIUM.drawCentered(g, Font2D.MEDIUM.ellipsis(value, 7, sw - 30), sx + sw / 2, cy, 7, Theme.TEXT);
		float l = hover(o.toString() + "#l", sx, cy - 9, sw / 2, 18), r = hover(o.toString() + "#r", sx + sw / 2, cy - 9, sw / 2, 18);
		Font2D.ICON.icon(g, Icons.LEFT, sx + 9, cy, 7, 0, ARGB.srgbLerp(l, Theme.DIM, Theme.ACCENT));
		Font2D.ICON.icon(g, Icons.CHEVRON, sx + sw - 9, cy, 7, 0, ARGB.srgbLerp(r, Theme.DIM, Theme.ACCENT));
		area(sx, cy - 9, sw / 2, 18, () -> cycle(o, -1));
		area(sx + sw / 2, cy - 9, sw / 2, 18, () -> cycle(o, 1));
	}

	private static <T> void cycle(OptionInstance<T> o, int dir) {
		List<T> values = o.values() instanceof OptionInstance.SliderableEnum<T> e ? e.values() : ((OptionInstance.CycleableValueSet<T>) o.values()).valueListSupplier().getSelectedList();
		o.set(values.get(Math.floorMod(values.indexOf(o.get()) + dir, values.size())));
	}

	private static <T> String text(OptionInstance<T> o, T value) {
		String full = ((OptionInstanceAccessor) (Object) o).utya$text().apply(value).getString(), caption = o.toString();
		return full.startsWith(caption + ": ") ? full.substring(caption.length() + 2) : full;
	}

	private float link(GuiGraphicsExtractor g, Link link, float x, float y, float w) {
		float h = 38, t = clipped(x, y, w, h) ? hover(link, x, y, w, h) : 0;
		Render2D.roundRect(g, x, y, w, h, 9, ARGB.srgbLerp(t, Theme.CARD, Theme.CARD_HOVER));
		Render2D.border(g, x, y, w, h, 9, ARGB.srgbLerp(t, Theme.BORDER, Render2D.alpha(Theme.ACCENT, 0.35f)));
		Render2D.roundRect(g, x + 9, y + 7, 24, 24, 7, ARGB.srgbLerp(t, Theme.ELEVATED, Render2D.alpha(Theme.ACCENT, 0.18f)));
		Font2D.ICON.icon(g, link.icon, x + 21, y + 19, 9.5f, 0, ARGB.srgbLerp(t, Theme.MUTED, Theme.ACCENT));
		Font2D.BOLD.draw(g, link.title, x + 42, y + 14, 8, Theme.TEXT);
		Font2D.MEDIUM.draw(g, link.sub, x + 42, y + 26, 6.5f, Theme.DIM);
		Font2D.ICON.icon(g, Icons.ARROW, x + w - 16 + t * 3, y + h / 2, 8.5f, 0, ARGB.srgbLerp(t, Theme.DIM, Theme.ACCENT));
		area(x, y, w, h, () -> minecraft.gui.setScreen(link.screen.get()));
		return h;
	}

	private boolean clipped(float x, float y, float w, float h) {
		return y + h > listTop && y < listBottom && inside(x, Math.max(y, listTop), w, Math.min(y + h, listBottom) - Math.max(y, listTop));
	}

	private void area(float x, float y, float w, float h, Runnable action) {
		float top = Math.max(y, listTop), bottom = Math.min(y + h, listBottom);
		if (bottom > top) click(x, top, w, bottom - top, action);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		scrollTarget -= (float) scrollY * 36;
		return true;
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public void removed() {
		options.save();
	}

	private record Section(String title, String sub, char icon, List<Row> rows) {
	}

	private sealed interface Row permits Opt, Link {
	}

	private record Opt(OptionInstance<?> option) implements Row {
	}

	private record Link(char icon, String title, String sub, Supplier<Screen> screen) implements Row {
	}
}
