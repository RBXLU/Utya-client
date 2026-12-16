package dev.utya.client.modules;

import dev.utya.client.gui.ClickGui;
import dev.utya.client.gui.HudEditor;
import dev.utya.client.gui.UiScreen;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Icons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;

public class UiAnimations extends Module {
	private final BoolSetting screens = add(new BoolSetting("Появление окон", true));
	private final BoolSetting hotbar = add(new BoolSetting("Плавный выбор слота", true));
	private final BoolSetting chat = add(new BoolSetting("Плавный чат", true));
	private final BoolSetting tab = add(new BoolSetting("Плавный таб", true));
	private final NumSetting speed = add(new NumSetting("Скорость", 1, 0.5, 2, 0.1, "x"));
	private final Anim slot = new Anim(-1);
	private long message, tabOpened;

	public UiAnimations() {
		super("Анимации интерфейса", "Плавное появление окон и инвентаря, выбор слота, таб и новые сообщения в чате", Category.VISUAL, Icons.WAND);
		enabled = true;
	}

	private float progress(long start, float millis) {
		return Math.clamp((System.currentTimeMillis() - start) / millis * speed.f(), 0, 1);
	}

	public void screen(GuiGraphicsExtractor g, Screen screen, long opened) {
		if (!enabled || !screens.on() || screen instanceof ChatScreen || screen instanceof UiScreen || screen instanceof ClickGui || screen instanceof HudEditor) return;
		float u = progress(opened, 280) - 1, s = 0.92f + 0.08f * (1 + 2.2f * u * u * u + 1.2f * u * u);
		g.pose().translate(g.guiWidth() / 2f, g.guiHeight() / 2f);
		g.pose().scale(s, s);
		g.pose().translate(-g.guiWidth() / 2f, -g.guiHeight() / 2f);
	}

	public float slot(int x) {
		if (!enabled || !hotbar.on() || slot.get() < 0) slot.set(x);
		return slot.update(x, 0.32f * speed.f());
	}

	public void onMessage() {
		message = System.currentTimeMillis();
	}

	public void onTab() {
		tabOpened = System.currentTimeMillis();
	}

	public void tab(GuiGraphicsExtractor g) {
		if (!enabled || !tab.on()) return;
		float e = Anim.ease(progress(tabOpened, 240)), s = 0.9f + 0.1f * e;
		g.pose().translate(g.guiWidth() / 2f, 10 - (1 - e) * 14);
		g.pose().scale(s, s);
		g.pose().translate(-g.guiWidth() / 2f, -10);
	}

	public float chatOffset() {
		return enabled && chat.on() ? (1 - Anim.ease(progress(message, 260))) * 9 : 0;
	}
}
