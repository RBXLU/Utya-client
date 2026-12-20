package dev.utya.client.widgets;

import dev.utya.client.mixin.MultiPlayerGameModeAccessor;
import dev.utya.client.module.Widget;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Target;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class BreakWidget extends Widget {
	private static final float PAD = 6;
	private final ModeSetting show = add(new ModeSetting("Показывать", "При наведении", "При ломании"));
	private final BoolSetting title = add(new BoolSetting("Название блока", true));
	private final Anim width = new Anim(80), bar = new Anim(0), fill = new Anim(0);
	private Block block = Blocks.AIR;
	private ItemStack icon = ItemStack.EMPTY;
	private String name = "";
	private float speed, done;
	private boolean mining;

	public BreakWidget() {
		super("Ломание блока", "Сколько будет ломаться блок под прицелом с предметом в руке", Icons.PICKAXE, 0.66, 0.5);
		enabled = true;
	}

	@Override
	protected boolean visible() {
		if (mc.player == null || mc.level == null || mc.gameMode == null || Target.fresh() || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return false;
		BlockState state = mc.level.getBlockState(hit.getBlockPos());
		MultiPlayerGameModeAccessor mode = (MultiPlayerGameModeAccessor) mc.gameMode;
		mining = mc.gameMode.isDestroying() && mode.getDestroyBlockPos().equals(hit.getBlockPos());
		if (!mining && !show.is("При наведении")) return false;
		target(state.getBlock(), mc.player.isCreative() ? 1 : state.getDestroyProgress(mc.player, mc.level, hit.getBlockPos()), mining ? mode.getDestroyProgress() : 0);
		return true;
	}

	private void target(Block b, float speed, float done) {
		if (b != block) {
			block = mc.level == null ? Blocks.AIR : b;
			icon = mc.level == null ? ItemStack.EMPTY : new ItemStack(b);
			name = b.getName().getString();
		}
		this.speed = speed;
		this.done = done;
	}

	private String time() {
		return speed <= 0 ? "Не ломается" : speed >= 1 ? "Мгновенно" : String.format(Lang.tr("%.1f с"), Math.ceil((1 - done) / speed) / 20);
	}

	@Override
	protected float w(boolean preview) {
		if (preview && !visible()) {
			target(Blocks.OBSIDIAN, 1 / 188f, 0.4f);
			mining = true;
		}
		return width.update(PAD * 2 + 22 + Math.max(Font2D.BOLD.width(time(), 8), title.on() ? Font2D.MEDIUM.width(name, 6.5f) : 0), 0.25f);
	}

	@Override
	protected float h(boolean preview) {
		return title.on() ? 34 : 28;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		float cy = h / 2 - 2, b = bar.update(mining ? 1 : 0, 0.25f), p = fill.update(done, 0.5f);
		if (mc.level == null) previewIcon(g, "block/obsidian", PAD, cy - 8, 16);
		else item(g, icon, (int) PAD, (int) cy - 8);
		int color = speed <= 0 ? Theme.BAD : speed >= 1 ? Theme.GOOD : Theme.TEXT;
		if (title.on()) Font2D.MEDIUM.draw(g, name, PAD + 22, cy - 5, 6.5f, Theme.MUTED);
		Font2D.BOLD.draw(g, time(), PAD + 22, title.on() ? cy + 5 : cy, 8, color);
		Render2D.roundRect(g, PAD, h - 6, w - PAD * 2, 2, 1, Render2D.alpha(Theme.OFF, b));
		Render2D.roundRect(g, PAD, h - 6, Math.max(2, (w - PAD * 2) * p), 2, 1, Render2D.alpha(Theme.ACCENT, b));
	}
}
