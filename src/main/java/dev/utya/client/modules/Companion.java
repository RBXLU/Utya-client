package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Target;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Utya;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

public class Companion extends Module {
	private final ModeSetting side = add(new ModeSetting("Где летает", "Справа", "Слева"));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.5, 2, 0.1, "x"));
	private final BoolSetting firstPerson = add(new BoolSetting("В первом лице", true));
	private final BoolSetting phrases = add(new BoolSetting("Реплики", true));
	private final BoolSetting quack = add(new BoolSetting("Кряканье", true));
	private final BoolSetting hideInFight = add(new BoolSetting("Прятаться в бою", true));
	private final Anim shown = new Anim(1);
	private @Nullable Vec3 pos;
	private Utya mood = Utya.COOL;
	private String phrase = "";
	private long moodUntil, changed, phraseAt, idleSince, frame;
	private float tilt, lastX, lastLook;
	private boolean low;
	private Vec3 lastPlayer = Vec3.ZERO;

	public Companion() {
		super("Утя-компаньон", "Утя летает рядом, радуется победам, пугается взрывов и грустит, когда мало здоровья", Category.VISUAL, Icons.BIRD);
		enabled = true;
	}

	public void celebrate() {
		react(Utya.LIKE, "Кря!", 3000, true);
	}

	public void explosion(Vec3 center) {
		if (mc.player != null && mc.player.position().distanceTo(center) < 24) react(Utya.WOW, "Ого!", 2000, false);
	}

	private void react(Utya m, String text, long ms, boolean sound) {
		if (!enabled) return;
		set(m);
		moodUntil = System.currentTimeMillis() + ms;
		phrase = text;
		phraseAt = System.currentTimeMillis();
		if (sound && quack.on()) mc.getSoundManager().play(SimpleSoundInstance.forUI(HitSound.QUACK, 1.1f, 0.8f));
	}

	private void set(Utya m) {
		if (m == mood) return;
		mood = m;
		changed = System.currentTimeMillis();
	}

	@Override
	public void tick() {
		if (!enabled || mc.player == null) return;
		long now = System.currentTimeMillis();
		Vec3 p = mc.player.position();
		float look = mc.player.getYRot() + mc.player.getXRot();
		if (p.distanceToSqr(lastPlayer) > 0.0025 || Math.abs(look - lastLook) > 0.5f || mc.player.hurtTime > 0) idleSince = now;
		lastPlayer = p;
		lastLook = look;
		boolean nowLow = mc.player.getHealth() <= mc.player.getMaxHealth() * 0.3f;
		if (nowLow && !low) react(Utya.CRY, "Осторожно!", 2500, false);
		low = nowLow;
		if (mc.player.hurtTime == 9 && !low) react(Utya.WOW, "", 600, false);
		if (now > moodUntil) set(low ? Utya.CRY : Utya.COOL);
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		if (!enabled || mc.player == null) return;
		Camera cam = mc.gameRenderer.mainCamera();
		boolean first = !cam.isDetached();
		if (first && !firstPerson.on()) {
			pos = null;
			return;
		}
		float a = shown.update(hideInFight.on() && (Target.fresh() || mc.player.hurtTime > 0) ? 0 : 1, 0.12f);
		if (a < 0.01f) return;
		long now = System.currentTimeMillis();
		float dt = Math.min((now - frame) / 1000f, 0.1f), dir = side.is("Слева") ? -1 : 1, s = size.f();
		frame = now;
		Vec3 target;
		if (first) {
			Vector3fc f = cam.forwardVector(), l = cam.leftVector(), u = cam.upVector();
			target = cam.position().add(f.x() * 1.7 - l.x() * dir * 0.85 + u.x() * 0.32, f.y() * 1.7 - l.y() * dir * 0.85 + u.y() * 0.32, f.z() * 1.7 - l.z() * dir * 0.85 + u.z() * 0.32);
		} else {
			float yaw = mc.player.getYRot() * Mth.DEG_TO_RAD;
			target = mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)).add(-Mth.cos(yaw) * dir * 0.9, mc.player.getEyeHeight() + 0.25, -Mth.sin(yaw) * dir * 0.9);
		}
		boolean asleep = now - idleSince > 30_000;
		float time = now % 3_600_000 / 1000f;
		target = target.add(0, Mth.sin(time * (asleep ? 1.1f : 2.2f)) * 0.05, 0);
		pos = pos == null || pos.distanceToSqr(target) > 64 ? target : pos.lerp(target, 1 - Math.exp(-dt * 7));
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		float[] c = Render2D.project(pos, cx, cy), top = Render2D.project(pos.add(0, (first ? 0.17 : 0.26) * s, 0), cx, cy);
		if (Math.abs(c[0]) > cx * 1.5f || Math.abs(c[1]) > cy * 1.5f) return;
		float half = Math.min(Math.abs(c[1] - top[1]), 80), x = cx + c[0], y = cy + c[1];
		tilt = Mth.lerp(0.15f, tilt, Math.clamp((x - lastX) * 0.03f, -0.35f, 0.35f));
		lastX = x;
		float pop = 1 + 0.22f * Mth.sin(Math.clamp((now - changed) / 350f, 0, 1) * Mth.PI);
		mood.draw(g, x, y, half * 2 * pop, tilt, a);
		if (asleep) for (int i = 0; i < 3; i++) {
			float t = (time / 1.4f + i / 3f) % 1;
			Font2D.BOLD.draw(g, "z", x + half * (0.5f + t * 0.6f), y - half * (0.6f + t * 1.1f), 6 + t * 5, Render2D.alpha(Theme.TEXT, a * Mth.sin(t * Mth.PI)));
		}
		float said = (now - phraseAt) / 1800f;
		if (!phrases.on() || phrase.isEmpty() || said >= 1) return;
		float fade = Math.min(1, Math.min(said * 8, (1 - said) * 4)), w = Font2D.BOLD.width(phrase, 7.5f) + 14, by = y - half - 14 - said * 4;
		Render2D.push(fade * a);
		Render2D.roundRect(g, x - w / 2, by - 7, w, 14, 7, Theme.WIDGET);
		Render2D.border(g, x - w / 2, by - 7, w, 14, 7, Theme.ACCENT);
		Font2D.BOLD.drawCentered(g, phrase, x, by, 7.5f, Theme.TEXT);
		Render2D.pop();
	}
}
