package dev.utya.client.util;

import dev.utya.client.Modules;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public final class Fx {
	public static final String[] NAMES = {"Свечение", "Искры", "Звёзды", "Сердца", "Снежинки", "Лепестки"};

	public enum Shape {
		GLOW, SPARKLE, STAR, HEART, SNOW, PETAL, RING, CHEVRON;

		final Identifier id = Identifier.fromNamespaceAndPath("utya", name().toLowerCase());
	}

	public static Shape shape(String name) {
		return switch (name) {
			case "Искры" -> Shape.SPARKLE;
			case "Звёзды" -> Shape.STAR;
			case "Сердца" -> Shape.HEART;
			case "Снежинки" -> Shape.SNOW;
			case "Лепестки" -> Shape.PETAL;
			default -> Shape.GLOW;
		};
	}

	public static int rainbow(float offset) {
		return Mth.hsvToRgb((System.currentTimeMillis() % 4000 / 4000f + offset) % 1, 0.6f, 1f);
	}

	public static P spawn(Shape shape, double x, double y, double z, int rgb, float size, int life) {
		Minecraft mc = Minecraft.getInstance();
		P p = new P(mc.level, x, y, z, shape, size, life);
		p.setColor(ARGB.redFloat(rgb), ARGB.greenFloat(rgb), ARGB.blueFloat(rgb));
		mc.particleEngine.add(p);
		return p;
	}

	public static class P extends SingleQuadParticle {
		private final float size, phase;
		private boolean grow, flat, lit, ambient;
		private float spin, sway, twinkle;

		P(ClientLevel level, double x, double y, double z, Shape shape, float size, int life) {
			super(level, x, y, z, Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(shape.id));
			this.size = size;
			this.grow = shape == Shape.RING;
			this.phase = random.nextFloat() * Mth.TWO_PI;
			this.lifetime = life;
			this.hasPhysics = false;
			this.friction = 0.9f;
			this.roll = this.oRoll = shape == Shape.HEART || shape == Shape.RING ? 0 : random.nextFloat() * Mth.TWO_PI;
		}

		public P velocity(double dx, double dy, double dz) {
			xd = dx;
			yd = dy;
			zd = dz;
			return this;
		}

		public P gravity(float g, float friction) {
			this.gravity = g;
			this.friction = friction;
			return this;
		}

		public P spin(float spin) {
			this.spin = spin;
			return this;
		}

		public P sway(float sway) {
			this.sway = sway;
			return this;
		}

		public P twinkle(float twinkle) {
			this.twinkle = twinkle;
			return this;
		}

		public P flat() {
			grow = flat = true;
			roll = oRoll = 0;
			return this;
		}

		public P ambient() {
			ambient = true;
			return this;
		}

		public P lit() {
			lit = true;
			return this;
		}

		public P grow() {
			grow = true;
			return this;
		}

		public P ground(float yaw) {
			flat = true;
			roll = oRoll = yaw;
			return this;
		}

		public P bounce() {
			hasPhysics = true;
			return this;
		}

		@Override
		public void tick() {
			super.tick();
			oRoll = roll;
			roll += spin;
			if (sway == 0) return;
			xd += Mth.sin(age * 0.11f + phase) * sway;
			zd += Mth.cos(age * 0.09f + phase) * sway;
		}

		@Override
		public void extract(QuadParticleRenderState state, Camera camera, float a) {
			if (ambient && Modules.FOCUS.hidesAmbient()) return;
			float t = Math.clamp((age + a) / lifetime, 0, 1);
			alpha = Math.min(1, t / 0.12f) * Math.min(1, (1 - t) / (grow ? 0.8f : 0.45f)) * (1 - twinkle + twinkle * (0.5f + 0.5f * Mth.sin((age + a) * 0.4f + phase)));
			quadSize = grow ? size * (0.25f + 1.75f * (1 - (1 - t) * (1 - t))) : size * (t < 0.12f ? 0.4f + t * 5 : 1 - (t - 0.12f) * 0.6f);
			super.extract(state, camera, a);
		}

		@Override
		public FacingCameraMode getFacingCameraMode() {
			return flat ? (target, camera, a) -> target.rotationX(-Mth.HALF_PI) : super.getFacingCameraMode();
		}

		@Override
		protected Layer getLayer() {
			return Layer.TRANSLUCENT;
		}

		@Override
		protected int getLightCoords(float a) {
			return lit ? super.getLightCoords(a) : 0xF000F0;
		}
	}
}
