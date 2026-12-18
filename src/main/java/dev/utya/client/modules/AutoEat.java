package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Rules;
import dev.utya.client.util.Target;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoEat extends Module {
	private static final Set<Item> SKIP = Set.of(Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.CHORUS_FRUIT, Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.POISONOUS_POTATO, Items.PUFFERFISH, Items.SUSPICIOUS_STEW);
	private final NumSetting hunger = add(new NumSetting("Есть, когда сытость ниже", 14, 4, 19, 1));
	private final BoolSetting inFight = add(new BoolSetting("Есть в бою", false));
	private int back = -1, ticks;

	public AutoEat() {
		super("Автоеда", "Сама ест из хотбара, когда проголодался. Золотые яблоки не трогает. На Hypixel выключена", Category.UTIL, Icons.UTENSILS);
	}

	@Override
	public void tick() {
		if (mc.player == null) return;
		Inventory inv = mc.player.getInventory();
		if (back >= 0) {
			if (++ticks > 5 && (!mc.player.isUsingItem() || mc.player.getFoodData().getFoodLevel() >= hunger.i())) {
				mc.options.keyUse.setDown(false);
				inv.setSelectedSlot(back);
				back = -1;
			}
			return;
		}
		if (!enabled || Rules.strict() || mc.gui.screen() != null || mc.player.getFoodData().getFoodLevel() >= hunger.i() || !inFight.on() && Target.fresh()) return;
		for (int i = 0; i < 9; i++) {
			ItemStack stack = inv.getItem(i);
			if (stack.get(DataComponents.FOOD) == null || SKIP.contains(stack.getItem())) continue;
			back = inv.getSelectedSlot();
			ticks = 0;
			inv.setSelectedSlot(i);
			mc.options.keyUse.setDown(true);
			return;
		}
	}
}
