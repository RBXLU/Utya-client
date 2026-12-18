package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class LowArmor extends Module {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private final NumSetting below = add(new NumSetting("Предупреждать при прочности ниже, %", 15, 5, 50, 5));
	private final boolean[] warned = new boolean[4];

	public LowArmor() {
		super("Низкая броня", "Предупреждает, когда броня вот-вот сломается", Category.VISUAL, Icons.SHIELD_ALERT);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null) return;
		for (int i = 0; i < 4; i++) {
			ItemStack stack = mc.player.getItemBySlot(SLOTS[i]);
			int left = stack.isDamageableItem() ? 100 - stack.getDamageValue() * 100 / stack.getMaxDamage() : 100;
			if (left < below.f() && !warned[i]) Toasts.push(Utya.CRY, "Броня скоро сломается", stack.getHoverName().getString() + Lang.tr(" · осталось ") + left + "%");
			warned[i] = left < below.f();
		}
	}
}
