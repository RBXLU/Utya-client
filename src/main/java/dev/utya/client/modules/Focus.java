package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Target;

public class Focus extends Module {
	private final ModeSetting hide = add(new ModeSetting("Прятать", "Только фон", "Всё"));

	public Focus() {
		super("Фокус в бою", "Пока дерёшься, фоновые эффекты исчезают. В режиме «Всё» в бою остаются только ванильные сигналы удара", Category.COMBAT, Icons.TARGET);
		enabled = true;
	}

	public boolean hidesAmbient() {
		return enabled && mc.player != null && (Target.fresh() || mc.player.hurtTime > 0);
	}

	public boolean hidesCombat() {
		return hidesAmbient() && hide.is("Всё");
	}
}
