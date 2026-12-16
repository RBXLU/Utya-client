package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.utya.client.Modules;
import net.minecraft.client.renderer.BiomeColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BiomeColors.class)
abstract class BiomeColorsMixin {
	@ModifyReturnValue(method = {"getAverageGrassColor", "getAverageFoliageColor", "getAverageDryFoliageColor"}, at = @At("RETURN"))
	private static int utya$frost(int color) {
		return Modules.WINTER.tint(color);
	}
}
