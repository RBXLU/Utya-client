package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LightTexture.class)
abstract class LightTextureMixin {
	@ModifyArg(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;", ordinal = 0))
	private float utya$fullbright(float ambient) {
		return Modules.FULLBRIGHT.enabled && !Minecraft.getInstance().player.hasEffect(MobEffects.DARKNESS) ? Math.max(ambient, Modules.FULLBRIGHT.strength.f()) : ambient;
	}
}
