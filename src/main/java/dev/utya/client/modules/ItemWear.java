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

public class ItemWear extends Module {
	private final NumSetting limit = add(new NumSetting("Предупреждать при прочности ниже, %", 10, 5, 50, 5));
	private final ItemStack[] warned = new ItemStack[2];

	public ItemWear() {
		super("Износ предметов", "Следит за прочностью предметов в обеих руках", Category.UTIL, Icons.PICKAXE);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || Rules.strict() || mc.player.tickCount < 2) {
			warned[0] = warned[1] = null;
			return;
		}
		check(mc.player.getMainHandItem(), 0);
		check(mc.player.getOffhandItem(), 1);
	}

	private void check(ItemStack stack, int hand) {
		if (!stack.isDamageableItem()) return;
		int left = (stack.getMaxDamage() - stack.getDamageValue()) * 100 / stack.getMaxDamage();
		if (left >= limit.i()) warned[hand] = null;
		else if (warned[hand] != stack) {
			warned[hand] = stack;
			Toasts.push(Utya.CRY, "Предмет скоро сломается", stack.getHoverName().getString() + Lang.tr(" · осталось ") + left + "%");
		}
	}
}
