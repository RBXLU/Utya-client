package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Icons;

public class DiscordStatus extends Module {
	public final BoolSetting server = add(new BoolSetting("Показывать адрес сервера", false));

	public DiscordStatus() {
		super("Статус в Discord", "Друзья в Discord видят, что ты играешь с Utya Client: сервер или одиночный мир, режим и время", Category.UTIL, Icons.RADIO);
		enabled = true;
	}
}
