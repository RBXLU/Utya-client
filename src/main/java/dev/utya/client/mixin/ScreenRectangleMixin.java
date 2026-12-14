package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ScreenRectangle.class)
abstract class ScreenRectangleMixin {
	@ModifyReturnValue(method = "transformMaxBounds", at = @At("RETURN"))
	private ScreenRectangle cover(ScreenRectangle r, @Local(ordinal = 1) float maxX, @Local(ordinal = 3) float maxY) {
		return new ScreenRectangle(r.left(), r.top(), Mth.ceil(maxX) - r.left(), Mth.ceil(maxY) - r.top());
	}
}
