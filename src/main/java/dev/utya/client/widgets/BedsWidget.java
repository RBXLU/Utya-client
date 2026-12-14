package dev.utya.client.widgets;

import dev.utya.client.Modules;
import dev.utya.client.module.Widget;
import dev.utya.client.modules.BedTeam;
import dev.utya.client.modules.IslandPointer.Island;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;

public class BedsWidget extends Widget {
	private static final float ROW = 12, HEAD = 17, PAD = 6, TEXT = 7.5f;
	private static final List<Island> SAMPLE = List.of(new Island(BlockPos.ZERO, BedTeam.RED), new Island(BlockPos.ZERO, BedTeam.BLUE),
		new Island(BlockPos.ZERO, BedTeam.LIME), new Island(BlockPos.ZERO, BedTeam.YELLOW));
	private final Anim height = new Anim(40);
	private List<Island> rows = List.of();

	public BedsWidget() {
		super("Кровати", "Какие кровати ещё стоят. Только в Bed Wars", Icons.BED, 0.992, 0.3);
		SAMPLE.get(1).alive = false;
	}

	@Override
	protected boolean visible() {
		return !Modules.ISLANDS.islands().isEmpty();
	}

	@Override
	protected float w(boolean preview) {
		List<Island> live = Modules.ISLANDS.islands();
		rows = (live.isEmpty() && preview ? SAMPLE : live).stream().sorted(Comparator.comparing(i -> i.team)).toList();
		float w = Font2D.BOLD.width("Кровати", TEXT) + 44;
		for (Island i : rows) w = Math.max(w, Font2D.MEDIUM.width(Lang.tr(i.team.title) + (Modules.ISLANDS.isOwn(i) ? "  " + Lang.tr("ты") : ""), TEXT) + 36);
		return w;
	}

	@Override
	protected float h(boolean preview) {
		return height.update(HEAD + rows.size() * ROW + PAD - 1, 0.2f);
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		long alive = rows.stream().filter(i -> i.alive).count();
		Font2D.ICON.icon(g, Icons.BED, PAD + 5, HEAD / 2 + 1, 8.5f, 0, Theme.ACCENT);
		Font2D.BOLD.draw(g, "Кровати", PAD + 14, HEAD / 2 + 1, TEXT, Theme.TEXT);
		Font2D.MEDIUM.drawRight(g, alive + "/" + rows.size(), w - PAD - 2, HEAD / 2 + 1, TEXT, Theme.MUTED);
		Render2D.rect(g, PAD, HEAD, w - PAD * 2, 0.5f, Theme.BORDER);
		g.enableScissor(0, 0, (int) Math.ceil(w), (int) Math.ceil(h));
		float y = HEAD + 2;
		for (Island i : rows) {
			float dead = i.alive ? 0 : Anim.since(i.changed, 450), cy = y + ROW / 2;
			String title = i.team.title;
			float tw = Font2D.MEDIUM.width(title, TEXT);
			Render2D.circle(g, PAD + 5, cy, 2.6f, ARGB.multiplyAlpha(0xFF000000 | i.team.rgb, 1 - dead * 0.6f));
			Font2D.MEDIUM.draw(g, title, PAD + 14, cy, TEXT, ARGB.srgbLerp(dead, Theme.TEXT, Theme.DIM));
			if (Modules.ISLANDS.isOwn(i)) Font2D.MEDIUM.draw(g, "ты", PAD + 18 + tw, cy, 6.5f, Theme.ACCENT);
			if (dead > 0) Render2D.rect(g, PAD + 13, cy - 0.4f, (tw + 2) * dead, 0.8f, Theme.DIM);
			Font2D.ICON.icon(g, i.alive ? Icons.CHECK : Icons.CLOSE, w - PAD - 5, cy, 7.5f, 0, i.alive ? Theme.GOOD : ARGB.multiplyAlpha(Theme.BAD, 0.4f + 0.6f * dead));
			y += ROW;
		}
		g.disableScissor();
	}
}
