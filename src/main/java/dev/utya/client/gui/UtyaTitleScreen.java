package dev.utya.client.gui;

import dev.utya.client.modules.HitSound;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Utya;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class UtyaTitleScreen extends UiScreen {
	private static final List<Server> SERVERS = List.of(
		new Server(new ServerData("Hypixel", "mc.hypixel.net", ServerData.Type.OTHER), "Bed Wars, SkyWars, Duels", 0xFFFFB020),
		new Server(new ServerData("DexLand", "mc.dexland.org", ServerData.Type.OTHER), "Bed Wars, выживание", 0xFF35D0BA));
	private static final Map<ServerData, Long> PINGED = new HashMap<>();
	private static final float ITEM = 26, GAP = 5, COLUMN = 172;

	private final ServerStatusPinger pinger = new ServerStatusPinger();
	private long quacked;

	public UtyaTitleScreen() {
		super(Component.translatable("narrator.screen.title"), 420, 240);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void init() {
		super.init();
		for (Server s : SERVERS) if (System.currentTimeMillis() - PINGED.getOrDefault(s.data, 0L) > 30000) ping(s.data);
	}

	private void ping(ServerData data) {
		data.setState(ServerData.State.PINGING);
		data.players = null;
		PINGED.put(data, System.currentTimeMillis());
		Thread.startVirtualThread(() -> {
			try {
				pinger.pingServer(data, () -> {}, () -> data.setState(ServerData.State.SUCCESSFUL), EventLoopGroupHolder.remote(minecraft.options.useNativeTransport()));
			} catch (Exception e) {
				data.setState(ServerData.State.UNREACHABLE);
			}
		});
	}

	@Override
	public void tick() {
		pinger.tick();
	}

	@Override
	public void removed() {
		pinger.removeAll();
		PINGED.entrySet().removeIf(e -> e.getKey().state() == ServerData.State.PINGING);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		extractPanorama(g);
		g.fill(0, 0, width, height, 0x5008090C);
		g.pose().pushMatrix();
		g.pose().translate(0, height).rotate(-Mth.HALF_PI);
		g.fillGradient(0, 0, height, width * 3 / 5, 0xB8050608, 0);
		g.pose().popMatrix();
		g.fillGradient(0, height / 2, width, height, 0, 0x8C050608);
	}

	@Override
	protected void draw(GuiGraphicsExtractor g) {
		float x = Math.max(22, vw * 0.07f), top = Math.round(vh / 2 - 108);
		boolean online = minecraft.allowsMultiplayer();
		logo(g, x, top);
		float y = top + 62;
		item(g, 1, x, y, Icons.SERVER, "Сетевая игра", online, true, () -> minecraft.gui.setScreen(minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)));
		item(g, 2, x, y += ITEM + GAP, Icons.PLAY, "Одиночная игра", true, false, () -> minecraft.gui.setScreen(new SelectWorldScreen(this)));
		item(g, 3, x, y += ITEM + GAP, Icons.LAYERS, "Модули клиента", true, false, () -> minecraft.gui.setScreen(new ClickGui(this)));
		item(g, 4, x, y += ITEM + GAP, Icons.SETTINGS, "Настройки", true, false, () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options)));
		item(g, 5, x, y + ITEM + GAP, Icons.POWER, "Выход", true, false, () -> minecraft.getReportingContext().draftReportHandled(minecraft, this, minecraft::stop, true));
		float cw = Math.min(204, vw - x * 2 - COLUMN - 28);
		if (cw >= 158) servers(g, vw - x - cw, Math.round(vh / 2 - 82), cw, online);
		corner(g, x);
	}

	private void logo(GuiGraphicsExtractor g, float x, float y) {
		Render2D.push(appear(0));
		(System.currentTimeMillis() - quacked < 1500 ? Utya.WOW : Utya.COOL).draw(g, x - 6, y - 4, 54, 1);
		click(x - 4, y - 2, 48, 48, () -> {
			quacked = System.currentTimeMillis();
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(HitSound.QUACK));
		});
		Font2D.BOLD.draw(g, "Utya Client", x + 52, y + 19, 19, Theme.TEXT);
		Font2D.MEDIUM.draw(g, Lang.tr("Визуальный клиент") + " · Minecraft " + SharedConstants.getCurrentVersion().name(), x + 53, y + 36, 7.5f, Theme.MUTED);
		Render2D.pop();
	}

	private void item(GuiGraphicsExtractor g, int index, float x, float y, char icon, String text, boolean enabled, boolean primary, Runnable action) {
		float a = appear(index), t = enabled ? hover(text, x, y, COLUMN, ITEM) : 0;
		x -= (1 - a) * 16;
		Render2D.push(a);
		int bg = primary ? ARGB.srgbLerp(t, Theme.ACCENT, 0xFFFFD66B) : ARGB.srgbLerp(t, Render2D.alpha(Theme.CARD, 0.72f), Theme.ELEVATED);
		int fg = primary ? Theme.ON_ACCENT : enabled ? Theme.TEXT : Theme.DIM;
		if (primary) Render2D.shadow(g, x, y + 2, COLUMN, ITEM, 8, Render2D.alpha(Theme.ACCENT, 0.2f + 0.15f * t));
		Render2D.roundRect(g, x, y, COLUMN, ITEM, 8, bg);
		if (!primary) Render2D.border(g, x, y, COLUMN, ITEM, 8, ARGB.srgbLerp(t, Theme.BORDER, Render2D.alpha(Theme.ACCENT, 0.35f)));
		if (!primary) Render2D.roundRect(g, x + 1, y + 8, 2.5f, (ITEM - 16) * t, 1.25f, Render2D.alpha(Theme.ACCENT, t));
		Font2D.ICON.icon(g, icon, x + 15, y + ITEM / 2, 9, 0, primary ? fg : ARGB.srgbLerp(t, enabled ? Theme.MUTED : Theme.DIM, Theme.ACCENT));
		Font2D.MEDIUM.draw(g, text, x + 29 + t * 2, y + ITEM / 2, 8, fg);
		Font2D.ICON.icon(g, Icons.ARROW, x + COLUMN - 16 + t * 4, y + ITEM / 2, 8, 0, Render2D.alpha(fg, t));
		Render2D.pop();
		if (enabled) click(x, y, COLUMN, ITEM, action);
	}

	private void servers(GuiGraphicsExtractor g, float x, float y, float w, boolean online) {
		float a = appear(3);
		x += (1 - a) * 16;
		Render2D.push(a);
		Font2D.BOLD.draw(g, "Быстрый вход", x + 2, y + 6, 9.5f, Theme.TEXT);
		Font2D.MEDIUM.draw(g, "Подключение в один клик", x + 2, y + 18, 7, Theme.MUTED);
		float cy = y + 30;
		for (Server s : SERVERS) {
			card(g, s, x, cy, w, online);
			cy += 58;
		}
		float lw = Font2D.MEDIUM.width("Все серверы", 7.5f) + 14, t = hover("all", x, cy, lw + 4, 14);
		Font2D.MEDIUM.draw(g, "Все серверы", x + 2, cy + 7, 7.5f, ARGB.srgbLerp(t, Theme.MUTED, Theme.ACCENT));
		Font2D.ICON.icon(g, Icons.ARROW, x + lw - 2 + t * 2, cy + 7.5f, 7.5f, 0, ARGB.srgbLerp(t, Theme.MUTED, Theme.ACCENT));
		if (online) click(x, cy, lw + 4, 14, () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this)));
		Render2D.pop();
	}

	private void card(GuiGraphicsExtractor g, Server s, float x, float y, float w, boolean online) {
		float h = 50, t = online ? hover(s, x, y, w, h) : 0;
		Render2D.shadow(g, x, y + 3, w, h, 10, 0x40000000);
		Render2D.roundRect(g, x, y, w, h, 10, ARGB.srgbLerp(t, Render2D.alpha(Theme.CARD, 0.82f), Theme.ELEVATED));
		Render2D.border(g, x, y, w, h, 10, ARGB.srgbLerp(t, Theme.BORDER, Render2D.alpha(s.color, 0.45f)));
		Render2D.roundRect(g, x + 9, y + 9, 32, 32, 9, Render2D.alpha(s.color, 0.16f + 0.08f * t));
		Font2D.BOLD.drawCentered(g, s.data.name.substring(0, 1), x + 25, y + 25, 15, s.color);
		Font2D.BOLD.draw(g, s.data.name, x + 49, y + 15, 9, Theme.TEXT);
		Font2D.MEDIUM.draw(g, Font2D.MEDIUM.ellipsis(s.note, 6.5f, w - 110), x + 49, y + 26, 6.5f, Theme.DIM);
		String status = status(s.data);
		int dot = s.data.players != null ? Theme.GOOD : status.equals("Нет связи") ? Theme.BAD : Theme.MUTED;
		Render2D.circle(g, x + 51.5f, y + 37.5f, 2, dot);
		Font2D.MEDIUM.draw(g, status, x + 57, y + 37.5f, 6.5f, Theme.MUTED);
		float bw = 46, bx = x + w - bw - 10, by = y + h / 2 - 10;
		Render2D.roundRect(g, bx, by, bw, 20, 10, ARGB.srgbLerp(t, Theme.ELEVATED, Theme.ACCENT));
		Font2D.BOLD.drawCentered(g, "Играть", bx + bw / 2, by + 10, 7.5f, ARGB.srgbLerp(t, Theme.TEXT, Theme.ON_ACCENT));
		if (online) click(x, y, w, h, () -> ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(s.data.ip), s.data, false, null));
	}

	private static String status(ServerData data) {
		if (data.players != null) return String.format(Locale.ROOT, Lang.tr("%,d онлайн · %d мс"), data.players.online(), data.ping).replace(',', ' ');
		boolean late = System.currentTimeMillis() - PINGED.getOrDefault(data, 0L) > 6000;
		return data.state() == ServerData.State.UNREACHABLE || late ? "Нет связи" : "Проверяю…";
	}

	private void corner(GuiGraphicsExtractor g, float x) {
		Render2D.push(appear(6));
		icon(g, vw - x - 22, 12, Icons.LANGUAGES, () -> minecraft.gui.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager())));
		icon(g, vw - x - 48, 12, Icons.ACCESS, () -> minecraft.gui.setScreen(new AccessibilityOptionsScreen(this, minecraft.options)));
		Font2D.MEDIUM.draw(g, "Minecraft " + SharedConstants.getCurrentVersion().name() + " · Fabric", x, vh - 9, 6.5f, Theme.DIM);
		String credits = "Copyright Mojang AB. Do not distribute!";
		float cw = Font2D.MEDIUM.width(credits, 6.5f), t = hover(credits, vw - x - cw, vh - 15, cw, 12);
		Font2D.MEDIUM.drawRight(g, credits, vw - x, vh - 9, 6.5f, ARGB.srgbLerp(t, Theme.DIM, Theme.TEXT));
		click(vw - x - cw, vh - 15, cw, 12, () -> minecraft.gui.setScreen(new CreditsAndAttributionScreen(this)));
		Render2D.pop();
	}

	private void icon(GuiGraphicsExtractor g, float x, float y, char icon, Runnable action) {
		float t = hover(icon, x, y, 22, 22);
		Render2D.roundRect(g, x, y, 22, 22, 11, ARGB.srgbLerp(t, Render2D.alpha(Theme.CARD, 0.72f), Theme.ELEVATED));
		Render2D.border(g, x, y, 22, 22, 11, Theme.BORDER);
		Font2D.ICON.icon(g, icon, x + 11, y + 11, 9, 0, ARGB.srgbLerp(t, Theme.MUTED, Theme.ACCENT));
		click(x, y, 22, 22, action);
	}

	private record Server(ServerData data, String note, int color) {
	}
}
