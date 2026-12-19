package dev.utya.client.widgets;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Widget;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Rules;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class BankWidget extends Widget {
	private final ModeSetting resource = add(new ModeSetting("Ресурс", "Железо", "Золото", "Алмазы", "Изумруды"));
	private final NumSetting goal = add(new NumSetting("Цель", 16, 1, 128, 1));
	private final BoolSetting onlyBedWars = add(new BoolSetting("Только в Bed Wars", true));
	private final BoolSetting notify = add(new BoolSetting("Уведомление", true));
	private final Anim fill = new Anim(0);
	private int previous = -1, lastResource, lastGoal;

	public BankWidget() {
		super("Копилка Ути", "Выбери ресурс и сколько накопить на покупку", Category.BEDWARS, Icons.GEM, 0.02, 0.63);
	}

	@Override
	protected boolean visible() {
		return !Rules.strict() && (!onlyBedWars.on() || Modules.ISLANDS.inBedWars());
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null || mc.player.tickCount < 2 || !visible()) {
			previous = -1;
			return;
		}
		int index = resource.index(), target = goal.i(), count = Modules.RESOURCES.count(index);
		if (previous >= 0 && lastResource == index && lastGoal == target && previous < target && count >= target && notify.on())
			Toasts.push(Utya.LIKE, "Цель достигнута!", resource.get());
		previous = count;
		lastResource = index;
		lastGoal = target;
	}

	@Override
	protected float w(boolean preview) {
		return 126;
	}

	@Override
	protected float h(boolean preview) {
		return 30;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		int index = resource.index(), target = goal.i(), count = preview ? target * 2 / 3 : Modules.RESOURCES.count(index);
		float progress = fill.update(Math.min(1, (float) count / target), 0.18f);
		panel(g, w, h);
		(count >= target ? Utya.LIKE : Utya.COOL).draw(g, 4, 4, 22, 1);
		int color = Modules.RESOURCES.color(index);
		String amount = count + "/" + target;
		float room = w - 42 - Font2D.BOLD.width(amount, 7);
		Font2D.BOLD.draw(g, Font2D.BOLD.ellipsis(resource.get(), 7, room), 30, 11, 7, color);
		Font2D.BOLD.drawRight(g, amount, w - 7, 11, 7, Theme.TEXT);
		Render2D.roundRect(g, 30, 19, w - 37, 4, 2, Theme.OFF);
		if (progress > 0.001f) Render2D.roundRect(g, 30, 19, Math.max(4, (w - 37) * progress), 4, 2, color);
	}
}
