package dev.utya.client.widgets;

import dev.utya.client.module.Widget;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

public class CompassWidget extends Widget {
	private static final String[] LABELS = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"};
	private static final float W = 150, H = 18, SPAN = 140;

	public CompassWidget() {
		super("Компас", "Полоса со сторонами света над прицелом", Icons.COMPASS, 0.5, 0.09);
	}

	@Override
	protected float w(boolean preview) {
		return W;
	}

	@Override
	protected float h(boolean preview) {
		return H;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		float bearing = mc.player == null ? 0 : Mth.positiveModulo(mc.player.getYRot() + 180, 360);
		g.enableScissor(0, 0, (int) Math.ceil(w), (int) Math.ceil(h));
		for (int a = Mth.floor((bearing - SPAN / 2) / 15) * 15; a <= bearing + SPAN / 2; a += 15) {
			float x = w / 2 + (a - bearing) / SPAN * w;
			int deg = Math.floorMod(a, 360);
			Render2D.push(Math.clamp((1 - Math.abs(x - w / 2) / (w / 2)) * 2.5f, 0, 1));
			if (deg % 45 != 0) Render2D.rect(g, x - 0.5f, h / 2 - 2, 1, 4, Theme.DIM);
			else Font2D.BOLD.drawCentered(g, LABELS[deg / 45], x, h / 2, deg % 90 == 0 ? 8 : 6.5f, deg == 0 ? 0xFFFF6B6B : deg % 90 == 0 ? Theme.TEXT : Theme.MUTED);
			Render2D.pop();
		}
		g.disableScissor();
		Render2D.roundRect(g, w / 2 - 1, 1.5f, 2, 3, 1, Theme.ACCENT);
		Render2D.roundRect(g, w / 2 - 1, h - 4.5f, 2, 3, 1, Theme.ACCENT);
	}
}
