package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Rules;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class BlockAlert extends Module {
	private final NumSetting limit = add(new NumSetting("Порог", 8, 1, 32, 1));
	private final BoolSetting sound = add(new BoolSetting("Звук", true));
	private Item previous;
	private int count;

	public BlockAlert() {
		super("Запас блоков", "Сигнал, когда в руке заканчиваются блоки. На Hypixel выключен", Category.UTIL, Icons.BOX);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || mc.screen != null || Rules.strict()) {
			previous = null;
			return;
		}
		ItemStack stack = mc.player.getMainHandItem();
		if (stack.getItem() instanceof BlockItem && stack.getItem() == previous && count > limit.i() && stack.getCount() <= limit.i()) {
			Toasts.push(Utya.WOW, name, Lang.tr("В руке осталось: %d").formatted(stack.getCount()));
			if (sound.on()) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f, 0.35f));
		}
		count = stack.getCount();
		previous = stack.getItem();
	}
}
