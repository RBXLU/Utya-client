package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityHitboxDebugRenderer.class)
abstract class EntityHitboxDebugRendererMixin {
	@Inject(method = "showHitboxes", at = @At("HEAD"), cancellable = true)
	private void utya$hitboxes(Entity entity, float partialTicks, boolean server, CallbackInfo ci) {
		if (!server && Modules.HITBOXES.draw(entity, partialTicks)) ci.cancel();
	}
}
