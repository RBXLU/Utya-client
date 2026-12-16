package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.utya.client.Modules;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
	@ModifyReturnValue(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("RETURN"))
	private boolean utya$selfName(boolean show, LivingEntity entity, double distance) {
		return show || Modules.SELF_NAME.shows(entity);
	}
}
