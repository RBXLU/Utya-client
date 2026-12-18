package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.StringSplitter;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StringSplitter.class)
abstract class StringSplitterMixin {
	@ModifyReturnValue(method = "findLineBreak", at = @At("RETURN"))
	private int utya$clamp(int index, String input, int max, Style style) {
		return Math.min(index, input.length());
	}
}
