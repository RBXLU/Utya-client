package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

public class HealthPulse extends Module {
	private final NumSetting below = add(new NumSetting("Когда здоровья меньше", 8, 2, 16, 1));

	public HealthPulse() {
		super("Пульс здоровья", "Края экрана бьются красным, когда здоровья мало. Чем меньше, тем чаще", Category.VISUAL, Icons.PULSE);
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		if (mc.player == null || mc.player.isDeadOrDying() || mc.player.getHealth() >= below.f()) return;
		float danger = 1 - mc.player.getHealth() / below.f(), t = System.currentTimeMillis() % 100_000 / 1000f * (1 + danger * 1.2f);
		float beat = Mth.square(Math.max(Mth.sin(t * Mth.TWO_PI), 0)), w = g.guiWidth(), h = g.guiHeight(), b = Math.min(w, h) * 0.14f;
		int c = Render2D.alpha(0xFFE3262E, 0.3f + danger * 0.3f + beat * 0.4f);
		Render2D.shadow(g, -60, -60, 60, h + 120, b, c);
		Render2D.shadow(g, w, -60, 60, h + 120, b, c);
		Render2D.shadow(g, 0, -60, w, 60, b, c);
		Render2D.shadow(g, 0, h, w, 60, b, c);
	}
}
