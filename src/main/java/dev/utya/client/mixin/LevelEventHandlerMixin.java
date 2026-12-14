package dev.utya.client.mixin;

import dev.utya.client.Modules;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.JukeboxSong;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelEventHandler.class)
abstract class LevelEventHandlerMixin {
	@Inject(method = "playJukeboxSong", at = @At("TAIL"))
	private void utya$play(Holder<JukeboxSong> song, BlockPos pos, CallbackInfo ci) {
		Modules.ISLAND.onRecord(song.value().description().getString(), song.value().lengthInSeconds());
	}

	@Inject(method = "stopJukeboxSongAndNotifyNearby", at = @At("HEAD"))
	private void utya$stop(BlockPos pos, CallbackInfo ci) {
		Modules.ISLAND.onRecord(null, 0);
	}
}
