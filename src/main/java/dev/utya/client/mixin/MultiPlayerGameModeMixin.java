package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
	@Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
	private void utya$slotLock(LocalPlayer player, boolean all, CallbackInfo ci) {
		if (Modules.SLOT_LOCK.locked(player.getInventory().getSelectedSlot())) ci.cancel();
	}
}
