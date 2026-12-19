package dev.utya.client.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class DuckMesh {
	private static final int[][] FACES = {{0, 1, 5, 4}, {2, 6, 7, 3}, {0, 4, 6, 2}, {1, 3, 7, 5}, {0, 2, 3, 1}, {4, 5, 7, 6}};
	private static final float[] LIGHT = {0.64f, 1, 0.84f, 0.84f, 0.76f, 0.94f};
	private final Vec3 origin;
	private final float sin, cos, phase;
	private final int body;

	public DuckMesh(Vec3 origin, float yaw, float phase, int body) {
		this.origin = origin;
		sin = Mth.sin(yaw);
		cos = Mth.cos(yaw);
		this.phase = phase;
		this.body = body;
	}

	void render(PoseStack.Pose pose, VertexConsumer buf) {
		float bob = Mth.sin(phase * 2) * 0.45f;
		box(pose, buf, -4, 1, -5, 4, 6, 4, body);
		box(pose, buf, -3.5f, 5, 0, 3.5f, 11, 7, body);
		box(pose, buf, -2.5f, 6, 7, 2.5f, 7.4f, 9, 0xFFFF8A22);
		box(pose, buf, -2, 4, -6, 2, 6.5f, -4, body);
		for (int side = -1; side <= 1; side += 2) {
			float x = side * 2.15f, wing = side * 4.35f, step = side * bob;
			box(pose, buf, x - 0.6f, 8, 7, x + 0.6f, 9.6f, 7.2f, 0xFF241C2D);
			box(pose, buf, wing - 0.8f, 3 + bob * 2, -4, wing + 0.8f, 5.5f + bob * 2, 2, ARGB.srgbLerp(0.35f, body, 0xFFFFFFFF));
			box(pose, buf, x - 1, step, -1 + step, x + 1, 1.3f + step, 2 + step, 0xFFFF9028);
		}
	}

	private void box(PoseStack.Pose pose, VertexConsumer buf, float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
		for (int f = 0; f < FACES.length; f++) {
			int color = ARGB.scaleRGB(rgb, LIGHT[f]);
			for (int index : FACES[f]) {
				float x = (index & 1) == 0 ? x0 : x1;
				float y = (index & 2) == 0 ? y0 : y1;
				float z = (index & 4) == 0 ? z0 : z1;
				buf.addVertex(pose, (float) origin.x + (cos * x + sin * z) / 32,
					(float) origin.y + y / 32, (float) origin.z + (cos * z - sin * x) / 32).setColor(color);
			}
		}
	}
}
