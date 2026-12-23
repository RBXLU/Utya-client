package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	private void utya$slotLock(@Nullable Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
		if (slot != null && type != ClickType.CLONE && Modules.SLOT_LOCK.locked(slot) || type == ClickType.SWAP && Modules.SLOT_LOCK.locked(button)) ci.cancel();
	}
}
