package dev.utya.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.utya.client.Modules;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	@Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"))
	private void utya$outline(Entity entity, float partialTicks, CallbackInfoReturnable<EntityRenderState> cir) {
		int aim = Modules.TRAJECTORIES.outline(entity), color = aim != 0 ? aim : Modules.TEAM.outline(entity);
		if (color != 0) cir.getReturnValue().outlineColor = ARGB.opaque(color);
	}

	@ModifyReturnValue(method = "getNameTag", at = @At("RETURN"))
	private @Nullable Component utya$badge(@Nullable Component name, Entity entity) {
		return name != null && entity instanceof Player ? Modules.BADGE.mark(name, entity.getUUID(), Modules.BADGE.head) : name;
	}
}
