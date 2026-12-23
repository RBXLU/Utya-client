package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Rules;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class AutoTool extends Module {
	private final BoolSetting restore = add(new BoolSetting("Возвращать слот", true));
	private int back = -1;

	public AutoTool() {
		super("Автоинструмент", "Пока копаешь, берёт из хотбара самый быстрый инструмент. На Hypixel выключен", Category.UTIL, Icons.PICKAXE);
	}

	@Override
	public void tick() {
		if (mc.player == null || mc.level == null) return;
		Inventory inv = mc.player.getInventory();
		boolean digging = enabled && !Rules.strict() && !Rules.funtime() && mc.options.keyAttack.isDown() && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK;
		if (!digging) {
			if (back >= 0 && restore.on()) inv.setSelectedSlot(back);
			back = -1;
			return;
		}
		BlockState state = mc.level.getBlockState(((BlockHitResult) mc.hitResult).getBlockPos());
		int best = inv.getSelectedSlot();
		for (int i = 0; i < 9; i++) if (inv.getItem(i).getDestroySpeed(state) > inv.getItem(best).getDestroySpeed(state)) best = i;
		if (best == inv.getSelectedSlot()) return;
		if (back < 0) back = inv.getSelectedSlot();
		inv.setSelectedSlot(best);
	}
}
