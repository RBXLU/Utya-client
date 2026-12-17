package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class DamageNumbers extends Module {
	private static final long LIFE = 1000;
	private final BoolSetting heal = add(new BoolSetting("Лечение", false));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final RandomSource random = RandomSource.create();
	private final List<Pop> pops = new ArrayList<>();
	private Map<Integer, Float> health = new HashMap<>();

	private record Pop(Vec3 pos, float value, long at) {
	}

	public DamageNumbers() {
		super("Числа урона", "Сколько урона получил моб или игрок, всплывает над ним. Сквозь стены не видно", Category.COMBAT, Icons.HEART_CRACK);
	}

	@Override
	public void tick() {
		if (!enabled || mc.level == null || mc.player == null) {
			health.clear();
			return;
		}
		Map<Integer, Float> now = new HashMap<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof LivingEntity l) || l == mc.player || l.distanceToSqr(mc.player) > 576) continue;
			float hp = l.getHealth();
			Float was = health.get(l.getId());
			now.put(l.getId(), hp);
			if (was != null && !Modules.FOCUS.hidesCombat() && Math.abs(hp - was) > 0.05f && (hp < was || heal.on()) && mc.player.hasLineOfSight(l))
				pops.add(new Pop(l.position().add(random.nextGaussian() * 0.25, l.getBbHeight() + 0.2, random.nextGaussian() * 0.25), hp - was, System.currentTimeMillis()));
		}
		health = now;
		pops.removeIf(p -> System.currentTimeMillis() - p.at > LIFE);
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		if (!enabled || pops.isEmpty()) return;
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		for (Pop p : pops) {
			float t = (System.currentTimeMillis() - p.at) / (float) LIFE;
			Vec3 pos = p.pos.add(0, t * 0.6, 0);
			float[] s = Render2D.project(pos, cx, cy);
			if (Math.abs(s[0]) > cx || Math.abs(s[1]) > cy) continue;
			float text = Math.clamp(48 / (float) pos.distanceTo(eye), 5f, 11f) * size.f() * (t < 0.15f ? 0.6f + t / 0.15f * 0.4f : 1);
			int color = p.value > 0 ? 0xFF6CFF8A : p.value <= -4 ? 0xFFFF5A3C : 0xFFFFD25A;
			String value = String.format(Locale.ROOT, "%.1f", Math.abs(p.value)).replace(".0", "");
			Font2D.BOLD.drawCentered(g, (p.value > 0 ? "+" : "") + value, cx + s[0], cy + s[1], text, ARGB.multiplyAlpha(color, 1 - t * t));
		}
	}
}
