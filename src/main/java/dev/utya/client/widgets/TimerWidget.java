package dev.utya.client.widgets;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Widget;
import dev.utya.client.modules.HitSound;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Rules;
import dev.utya.client.util.SessionClock;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

public class TimerWidget extends Widget {
	private final ModeSetting mode = add(new ModeSetting("Режим", "Таймер", "Секундомер", "Bed Wars"));
	private final NumSetting minutes = add(new NumSetting("Минуты", 20, 1, 90, 1));
	private final BoolSetting repeat = add(new BoolSetting("Повторять", false));
	private final BoolSetting sound = add(new BoolSetting("Кряканье", true));
	private final SessionClock clock = new SessionClock();
	private String lastMode = "", text = "00:00";
	private int seconds = -1;

	public TimerWidget() {
		super("Таймер Ути", "Обратный отсчёт, секундомер или время с обнаружения Bed Wars", Category.UTIL, Icons.TIMER, 0.98, 0.55);
	}

	@Override
	protected boolean visible() {
		return !Rules.strict() && (!mode.is("Bed Wars") || Modules.ISLANDS.inBedWars());
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || !visible()) {
			clock.reset();
			return;
		}
		if (mc.isPaused()) return;
		if (!mode.is(lastMode)) {
			lastMode = mode.get();
			clock.reset();
		}
		if (clock.advance(mode.is("Таймер") ? minutes.i() : 0, repeat.on())) {
			Toasts.push(Utya.WOW, name, "Время вышло!");
			if (sound.on()) mc.getSoundManager().play(SimpleSoundInstance.forUI(HitSound.QUACK, 1, 0.5f));
		}
		if (clock.seconds() != seconds) {
			seconds = clock.seconds();
			text = SessionClock.format(seconds);
		}
	}

	@Override
	protected float w(boolean preview) {
		return 60;
	}

	@Override
	protected float h(boolean preview) {
		return 20;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		int c = !preview && mode.is("Таймер") && seconds <= 10 ? Theme.BAD : Theme.ACCENT;
		Font2D.ICON.icon(g, mode.is("Bed Wars") ? Icons.BED : Icons.TIMER, 11, 10, 9, 0, c);
		Font2D.BOLD.drawRight(g, preview ? "03:45" : text, w - 7, 10, 8, Theme.TEXT);
	}
}
