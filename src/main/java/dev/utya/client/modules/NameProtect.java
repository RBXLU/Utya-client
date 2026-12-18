package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.NameMask;

public class NameProtect extends Module {
	private final ModeSetting alias = add(new ModeSetting("Заменять на", "Utya", "Player", "•••"));

	public NameProtect() {
		super("Скрыть ник", "Твой ник в чате, табе и над головой заменяется. Удобно для стримов и скриншотов", Category.VISUAL, Icons.MASK);
	}

	@Override
	public void tick() {
		NameMask.alias = alias.get();
		NameMask.name = enabled ? mc.getUser().getName() : null;
	}
}
