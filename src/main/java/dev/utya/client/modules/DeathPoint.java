package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class DeathPoint extends Module {
	private @Nullable Vec3 point;
	private @Nullable ResourceKey<Level> dimension;
	private boolean dead;

	public DeathPoint() {
		super("Точка смерти", "Показывает, где ты погиб и сколько до вещей", Category.WORLD, Icons.SKULL);
		enabled = true;
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null) return;
		if (mc.player.isDeadOrDying() && !dead) {
			point = mc.player.position();
			dimension = mc.level.dimension();
			BlockPos p = mc.player.blockPosition();
			Toasts.push(Utya.CRY, "Ты погиб", p.getX() + " " + p.getY() + " " + p.getZ());
		}
		dead = mc.player.isDeadOrDying();
		if (point != null && !dead && mc.player.position().distanceToSqr(point) < 9) point = null;
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		if (point == null || dead || mc.player == null || mc.level.dimension() != dimension) return;
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		float[] d = Render2D.project(point.add(0, 1, 0), cx, cy);
		float k = Math.min(1, Math.min((cx - 40) / Math.max(Math.abs(d[0]), 1e-3f), (cy - 30) / Math.max(Math.abs(d[1]), 1e-3f)));
		float x = cx + d[0] * k, y = cy + d[1] * k;
		String dist = Lang.tr("%d м").formatted((int) Math.sqrt(mc.player.distanceToSqr(point)));
		float w = Font2D.MEDIUM.width(dist, 7) + 26, h = 15;
		Render2D.shadow(g, x - w / 2, y - h / 2 + 1, w, h, 4, 0x4D000000);
		Render2D.roundRect(g, x - w / 2, y - h / 2, w, h, h / 2, Theme.WIDGET);
		Render2D.border(g, x - w / 2, y - h / 2, w, h, h / 2, 0x66FF5A5A);
		Font2D.ICON.icon(g, Icons.SKULL, x - w / 2 + 9, y, 7.5f, 0, 0xFFFF6B6B);
		Font2D.MEDIUM.draw(g, dist, x - w / 2 + 17, y, 7, Theme.TEXT);
	}
}
