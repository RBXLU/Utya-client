package dev.utya.client.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class Drone extends AbstractTickableSoundInstance {
	private static final int LIFE = 32;
	private final Vec3 from, turn, to;
	private final int accent;
	private int age;

	public Drone(float yaw, Vec3 to, int accent) {
		super(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("utya", "drone")), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
		Vec3 away = Vec3.directionFromRotation(0, yaw + (random.nextBoolean() ? 42 : -42));
		from = to.add(away.scale(24)).add(0, 7, 0);
		turn = to.add(away.scale(10)).add(0, 7.5, 0);
		this.to = to;
		this.accent = accent;
		looping = true;
		volume = 4;
		move();
	}

	private Vec3 at(float age) {
		float t = Math.min(1, age / LIFE);
		t *= 0.6f + 0.4f * t;
		return from.lerp(turn, t).lerp(turn.lerp(to, t), t);
	}

	private void move() {
		Vec3 p = at(age);
		x = p.x;
		y = p.y;
		z = p.z;
		pitch = 0.5f + 0.3f * age / LIFE;
	}

	@Override
	public void tick() {
	}

	public boolean fly() {
		age++;
		move();
		Vec3 tail = at(age - 2);
		Fx.spawn(Fx.Shape.GLOW, tail.x, tail.y, tail.z, accent, 0.22f, 12);
		if (age == LIFE) stop();
		return age == LIFE;
	}

	public void extract(Ribbons frame, float partial) {
		float time = Math.min(LIFE, age + partial);
		Vector3f pos = at(time).subtract(frame.eye()).toVector3f(), ahead = at(time).subtract(at(time - 0.5f)).toVector3f();
		Matrix4f body = new Matrix4f().translate(pos).rotateTowards(ahead, new Vector3f(0, 1, 0)).rotateZ(0.12f * Mth.sin(time * 0.35f)).scale(1.3f * Math.min(1, time / 4));
		Matrix4f propeller = new Matrix4f(body).rotateZ(time * 2.6f);
		frame.solid((pose, buf) -> {
			draw(pose, buf, DroneMesh.BODY, body);
			draw(pose, buf, DroneMesh.PROPELLER, propeller);
		});
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer buf, List<DroneMesh.Vertex> mesh, Matrix4f m) {
		Vector3f p = new Vector3f(), n = new Vector3f();
		for (DroneMesh.Vertex v : mesh) {
			v.normal().mulDirection(m, n).normalize();
			buf.addVertex(pose, v.pos().mulPosition(m, p)).setColor(v.rgb()).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF00000).setNormal(pose, n);
		}
	}
}
