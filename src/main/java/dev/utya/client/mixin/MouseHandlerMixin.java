package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.utya.client.Modules;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@ModifyExpressionValue(method = "turnPlayer", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;smoothCamera:Z"))
	private boolean utya$smoothZoom(boolean smooth) {
		return smooth || Modules.ZOOM.smooths();
	}
}
