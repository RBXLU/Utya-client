package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
	@Inject(method = "drop", at = @At("HEAD"), cancellable = true)
	private void utya$slotLock(boolean all, CallbackInfoReturnable<Boolean> cir) {
		if (Modules.SLOT_LOCK.locked(((LocalPlayer) (Object) this).getInventory().getSelectedSlot())) cir.setReturnValue(false);
	}
}
