package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Interface extends Module {
	public final ModeSetting theme = add(new ModeSetting("Тема", Theme.NAMES));
	public final ColorSetting custom = add(new ColorSetting("Свой цвет", 0.55f));
	public final BoolSetting title = add(new BoolSetting("Главное меню", true));
	public final BoolSetting pause = add(new BoolSetting("Меню паузы", true));
	public final BoolSetting options = add(new BoolSetting("Настройки", true));
	public final BoolSetting widgets = add(new BoolSetting("Кнопки и фоны в стиле клиента", true));
	public final BoolSetting hotbar = add(new BoolSetting("Хотбар в стиле клиента", true));
	public final BoolSetting loading = add(new BoolSetting("Экран загрузки", true));
	public final BoolSetting chatDrag = add(new BoolSetting("Двигать виджеты в открытом чате", true));

	public Interface() {
		super("Интерфейс", "Тема, свои главное меню, пауза, настройки, загрузка и перенос виджетов прямо в чате", Category.VISUAL, Icons.MONITOR);
		enabled = true;
	}

	public boolean on(BoolSetting setting) {
		return enabled && setting.on();
	}

	public int accent() {
		return theme.is("Свой цвет") ? 0xFF000000 | custom.rgb() : Theme.COLORS[theme.index()];
	}

	public void hotbar(GuiGraphicsExtractor g, int x, int y) {
		Render2D.shadow(g, x, y, 182, 22, 5, 0x55000000);
		Render2D.roundRect(g, x, y, 182, 22, 6, Theme.WIDGET);
		Render2D.border(g, x, y, 182, 22, 6, Theme.BORDER);
		for (int i = 0; i < 9; i++) Render2D.roundRect(g, x + 3 + i * 20, y + 3, 16, 16, 4, 0x0DFFFFFF);
	}

	public void selection(GuiGraphicsExtractor g, float x, int y) {
		Render2D.shadow(g, x + 4, y + 4, 16, 16, 6, Render2D.alpha(Theme.ACCENT, 0.22f));
		Render2D.roundRect(g, x + 2, y + 2, 20, 20, 5, Render2D.alpha(Theme.ACCENT, 0.15f));
		Render2D.roundRect(g, x + 7, y + 20.5f, 10, 1.5f, 0.75f, Theme.ACCENT);
		Render2D.border(g, x + 2, y + 2, 20, 20, 5, Theme.ACCENT);
	}

	public void offhand(GuiGraphicsExtractor g, int x, int y) {
		Render2D.roundRect(g, x, y, 22, 22, 6, Theme.WIDGET);
		Render2D.border(g, x, y, 22, 22, 6, Theme.BORDER);
	}

	@Override
	public void tick() {
		custom.hidden = !theme.is("Свой цвет");
		Theme.accent(accent(), false);
	}
}
