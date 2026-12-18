package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	private void utya$slotLock(@Nullable SlotWidget widget, int slotId, int button, ContainerInput input, CallbackInfo ci) {
		if (widget != null && input != ContainerInput.CLONE && Modules.SLOT_LOCK.locked(widget.slot()) || input == ContainerInput.SWAP && Modules.SLOT_LOCK.locked(button)) ci.cancel();
	}
}
