package dev.utya.client.util;

import dev.utya.client.UtyaClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

public enum Utya {
	COOL("utya_cool"),
	WOW("utya_wow"),
	LIKE("utya_like"),
	CRY("utya_cry");

	private final Identifier texture;

	Utya(String file) {
		texture = Identifier.fromNamespaceAndPath(UtyaClient.ID, "textures/gui/" + file + ".png");
	}

	public void draw(GuiGraphicsExtractor g, float x, float y, float size, float angle, float alpha) {
		float gs = Minecraft.getInstance().getWindow().getGuiScale();
		int frame = (int) (System.currentTimeMillis() / 50 % 60), px = Math.round(size * gs);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().rotate(angle);
		g.pose().scale(1 / gs, 1 / gs);
		g.blit(GuiPipeline.TEXTURED, texture, -px / 2, -px / 2, frame % 8 * 128, frame / 8 * 128, px, px, 128, 128, 1024, 1024, Render2D.alpha(0xFFFFFFFF, alpha));
		g.pose().popMatrix();
	}

	public void draw(GuiGraphicsExtractor g, float x, float y, float size, float alpha) {
		int frame = (int) (System.currentTimeMillis() / 50 % 60);
		Render2D.sprite(g, texture, x, y, size, frame, 128, 1024, Render2D.alpha(0xFFFFFFFF, alpha));
	}
}
