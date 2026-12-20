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

public class ArmorWidget extends Widget {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
	private static final float ROW = 18, PAD = 5, TEXT = 7.5f;
	private final BoolSetting hands = add(new BoolSetting("Предметы в руках", true));
	private final BoolSetting percent = add(new BoolSetting("Прочность в процентах", false));
	private static final List<Row> SAMPLE = List.of(
		new Row(ItemStack.EMPTY, "diamond_helmet", 363, 363), new Row(ItemStack.EMPTY, "diamond_chestplate", 440, 528),
		new Row(ItemStack.EMPTY, "iron_leggings", 150, 225), new Row(ItemStack.EMPTY, "diamond_boots", 215, 429),
		new Row(ItemStack.EMPTY, "diamond_sword", 521, 1561));
	private final Anim width = new Anim(60), height = new Anim(0);
	private List<Row> items = List.of();

	private record Row(ItemStack stack, String icon, int left, int max) {
	}

	public ArmorWidget() {
		super("Броня", "Броня и предметы в руках с прочностью", Icons.SHIELD, 0.992, 0.97);
	}

	@Override
	protected boolean visible() {
		if (mc.player == null) return false;
		for (int i = 0; i < (hands.on() ? 6 : 4); i++) if (!mc.player.getItemBySlot(SLOTS[i]).isEmpty()) return true;
		return false;
	}

	private List<Row> collect(boolean preview) {
		List<Row> list = new ArrayList<>();
		for (int i = 0; i < (hands.on() ? 6 : 4); i++) {
			ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(SLOTS[i]);
			if (!stack.isEmpty()) {
				int max = stack.isDamageableItem() ? stack.getMaxDamage() : 0;
				list.add(new Row(stack, "", max > 0 ? max - stack.getDamageValue() : count(stack), max));
			} else if (preview && i < SAMPLE.size()) list.add(SAMPLE.get(i));
		}
		return list;
	}

	@Override
	protected float w(boolean preview) {
		items = collect(preview);
		float target = 0;
		for (Row row : items) target = Math.max(target, Font2D.BOLD.width(text(row), TEXT));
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
		for (Row row : items) {
			if (row.icon.isEmpty()) item(g, row.stack, (int) PAD, (int) y + 1);
			else previewIcon(g, "item/" + row.icon, PAD, y + 1, 16);
			float tx = PAD + 21, cy = y + ROW / 2;
			if (row.max > 0) {
				float p = (float) row.left / row.max, bw = w - tx - PAD - 2;
				int color = 0xFF000000 | Mth.hsvToRgb(p / 3, 0.55f, 1);
				Font2D.BOLD.draw(g, text(row), tx, cy - 2, TEXT, color);
				Render2D.roundRect(g, tx, cy + 4, bw, 2, 1, 0x1FFFFFFF);
				Render2D.roundRect(g, tx, cy + 4, bw * p, 2, 1, color);
			} else Font2D.BOLD.draw(g, text(row), tx, cy, TEXT, Theme.TEXT);
			y += ROW;
		}
		g.disableScissor();
	}

	private String text(Row row) {
		return percent.on() && row.max > 0 ? row.left * 100 / row.max + "%" : String.valueOf(row.left);
	}

	private int count(ItemStack stack) {
		if (mc.player == null) return stack.getCount();
		int total = 0;
		for (ItemStack s : mc.player.getInventory().getNonEquipmentItems()) if (ItemStack.isSameItem(s, stack)) total += s.getCount();
		return Math.max(total, stack.getCount());
	}
}
