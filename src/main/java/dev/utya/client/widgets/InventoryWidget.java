package dev.utya.client.widgets;

import dev.utya.client.module.Widget;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

public class InventoryWidget extends Widget {
	private static final float CELL = 18, PAD = 4;

	public InventoryWidget() {
		super("Инвентарь", "Содержимое инвентаря без хотбара", Icons.PACKAGE, 0.008, 0.82);
	}

	@Override
	protected float w(boolean preview) {
		return CELL * 9 + PAD * 2;
	}

	@Override
	protected float h(boolean preview) {
		return CELL * 3 + PAD * 2;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		for (int i = 0; i < 27; i++) {
			Render2D.roundRect(g, PAD + i % 9 * CELL + 1, PAD + i / 9 * CELL + 1, CELL - 2, CELL - 2, 4, 0x0DFFFFFF);
			item(g, stack(i), (int) (PAD + i % 9 * CELL) + 1, (int) (PAD + i / 9 * CELL) + 1);
		}
		g.nextStratum();
		for (int i = 0; i < 27; i++)
			if (stack(i).getCount() > 1) Font2D.BOLD.drawRight(g, String.valueOf(stack(i).getCount()), PAD + i % 9 * CELL + CELL - 1, PAD + i / 9 * CELL + CELL - 4, 6, Theme.TEXT);
	}

	private ItemStack stack(int i) {
		return mc.player == null ? ItemStack.EMPTY : mc.player.getInventory().getItem(9 + i);
	}
}
