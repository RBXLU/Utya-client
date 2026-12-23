package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.UtyaClient;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class HitSound extends Module {
	public static final Holder<SoundEvent> QUACK = custom("quack");
	private static final Holder<SoundEvent> DROP = custom("drop"), CRYSTAL = custom("crystal"), CHORD = custom("chord");
	private final ModeSetting sound = add(new ModeSetting("Звук", "Кря", "Колокольчик", "Пинг", "Опыт", "Аметист", "Стрела", "Клик", "Капля", "Кристалл", "Аккорд"));
	private final NumSetting volume = add(new NumSetting("Громкость", 0.6, 0.05, 1, 0.05));
	private final NumSetting pitch = add(new NumSetting("Тон", 1, 0.5, 2, 0.05));

	public HitSound() {
		super("Звук удара", "Свой звук при каждом попадании по игроку", Category.COMBAT, Icons.VOLUME);
	}

	static Holder<SoundEvent> custom(String id) {
		return Holder.direct(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(UtyaClient.ID, id)));
	}

	public void onHit() {
		if (enabled && !Modules.FOCUS.hidesCombat()) play();
	}

	public void preview(ModeSetting mode) {
		if (mode == sound) play();
	}

	private void play() {
		Holder<SoundEvent> event = switch (sound.get()) {
			case "Колокольчик" -> SoundEvents.NOTE_BLOCK_BELL;
			case "Пинг" -> SoundEvents.NOTE_BLOCK_PLING;
			case "Опыт" -> Holder.direct(SoundEvents.EXPERIENCE_ORB_PICKUP);
			case "Аметист" -> Holder.direct(SoundEvents.AMETHYST_BLOCK_CHIME);
			case "Стрела" -> Holder.direct(SoundEvents.ARROW_HIT_PLAYER);
			case "Клик" -> SoundEvents.UI_BUTTON_CLICK;
			case "Капля" -> DROP;
			case "Кристалл" -> CRYSTAL;
			case "Аккорд" -> CHORD;
			default -> QUACK;
		};
		mc.getSoundManager().play(SimpleSoundInstance.forUI(event.value(), pitch.f(), volume.f()));
	}
}
