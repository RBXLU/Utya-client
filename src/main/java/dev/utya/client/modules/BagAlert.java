package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Rules;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import net.minecraft.world.item.ItemStack;

public class BagAlert extends Module {
	private final NumSetting limit = add(new NumSetting("Порог свободных слотов", 2, 0, 9, 1));
	private int previous = 37;

	public BagAlert() {
		super("Место в рюкзаке", "Предупреждает, когда заканчиваются свободные слоты", Category.UTIL, Icons.PACKAGE);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || Rules.strict() || mc.player.tickCount < 40) {
			previous = 37;
			return;
		}
		if (mc.gui.screen() != null || mc.player.tickCount % 10 != 0 || mc.isPaused()) return;
		int free = 0;
		for (ItemStack stack : mc.player.getInventory().getNonEquipmentItems()) if (stack.isEmpty()) free++;
		if (free <= limit.i() && (previous > limit.i() || free == 0 && previous > 0))
			Toasts.push(Utya.WOW, name, free == 0 ? "Инвентарь полон" : Lang.tr("Свободных слотов: %d").formatted(free));
		previous = free;
	}
}
