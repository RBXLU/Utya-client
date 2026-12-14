package dev.utya.client.mixin;

import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.utya.client.modules.HitColor;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(OverlayTexture.class)
abstract class OverlayTextureMixin {
	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/textures/GpuTexture;close()V"))
	private void utya$keep(GpuTexture texture) {
		HitColor.overlay = texture;
	}
}
