package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Theme;

public class Interface extends Module {
	public final ModeSetting theme = add(new ModeSetting("Тема", Theme.NAMES));
	public final ColorSetting custom = add(new ColorSetting("Свой цвет", 0.55f));
	public final BoolSetting title = add(new BoolSetting("Главное меню", true));
	public final BoolSetting pause = add(new BoolSetting("Меню паузы", true));
	public final BoolSetting options = add(new BoolSetting("Настройки", true));
	public final BoolSetting widgets = add(new BoolSetting("Кнопки и фоны в стиле клиента", true));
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

	@Override
	public void tick() {
		custom.hidden = !theme.is("Свой цвет");
		Theme.accent(accent(), false);
	}
}
