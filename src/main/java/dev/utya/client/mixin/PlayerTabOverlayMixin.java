package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.utya.client.Modules;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
	@ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"))
	private Component utya$badge(Component name, PlayerInfo info) {
		return Modules.BADGE.mark(name, info.getProfile().id(), Modules.BADGE.tab);
	}
}
