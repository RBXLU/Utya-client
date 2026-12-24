package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Drone;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Ribbons;
import dev.utya.client.util.Target;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class KillEffect extends Module {
	private final ModeSetting style = add(new ModeSetting("Эффект", "Молния", "Души", "Взрыв", "Герань"));
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final BoolSetting sound = add(new BoolSetting("Звук", true));
	private final List<Drone> drones = new ArrayList<>();
	private final RandomSource random = RandomSource.create();
	private @Nullable LivingEntity tracked;
	private Vec3 last = Vec3.ZERO;
	private boolean done;
	private int bolts = Integer.MIN_VALUE;

	public KillEffect() {
		super("Эффект убийства", "Молния, души, взрыв частиц или дрон, когда побеждаешь игрока или моба", Category.COMBAT, Icons.STORM);
	}

	@Override
	public void tick() {
		if (mc.level == null) drones.clear();
		else if (!mc.isPaused()) drones.removeIf(this::fly);
		LivingEntity t = Target.fight();
		if (t != tracked) {
			tracked = t;
			done = false;
		}
		if (t == null || done) return;
		if (t.isDeadOrDying()) play(t.position());
		else last = t.position();
	}

	public void onChat(String text) {
		if (tracked == null || done || mc.player == null || !Target.fresh()) return;
		int victim = text.indexOf(tracked.getName().getString()), killer = text.indexOf(mc.player.getName().getString());
		if (victim >= 0 && killer > victim) play(last);
	}

	private boolean fly(Drone drone) {
		if (!drone.fly()) return false;
		Vec3 p = new Vec3(drone.getX(), drone.getY(), drone.getZ());
		Modules.EXPLOSIONS.explode(p, 2.5f);
		sound(p, SoundEvents.GENERIC_EXPLODE.value(), 2, 1);
		return true;
	}

	public void extract(Ribbons frame, float partial) {
		for (Drone drone : drones) drone.extract(frame, partial);
	}

	private void play(Vec3 p) {
		done = true;
		Modules.COMPANION.celebrate();
		if (!enabled || mc.level == null) return;
		int rgb = rainbow.on() ? Fx.rainbow(0) : color.rgb();
		switch (style.get()) {
			case "Молния" -> {
				LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(mc.level, EntitySpawnReason.TRIGGERED);
				if (bolt == null) return;
				bolt.setId(bolts++);
				bolt.snapTo(p);
				bolt.setVisualOnly(true);
				bolt.setSilent(true);
				mc.level.addEntity(bolt);
				sound(p, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2f, 1);
				sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5f, 1.3f);
			}
			case "Души" -> {
				for (int i = 0; i < 28; i++) {
					float a = i * 0.9f, r = 0.15f + random.nextFloat() * 0.3f;
					Fx.spawn(Fx.Shape.GLOW, p.x + Mth.cos(a) * r, p.y + 0.2 + random.nextFloat() * 1.6, p.z + Mth.sin(a) * r, rainbow.on() ? Fx.rainbow(i * 0.03f) : rgb, 0.18f, 30 + random.nextInt(15))
						.velocity(0, 0.05 + random.nextFloat() * 0.05, 0).sway(0.004f).twinkle(0.4f);
				}
				Fx.spawn(Fx.Shape.RING, p.x, p.y + 0.05, p.z, rgb, 1.2f, 26).flat();
				sound(p, SoundEvents.SOUL_ESCAPE.value(), 2, 0.8f);
			}
			case "Герань" -> {
				Drone drone = new Drone(mc.player.getYRot(), p.add(0, 0.3, 0), rgb);
				drones.add(drone);
				if (sound.on()) mc.getSoundManager().play(drone);
			}
			default -> {
				for (int i = 0; i < 40; i++) {
					Vec3 v = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(0.15 + random.nextFloat() * 0.25);
					Fx.spawn(Fx.Shape.SPARKLE, p.x, p.y + 1, p.z, rainbow.on() ? Fx.rainbow(i * 0.025f) : rgb, 0.12f, 20 + random.nextInt(10)).velocity(v.x, v.y, v.z).gravity(0.02f, 0.88f).spin(0.2f);
				}
				Fx.spawn(Fx.Shape.GLOW, p.x, p.y + 1, p.z, rgb, 1, 10);
				Fx.spawn(Fx.Shape.RING, p.x, p.y + 0.05, p.z, rgb, 1.6f, 22).flat();
				sound(p, SoundEvents.FIREWORK_ROCKET_BLAST, 1.5f, 1.2f);
			}
		}
	}

	private void sound(Vec3 p, SoundEvent event, float volume, float pitch) {
		if (sound.on()) mc.level.playLocalSound(p.x, p.y, p.z, event, SoundSource.PLAYERS, volume, pitch, false);
	}
}
