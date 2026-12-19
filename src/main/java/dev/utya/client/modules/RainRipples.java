package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;

public class RainRipples extends Module {
	private final NumSetting density = add(new NumSetting("Плотность", 10, 2, 30, 1));
	private final RandomSource random = RandomSource.create();

	public RainRipples() {
		super("Круги на воде", "В дождь по воде вокруг расходятся круги от капель", Category.WORLD, Icons.WAVES);
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || mc.level == null || mc.isPaused() || !mc.level.isRaining() || mc.player.isUnderWater() || Modules.FOCUS.hidesAmbient()) return;
		for (int i = 0, n = Modules.ADAPTIVE.scale(density.i()); i < n; i++) {
			BlockPos top = mc.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, mc.player.blockPosition().offset(random.nextInt(16) - 8, 0, random.nextInt(16) - 8));
			FluidState water = mc.level.getFluidState(top.below());
			if (water.is(FluidTags.WATER) && water.getAmount() == 8 && mc.level.isRainingAt(top))
				Fx.spawn(Fx.Shape.RING, top.getX() + random.nextDouble(), top.getY() + 0.02, top.getZ() + random.nextDouble(), 0xCFE6FF, 0.16f, 12).flat();
		}
	}
}
