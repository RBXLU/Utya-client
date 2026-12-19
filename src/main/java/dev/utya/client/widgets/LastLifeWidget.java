package dev.utya.client.widgets;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Widget;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Rules;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

public class LastLifeWidget extends Widget {
	private boolean lastLife;

	public LastLifeWidget() {
		super("Последняя жизнь", "Значок после сообщения о разрушении своей кровати", Category.BEDWARS, Icons.HEART_CRACK, 0.5, 0.19);
	}

	public void destroyed() {
		if (enabled && Modules.ISLANDS.inBedWars() && !Rules.strict()) lastLife = true;
	}

	@Override
	public void tick() {
		if (!enabled || !Modules.ISLANDS.inBedWars() || mc.player == null || mc.player.isDeadOrDying() || mc.player.isSpectator()) lastLife = false;
	}

	@Override
	protected boolean visible() {
		return lastLife;
	}

	@Override
	protected float w(boolean preview) {
		return 28 + Font2D.BOLD.width(name, 7);
	}

	@Override
	protected float h(boolean preview) {
		return 19;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		float beat = Mth.sin(System.currentTimeMillis() % 1200 * Mth.TWO_PI / 1200);
		Font2D.ICON.icon(g, icon, 10, h / 2, 8.5f + beat, 0, Theme.BAD);
		Font2D.BOLD.draw(g, name, 20, h / 2, 7, Theme.TEXT);
	}
}
