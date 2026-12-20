package dev.utya.client.gui;

import dev.utya.client.Presets.Scene;
import dev.utya.client.util.Render2D;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

final class PresetPreview {
	static void draw(GuiGraphicsExtractor g, Scene scene, float x, float y) {
		float t = System.currentTimeMillis() % 6000 / 6000f;
		for (int i = 0; i < 6; i++)
			Render2D.roundRect(g, x, y + i * 3, 56, 30 - i * 3, 6, ARGB.srgbLerp(i / 5f, scene.top, scene.horizon));
		float sun = scene == Scene.NEON ? 15 : 39;
		Render2D.circle(g, x + sun, y + 11, 8, Render2D.alpha(scene.light, 0.2f));
		Render2D.circle(g, x + sun, y + 11, 5, scene.light);
		if (scene == Scene.NEON) Render2D.circle(g, x + sun + 2, y + 9, 4.5f, scene.top);
		for (int i = 0; i < 4; i++) {
			float h = i % 2 == 0 ? 11 : 8;
			Render2D.roundRect(g, x + i * 12, y + 30 - h, 20, h, 5, ARGB.srgbLerp(0.68f, scene.top, 0xFF101222));
		}
		for (int i = 0; i < 10; i++) {
			float p = (t + i * 0.37f) % 1;
			float px = x + 5 + i * 5 + 2 * Mth.sin(p * Mth.TWO_PI);
			if (scene == Scene.NEON) {
				float py = y + 18 + Mth.sin(p * Mth.TWO_PI + i * 0.3f) * 4;
				Render2D.circle(g, px, py, 1.8f, Render2D.alpha(scene.light, 0.25f));
				Render2D.circle(g, px, py, 0.8f, scene.light);
			} else {
				float py = y + 3 + p * 24;
				Render2D.line(g, px, py, px + Mth.cos(p * 12) * 2, py + 1.2f, 1.4f, Render2D.alpha(scene.light, Mth.sin(p * Mth.PI)));
			}
		}
	}
}
