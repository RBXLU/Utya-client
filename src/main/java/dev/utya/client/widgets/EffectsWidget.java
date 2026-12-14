package dev.utya.client.widgets;

import dev.utya.client.module.Widget;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class EffectsWidget extends Widget {
	private static final String[] ROMAN = {"", "", " II", " III", " IV", " V"};
	private static final float ROW = 16, PAD = 5, TEXT = 7.5f;
	private final BoolSetting hideVanilla = add(new BoolSetting("Скрыть стандартные значки", true));
	private final List<MobEffectInstance> sample = List.of(new MobEffectInstance(MobEffects.SPEED, 1800, 1), new MobEffectInstance(MobEffects.STRENGTH, 900), new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 3600));
	private final Anim width = new Anim(80), height = new Anim(0);
	private List<MobEffectInstance> effects = List.of();

	public EffectsWidget() {
		super("Эффекты", "Активные эффекты зелий и сколько им осталось", Icons.FLASK, 0.992, 0.015);
	}

	public boolean hidesVanilla() {
		return enabled && hideVanilla.on();
	}

	@Override
	protected boolean visible() {
		return mc.player != null && !mc.player.getActiveEffects().isEmpty();
	}

	@Override
	protected float w(boolean preview) {
		effects = mc.player == null ? List.of() : mc.player.getActiveEffects().stream().sorted(Comparator.comparingInt(MobEffectInstance::getDuration).reversed()).toList();
		if (effects.isEmpty() && preview) effects = sample;
		float target = 0;
		for (MobEffectInstance e : effects) target = Math.max(target, Font2D.MEDIUM.width(name(e), TEXT) + Font2D.BOLD.width(time(e), TEXT));
		return width.update(target + 28 + PAD * 2, 0.25f);
	}

	@Override
	protected float h(boolean preview) {
		return height.update(Math.max(effects.size(), 1) * ROW + PAD * 2 - 2, 0.25f);
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		g.enableScissor(0, 0, (int) Math.ceil(w), (int) Math.ceil(h));
		float y = PAD - 1;
		for (MobEffectInstance e : effects) {
			float cy = y + ROW / 2;
			g.blitSprite(GuiPipeline.TEXTURED, Hud.getMobEffectSprite(e.getEffect()), (int) PAD, (int) cy - 6, 12, 12, Render2D.tint(0xFFFFFFFF));
			boolean bad = e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
			Font2D.MEDIUM.draw(g, name(e), PAD + 17, cy, TEXT, bad ? 0xFFFF8080 : Theme.TEXT);
			Font2D.BOLD.drawRight(g, time(e), w - PAD - 2, cy, TEXT, !e.isInfiniteDuration() && e.getDuration() < 200 ? Theme.ACCENT : Theme.MUTED);
			y += ROW;
		}
		g.disableScissor();
	}

	private static String name(MobEffectInstance e) {
		int level = e.getAmplifier() + 1;
		return e.getEffect().value().getDisplayName().getString() + (level < ROMAN.length ? ROMAN[level] : " " + level);
	}

	private static String time(MobEffectInstance e) {
		if (e.isInfiniteDuration()) return "∞";
		int s = e.getDuration() / 20;
		return s / 60 + ":" + String.format("%02d", s % 60);
	}
}
