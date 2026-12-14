package dev.utya.client.gui;

import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Utya;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.chat.report.Report;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.Dialogs;
import net.minecraft.tags.DialogTags;
import net.minecraft.util.ARGB;

public class UtyaPauseScreen extends UiScreen {
	private static final float W = 236, PAD = 14, ROW = 26, GAP = 6;

	public UtyaPauseScreen() {
		super(Component.translatable("menu.game"), W + 20, 260);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		if (minecraft.gui.screen() == this) extractBlurredBackground(g);
		g.fill(0, 0, width, height, ARGB.multiplyAlpha(0x8007080B, open.get()));
	}

	@Override
	protected void draw(GuiGraphicsExtractor g) {
		List<Entry> entries = entries();
		float rows = (entries.size() + 1) / 2, h = 58 + ROW + 4 + GAP + rows * (ROW + GAP) + 10 + ROW + 22;
		float t = open.get(), x = Math.round((vw - W) / 2), y = Math.round((vh - h) / 2 + (1 - t) * 10);
		Render2D.push(t);
		Render2D.shadow(g, x, y + 6, W, h, 24, 0x99000000);
		Render2D.roundRect(g, x, y, W, h, 14, Theme.PANEL);
		Render2D.border(g, x, y, W, h, 14, Theme.BORDER);
		header(g, x + PAD, y + PAD, W - PAD * 2);
		float cx = x + PAD, cw = W - PAD * 2, cy = y + 58;
		primary(g, cx, cy, cw, ROW + 4, Icons.PLAY, "Вернуться в игру", this::onClose);
		cy += ROW + 4 + GAP;
		float half = (cw - GAP) / 2;
		for (int i = 0; i < entries.size(); i++) {
			Entry e = entries.get(i);
			boolean wide = i == entries.size() - 1 && i % 2 == 0;
			button(g, cx + (i % 2) * (half + GAP), cy + (i / 2) * (ROW + GAP), wide ? cw : half, ROW, e.icon, e.text, true, e.action);
		}
		cy += rows * (ROW + GAP) + 4;
		Render2D.rect(g, cx, cy, cw, 0.5f, Theme.BORDER);
		leave(g, cx, cy + 6, cw);
		Font2D.MEDIUM.drawCentered(g, "Esc — вернуться в игру", x + W / 2, y + h - 11, 6.5f, Theme.DIM);
		Render2D.pop();
	}

	private void header(GuiGraphicsExtractor g, float x, float y, float w) {
		Utya.COOL.draw(g, x - 3, y - 3, 34, 1);
		Font2D.BOLD.draw(g, "Пауза", x + 36, y + 9, 12, Theme.TEXT);
		ServerData server = minecraft.getCurrentServer();
		String place = minecraft.hasSingleplayerServer() ? "Одиночный мир" : server != null ? server.ip : "Сервер";
		Font2D.MEDIUM.draw(g, Font2D.MEDIUM.ellipsis(place, 7, w - 100), x + 36, y + 22, 7, Theme.DIM);
		if (minecraft.player == null || minecraft.hasSingleplayerServer()) return;
		var info = minecraft.player.connection.getPlayerInfo(minecraft.player.getUUID());
		if (info == null) return;
		String ping = Lang.tr("%d мс").formatted(info.getLatency());
		float pw = Font2D.MEDIUM.width(ping, 7) + 22, px = x + w - pw;
		int color = info.getLatency() < 80 ? Theme.GOOD : info.getLatency() < 160 ? Theme.ACCENT : Theme.BAD;
		Render2D.roundRect(g, px, y + 6, pw, 16, 8, Render2D.alpha(color, 0.12f));
		Font2D.ICON.icon(g, Icons.WIFI, px + 9, y + 14, 7.5f, 0, color);
		Font2D.MEDIUM.draw(g, ping, px + 16, y + 14, 7, color);
	}

	private void leave(GuiGraphicsExtractor g, float x, float y, float w) {
		String text = CommonComponents.disconnectButtonLabel(minecraft.isLocalServer()).getString();
		float t = hover("leave", x, y, w, ROW);
		Render2D.roundRect(g, x, y, w, ROW, 7, ARGB.srgbLerp(t, Render2D.alpha(Theme.BAD, 0.08f), Render2D.alpha(Theme.BAD, 0.2f)));
		Render2D.border(g, x, y, w, ROW, 7, Render2D.alpha(Theme.BAD, 0.2f + 0.3f * t));
		float tw = Font2D.MEDIUM.width(text, 7.5f) + 15;
		Font2D.ICON.icon(g, Icons.LOGOUT, x + (w - tw) / 2 + 4, y + ROW / 2, 8.5f, 0, Theme.BAD);
		Font2D.MEDIUM.draw(g, text, x + (w - tw) / 2 + 15, y + ROW / 2, 7.5f, ARGB.srgbLerp(t, Theme.TEXT, Theme.BAD));
		click(x, y, w, ROW, () -> minecraft.getReportingContext().draftReportHandled(minecraft, this,
			() -> minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true, Report::isUnreportableLater));
	}

	private List<Entry> entries() {
		List<Entry> list = new ArrayList<>();
		list.add(new Entry(Icons.SETTINGS, "Настройки", () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options))));
		list.add(new Entry(Icons.LAYERS, "Модули", () -> minecraft.gui.setScreen(new ClickGui(this))));
		list.add(new Entry(Icons.MOVE, "Редактор HUD", () -> minecraft.gui.setScreen(new HudEditor(this))));
		if (minecraft.player == null) return list;
		list.add(new Entry(Icons.TROPHY, "Достижения", () -> minecraft.gui.setScreen(new AdvancementsScreen(minecraft.player.connection.getAdvancements(), this))));
		list.add(new Entry(Icons.CHART, "Статистика", () -> minecraft.gui.setScreen(new StatsScreen(this, minecraft.player.getStats()))));
		if (minecraft.level != null) list.add(new Entry(Icons.EARTH, "Мир и сеть", () -> minecraft.gui.setScreen(new WorldOptionsScreen(this, minecraft.level))));
		if (minecraft.isMultiplayerServer()) list.add(new Entry(Icons.USERS, "Игроки", () -> minecraft.gui.setScreen(new SocialInteractionsScreen(this))));
		dialog().ifPresent(d -> list.add(new Entry(Icons.LINK, d.value().common().computeExternalTitle().getString(), () -> minecraft.player.connection.showDialog(d, this))));
		return list;
	}

	private Optional<? extends Holder<Dialog>> dialog() {
		Registry<Dialog> dialogs = minecraft.player.connection.registryAccess().lookupOrThrow(Registries.DIALOG);
		Optional<? extends HolderSet<Dialog>> additions = dialogs.get(DialogTags.PAUSE_SCREEN_ADDITIONS);
		if (additions.isPresent() && additions.get().size() > 0) return additions.get().size() == 1 ? Optional.of(additions.get().get(0)) : dialogs.get(Dialogs.CUSTOM_OPTIONS);
		return minecraft.player.connection.serverLinks().isEmpty() ? Optional.empty() : dialogs.get(Dialogs.SERVER_LINKS);
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(null);
		minecraft.mouseHandler.grabMouse();
	}

	private record Entry(char icon, String text, Runnable action) {
	}
}
