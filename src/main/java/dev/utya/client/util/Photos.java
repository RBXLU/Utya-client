package dev.utya.client.util;

import dev.utya.client.UtyaClient;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public final class Photos {
	private static final int W = 1440, H = 881;
	private static final long SHOW = 9000, FADE = 1600;
	private static final List<Identifier> LIST = IntStream.rangeClosed(1, 4).mapToObj(i -> Identifier.fromNamespaceAndPath(UtyaClient.ID, "textures/gui/title/" + i + ".png")).toList();

	public static void draw(GuiGraphicsExtractor g, int width, int height) {
		long now = System.currentTimeMillis(), n = now / SHOW, age = now % SHOW;
		if (age < FADE) photo(g, n - 1, age + SHOW, 1, width, height);
		photo(g, n, age, Anim.ease(age / (float) FADE), width, height);
	}

	private static void photo(GuiGraphicsExtractor g, long n, long age, float alpha, int width, int height) {
		g.pose().pushMatrix();
		g.pose().translate(width / 2f, height / 2f).scale(Math.max(width / (float) W, height / (float) H) * (1.02f + age / 150000f));
		g.blit(GuiPipeline.TEXTURED, LIST.get((int) (n % LIST.size())), -W / 2, -H / 2, 0, 0, W, H, W, H, ARGB.white(alpha));
		g.pose().popMatrix();
	}
}
