package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class FallingLeaves extends Module {
	private final NumSetting rate = add(new NumSetting("Частота", 1, 0.25, 4, 0.25, "x"));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));

	public FallingLeaves() {
		super("Падающие листья", "С деревьев кружась падают листья в цвет листвы", Category.WORLD, Icons.LEAF);
	}

	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!enabled || Modules.FOCUS.hidesAmbient() || random.nextFloat() >= 0.01f * rate.f() || !level.getBlockState(pos.below()).isAir()) return;
		BlockTintSource tint = mc.getBlockColors().getTintSource(state, 0);
		int rgb = tint == null ? state.getMapColor(level, pos).col : ARGB.scaleRGB(tint.colorInWorld(state, mc.level, pos), 0.8f);
		Fx.spawn(Fx.Shape.PETAL, pos.getX() + random.nextDouble(), pos.getY() - 0.1, pos.getZ() + random.nextDouble(), rgb, 0.11f * size.f(), 200)
			.velocity(0.01, -0.03, 0.006).gravity(0, 1).sway(0.003f).spin(0.06f).bounce().lit();
	}
}
