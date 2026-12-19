package dev.utya.client.widgets;

import dev.utya.client.Modules;
import dev.utya.client.module.Widget;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class FrameWidget extends Widget {
	private final float[] peaks = new float[48];
	private int next;
	private long last, start;
	private float peak;
	private String reading = "";

	public FrameWidget() {
		super("Время кадра", "Пики за 50 мс и линия целевого FPS", Icons.CHART, 0.98, 0.65);
	}

	@Override
	protected float w(boolean preview) {
		return 112;
	}

	@Override
	protected float h(boolean preview) {
		return 44;
	}

	private void sample(long now) {
		if (last == 0 || now - last > 1_000_000_000L) {
			Arrays.fill(peaks, 0);
			start = last = now;
			peak = 0;
			reading = "";
			return;
		}
		peak = Math.max(peak, (now - last) / 1e6f);
		last = now;
		if (now - start < 50_000_000L) return;
		peaks[next] = peak;
		next = (next + 1) % peaks.length;
		int tenths = Math.round(peak * 10);
		reading = mc.getFps() + " FPS   " + tenths / 10 + "." + tenths % 10 + " ms";
		peak = 0;
		start = now;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		if (preview || !enabled || mc.isPaused()) last = 0;
		else sample(System.nanoTime());
		panel(g, w, h);
		Font2D.ICON.icon(g, Icons.CHART, 11, 10, 8, 0, Theme.ACCENT);
		Font2D.BOLD.drawRight(g, preview ? "120 FPS   8.3 ms" : reading, w - 8, 10, 7, Theme.TEXT);
		float budget = 1000 / Modules.ADAPTIVE.target.f();
		for (int i = 0; i < peaks.length; i++) {
			float ratio = preview ? (i % 15 == 3 ? 1.9f : 0.7f + (i % 5) * 0.06f) : peaks[(next + i) % peaks.length] / budget;
			float bar = Math.min(20, ratio * 8);
			if (bar > 0) Render2D.rect(g, 8 + i * 2, 37 - bar, 1.5f, bar, ratio > 1.1f ? Theme.BAD : Theme.ACCENT);
		}
		Render2D.rect(g, 7, 29, 98, 0.75f, 0x99FFFFFF);
	}
}
