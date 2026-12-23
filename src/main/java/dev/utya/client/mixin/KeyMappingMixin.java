package dev.utya.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.utya.client.util.Clicks;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyMapping.class)
public class KeyMappingMixin {
	@Inject(method = "click", at = @At("HEAD"))
	private static void utya$click(InputConstants.Key key, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (key.equals(KeyBindingHelper.getBoundKeyOf(mc.options.keyAttack))) Clicks.click(true);
		if (key.equals(KeyBindingHelper.getBoundKeyOf(mc.options.keyUse))) Clicks.click(false);
	}
}
