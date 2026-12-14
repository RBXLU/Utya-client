package dev.utya.client.widgets;

import dev.utya.client.module.Widget;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

public class ArmorWidget extends Widget {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
	private static final float ROW = 18, PAD = 5, TEXT = 7.5f;
	private final BoolSetting hands = add(new BoolSetting("Предметы в руках", true));
	private final BoolSetting percent = add(new BoolSetting("Прочность в процентах", false));
	private ItemStack @Nullable [] sample;
	private final Anim width = new Anim(60), height = new Anim(0);
	private List<ItemStack> items = List.of();

	public ArmorWidget() {
		super("Броня", "Броня и предметы в руках с прочностью", Icons.SHIELD, 0.992, 0.97);
	}

	@Override
	protected boolean visible() {
		return !collect(false).isEmpty();
	}

	private List<ItemStack> collect(boolean preview) {
		List<ItemStack> list = new ArrayList<>();
		for (int i = 0; i < (hands.on() ? 6 : 4); i++) {
			ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(SLOTS[i]);
			if (stack.isEmpty() && preview) stack = sample(i);
			if (!stack.isEmpty()) list.add(stack);
		}
		return list;
	}

	@Override
	protected float w(boolean preview) {
		items = collect(preview);
		float target = 0;
		for (ItemStack stack : items) target = Math.max(target, Font2D.BOLD.width(text(stack), TEXT));
		return width.update(target + 26 + PAD * 2, 0.25f);
	}

	@Override
	protected float h(boolean preview) {
		return height.update(Math.max(items.size(), 1) * ROW + PAD * 2 - 2, 0.25f);
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		g.enableScissor(0, 0, (int) Math.ceil(w), (int) Math.ceil(h));
		float y = PAD - 1;
		for (ItemStack stack : items) {
			g.item(stack, (int) PAD, (int) y + 1);
			float tx = PAD + 21, cy = y + ROW / 2;
			if (stack.isDamageableItem()) {
				float p = 1 - (float) stack.getDamageValue() / stack.getMaxDamage(), bw = w - tx - PAD - 2;
				int color = 0xFF000000 | Mth.hsvToRgb(p / 3, 0.55f, 1);
				Font2D.BOLD.draw(g, text(stack), tx, cy - 2, TEXT, color);
				Render2D.roundRect(g, tx, cy + 4, bw, 2, 1, 0x1FFFFFFF);
				Render2D.roundRect(g, tx, cy + 4, bw * p, 2, 1, color);
			} else Font2D.BOLD.draw(g, text(stack), tx, cy, TEXT, Theme.TEXT);
			y += ROW;
		}
		g.disableScissor();
	}

	private ItemStack sample(int i) {
		if (sample == null) {
			sample = new ItemStack[] {new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS), new ItemStack(Items.DIAMOND_SWORD), ItemStack.EMPTY};
			for (int k = 0; k < 5; k++) sample[k].setDamageValue(sample[k].getMaxDamage() * k / 6);
		}
		return sample[i];
	}

	private String text(ItemStack stack) {
		if (!stack.isDamageableItem()) return String.valueOf(count(stack));
		int left = stack.getMaxDamage() - stack.getDamageValue();
		return percent.on() ? left * 100 / stack.getMaxDamage() + "%" : String.valueOf(left);
	}

	private int count(ItemStack stack) {
		if (mc.player == null) return stack.getCount();
		int total = 0;
		for (ItemStack s : mc.player.getInventory().getNonEquipmentItems()) if (ItemStack.isSameItem(s, stack)) total += s.getCount();
		return Math.max(total, stack.getCount());
	}
}
