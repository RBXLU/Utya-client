package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.utya.client.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
	@Shadow
	private boolean visible;

	@ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"))
	private Component utya$badge(Component name, PlayerInfo info) {
		return Modules.BADGE.mark(name, info.getProfile().id(), Modules.BADGE.tab);
	}

	@Inject(method = "setVisible", at = @At("HEAD"))
	private void utya$open(boolean show, CallbackInfo ci) {
		if (show && !visible) Modules.UI_ANIM.onTab();
	}

	@WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V"))
	private void utya$slide(PlayerTabOverlay self, GuiGraphicsExtractor g, int width, Scoreboard scoreboard, Objective objective, Operation<Void> original) {
		g.pose().pushMatrix();
		Modules.UI_ANIM.tab(g);
		original.call(self, g, width, scoreboard, objective);
		g.pose().popMatrix();
	}
}
