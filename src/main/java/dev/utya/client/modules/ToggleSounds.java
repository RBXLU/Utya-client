package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

public class ToggleSounds extends Module {
	private static final Holder<SoundEvent> ON = HitSound.custom("switch_on"), OFF = HitSound.custom("switch_off");
	private final NumSetting volume = add(new NumSetting("Громкость", 0.25, 0.05, 1, 0.05));
	private final NumSetting pitch = add(new NumSetting("Тон", 1, 0.5, 2, 0.05));

	public ToggleSounds() {
		super("Звуки модулей", "Разные звуки при включении и выключении модулей", Category.UTIL, Icons.VOLUME);
	}

	public void play(boolean active) {
		if (enabled) mc.getSoundManager().play(SimpleSoundInstance.forUI((active ? ON : OFF).value(), pitch.f(), volume.f()));
	}
}
