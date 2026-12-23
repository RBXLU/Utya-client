package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class Explosions extends Module {
	private static final int[] SPARKS = {0xFFB347, 0xFF8A2A, 0xFFE07A}, FIRE = {0xFF7A1F, 0xFF9A3C, 0xFFC15A}, SMOKE = {0x2E2B29, 0x3B3734, 0x4A4542};
	private final BoolSetting smoke = add(new BoolSetting("Гриб из дыма", true));
	private final RandomSource random = RandomSource.create();

	public Explosions() {
		super("Взрывы", "Огненный шар, ударная волна, искры и клубы дыма вместо стандартного взрыва", Category.WORLD, Icons.BOMB);
	}

	public boolean replaces(ClientboundExplodePacket packet) {
		return enabled && (packet.explosionParticle() == ParticleTypes.EXPLOSION || packet.explosionParticle() == ParticleTypes.EXPLOSION_EMITTER);
	}

	public void explode(Vec3 c, float power) {
		Fx.spawn(Fx.Shape.RING, c.x, c.y + 0.1, c.z, 0xFFD9A0, power * 0.9f, 14).flat();
		Fx.spawn(Fx.Shape.GLOW, c.x, c.y + 0.5, c.z, 0xFFE9B0, power * 0.3f, 9).grow();
		for (int i = 0; i < 8; i++) {
			Vec3 v = direction(0.06 * Math.sqrt(power / 4));
			Fx.spawn(Fx.Shape.GLOW, c.x, c.y + 0.5, c.z, FIRE[random.nextInt(FIRE.length)], power * 0.3f, 10 + random.nextInt(6)).velocity(v.x, v.y, v.z).gravity(0, 0.85f).grow();
		}
		for (int i = 0; i < 12 + power * 6; i++) {
			Vec3 v = direction((0.15 + random.nextFloat() * 0.25) * Math.sqrt(power / 4));
			Fx.spawn(Fx.Shape.SPARKLE, c.x, c.y + 0.5, c.z, SPARKS[random.nextInt(SPARKS.length)], 0.1f + random.nextFloat() * 0.05f, 18 + random.nextInt(12)).velocity(v.x, v.y, v.z).gravity(0.03f, 0.9f).spin(0.2f);
		}
		if (!smoke.on()) return;
		float up = power * 0.14f / 1.85f, side = 0.026f * power;
		puff(c, 0, power * 0.09f / 1.85f, 0, power);
		for (float[] d : new float[][] {{0, 0}, {side, 0}, {-side, 0}, {0, side}, {0, -side}}) puff(c, d[0], up, d[1], power);
	}

	private void puff(Vec3 c, float dx, float dy, float dz, float power) {
		for (int i = 0; i < 4; i++)
			Fx.spawn(Fx.Shape.GLOW, c.x, c.y + 0.3, c.z, SMOKE[random.nextInt(SMOKE.length)], power * 0.22f * (0.8f + random.nextFloat() * 0.4f), 50 + random.nextInt(20))
				.velocity(dx * (0.7 + random.nextDouble() * 0.6), dy * (0.7 + random.nextDouble() * 0.6), dz * (0.7 + random.nextDouble() * 0.6)).gravity(-0.01f, 0.9f).grow().lit();
	}

	private Vec3 direction(double speed) {
		return new Vec3(random.nextGaussian(), random.nextGaussian() + 0.5, random.nextGaussian()).normalize().scale(speed);
	}
}
