package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;

public class SlotLock extends Module {
	public static KeyMapping key;
	private final BoolSetting[] locked = new BoolSetting[9];

	public SlotLock() {
		super("Блокировка слота", "K запирает выбранный слот хотбара: предмет из него не выбросить и не сдвинуть", Category.UTIL, Icons.LOCK);
		enabled = true;
		for (int i = 0; i < 9; i++) (locked[i] = add(new BoolSetting("slot" + i, false))).hidden = true;
	}

	public boolean locked(int slot) {
		return enabled && slot >= 0 && slot < 9 && locked[slot].on();
	}

	public boolean locked(Slot slot) {
		return mc.player != null && slot.container == mc.player.getInventory() && locked(slot.getContainerSlot());
	}

	@Override
	public void tick() {
		while (key.consumeClick()) {
			if (!enabled || mc.player == null) continue;
			int slot = mc.player.getInventory().getSelectedSlot();
			locked[slot].toggle();
			Toasts.push(Utya.COOL, locked[slot].on() ? "Слот заблокирован" : "Слот разблокирован", String.valueOf(slot + 1));
		}
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		if (!enabled || mc.player == null) return;
		for (int i = 0; i < 9; i++) if (locked[i].on()) Font2D.ICON.icon(g, Icons.LOCK, g.guiWidth() / 2f - 91 + i * 20 + 17, g.guiHeight() - 19, 6, 0, Theme.ACCENT);
	}
}
