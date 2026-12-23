package dev.utya.client.modules;

import dev.utya.client.UtyaClient;
import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Ribbons;
import dev.utya.client.util.Rules;
import dev.utya.client.util.Target;
import dev.utya.client.widgets.TargetWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class TargetEsp extends Module {
	private static final Identifier GLOW = Identifier.fromNamespaceAndPath(UtyaClient.ID, "textures/particle/glow.png");
	private final ModeSetting style = add(new ModeSetting("Стиль", "Души", "Кометы", "Кольцо", "Сияние", "Маркер"));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final BoolSetting health = add(new BoolSetting("Цвет по здоровью", false));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final NumSetting speed = add(new NumSetting("Скорость", 1, 0.5, 2, 0.1, "x"));
	private int age;

	public TargetEsp() {
		super("Метка цели", "Души, кометы, кольцо, сияние или маркер на игроке или мобе, с которым дерёшься. Сквозь стены не видно", Category.COMBAT, Icons.GHOST);
	}

	private @Nullable LivingEntity target() {
		LivingEntity t = Target.fight();
		return enabled && !Rules.funtime() && !Modules.FOCUS.hidesCombat() && t != null && mc.player != null && Target.fresh() && !t.isDeadOrDying() && !t.isInvisibleTo(mc.player) ? t : null;
	}

	private int rgb(LivingEntity t, float offset) {
		if (health.on()) return Mth.hsvToRgb(Math.clamp(TargetWidget.health(t) / Math.max(t.getMaxHealth(), 1), 0, 1) / 3, 0.65f, 1);
		return rainbow.on() ? Fx.rainbow(offset) : color.rgb();
	}

	@Override
	public void tick() {
		LivingEntity t = target();
		if (t == null || style.is("Маркер")) return;
		age++;
		if (style.is("Сияние")) return;
		Vec3 p = t.position();
		float h = t.getBbHeight(), r = (t.getBbWidth() / 2 + 0.3f) * size.f(), s = speed.f();
		if (style.is("Кольцо")) {
			float y = (Mth.sin(age * 0.1f * s) + 1) / 2 * h;
			for (int i = 0; i < 36; i++) {
				float a = i * Mth.TWO_PI / 36;
				Fx.spawn(Fx.Shape.GLOW, p.x + Mth.cos(a) * r, p.y + y, p.z + Mth.sin(a) * r, rgb(t, i / 36f), 0.12f * size.f(), 6);
			}
			return;
		}
		if (style.is("Кометы")) {
			for (int k = 0; k < 2; k++) for (int j = 0; j < 4; j++) {
				float a = (age + j / 4f) * 0.22f * s + k * Mth.PI;
				double x = p.x + Mth.cos(a) * r, y = p.y + h * (0.5f + 0.35f * Mth.sin(a * 0.5f + k * Mth.PI)), z = p.z + Mth.sin(a) * r;
				Fx.spawn(Fx.Shape.GLOW, x, y, z, rgb(t, k / 2f), 0.3f * size.f(), 14);
				if (j == 3) Fx.spawn(Fx.Shape.GLOW, x, y, z, rgb(t, k / 2f), 0.6f * size.f(), 2);
			}
			return;
		}
		for (int k = 0; k < 3; k++) for (int j = 0; j < 3; j++) {
			float a = (age + j / 3f) * 0.28f * s + k * Mth.TWO_PI / 3;
			Fx.spawn(Fx.Shape.GLOW, p.x + Mth.cos(a) * r, p.y + h * (0.55f + 0.3f * Mth.sin(a * 0.6f + k * 2.1f)), p.z + Mth.sin(a) * r, rgb(t, k / 3f), 0.15f * size.f(), 12);
		}
	}

	public void extract(Ribbons frame, float partial) {
		LivingEntity t = target();
		if (t == null || !style.is("Сияние")) return;
		Vec3 p = t.getPosition(partial);
		float h = t.getBbHeight(), r = (t.getBbWidth() / 2 + 0.25f) * size.f(), time = (age + partial) * 0.08f * speed.f();
		for (int e = 0; e < 14; e++) {
			float y = (Mth.sin(time - e * 0.05f) + 1) / 2 * h, fade = Mth.square(1 - e / 14f) * (e == 0 ? 1 : 0.4f);
			frame.begin(49);
			for (int i = 0; i <= 48; i++) {
				float a = i * Mth.TWO_PI / 48;
				frame.point(p.x + Mth.cos(a) * r, p.y + y, p.z + Mth.sin(a) * r, (e == 0 ? 0.07f : 0.05f) * size.f(), rgb(t, i / 48f), fade);
			}
		}
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		LivingEntity t = target();
		if (t == null || !style.is("Маркер") || !mc.player.hasLineOfSight(t)) return;
		Vec3 pos = t.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f, h = t.getBbHeight();
		float[] lo = Render2D.project(pos.add(0, h * 0.3, 0), cx, cy), hi = Render2D.project(pos.add(0, h * 0.7, 0), cx, cy);
		float x = cx + (lo[0] + hi[0]) / 2, y = cy + (lo[1] + hi[1]) / 2, s = Math.min((float) Math.hypot(hi[0] - lo[0], hi[1] - lo[1]) * size.f(), 120);
		if (Math.abs(x - cx) > cx + s || Math.abs(y - cy) > cy + s) return;
		int c = ARGB.srgbLerp(t.hurtTime / 10f, ARGB.opaque(rgb(t, 0)), 0xFFFF4D4D);
		float spin = System.currentTimeMillis() % 100_000 / 1000f * speed.f();
		Render2D.image(g, GLOW, x - s, y - s, s * 2, s * 2, 0, 0, 48, 48, 48, 48, ARGB.multiplyAlpha(c, 0.4f));
		square(g, x, y, s * 0.5f, spin, 1.6f, c);
		square(g, x, y, s * 0.3f, -spin * 1.5f, 1, ARGB.multiplyAlpha(c, 0.7f));
	}

	private static void square(GuiGraphicsExtractor g, float x, float y, float r, float angle, float width, int color) {
		for (int i = 0; i < 4; i++) {
			float a = angle + i * Mth.HALF_PI, b = a + Mth.HALF_PI;
			Render2D.line(g, x + Mth.cos(a) * r, y + Mth.sin(a) * r, x + Mth.cos(b) * r, y + Mth.sin(b) * r, width, color);
		}
	}
}
