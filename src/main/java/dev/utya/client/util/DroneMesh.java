package dev.utya.client.util;

import java.util.ArrayList;
import java.util.List;
import org.joml.Math;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class DroneMesh {
	public record Vertex(Vector3f pos, Vector3f normal, int rgb) {}

	private interface Surface {
		Vector3f at(int row, int col);
	}

	public static final List<Vertex> BODY = new ArrayList<>(), PROPELLER = new ArrayList<>();
	private static final int SKIN = 0xFF858B93, NOSE = 0xFF6A7078, SEAM = 0xFF3C4046, METAL = 0xFFA9ADB2, DARK = 0xFF36393D, WOOD = 0xFFB98C58;
	private static final float TIP = 1.24f, TURN = (float) Math.PI * 2;
	private static final Matrix4f NONE = new Matrix4f();

	static {
		loft(BODY, SKIN, 24, NONE, new float[][] {{-1.1f, 0.12f, 0.12f}, {-1.04f, 0.18f, 0.155f}, {-0.5f, 0.165f, 0.16f}, {0.2f, 0.135f, 0.16f}, {0.5f, 0.125f, 0.16f}, {0.68f, 0.145f, 0.16f}, {0.75f, 0.16f, 0.162f}});
		loft(BODY, SEAM, 24, NONE, new float[][] {{0.745f, 0.163f, 0.165f}, {0.762f, 0.164f, 0.166f}});
		float[][] nose = new float[12][];
		nose[0] = new float[] {0.75f, 0.16f, 0.162f};
		for (int i = 1; i < nose.length; i++) {
			float a = (i - 1) * TURN / 4 / 10.2f;
			nose[i] = new float[] {1.2f + 0.42f * Math.sin(a), 0.175f * Math.cos(a), 0.172f * Math.cos(a)};
		}
		loft(BODY, NOSE, 24, NONE, nose);
		for (int s = -1; s <= 1; s += 2) wing(s);
		engine();
	}

	private static void wing(int s) {
		float[] spans = {0.05f, 0.23f, 0.25f, 0.5f, 0.75f, 1, TIP};
		grid(BODY, SKIN, spans.length - 1, 24, false, (i, j) -> {
			float t = Math.abs(j - 12) / 12f, front = front(spans[i]), back = i < 2 ? -1.04f : -1.2f;
			t *= t;
			return new Vector3f(s * spans[i], Math.signum(12 - j) * thickness(spans[i], t), front + (back - front) * t);
		});
		prism(BODY, NOSE, NONE, new float[][] {{-1.275f, 0.265f}, {-0.93f, 0.265f}, {-0.85f, 0.07f}, {-0.74f, 0.045f}}, s * (TIP + 0.01f), 0.02f);
		line(s, 1, 0.25f, -1.04f, TIP, -1.04f);
		line(s, -1, 0.25f, -1.04f, TIP, -1.04f);
		hatch(s, 1, 0.86f, -0.93f, 1.01f, -0.74f);
		hatch(s, 1, 0.5f, -0.88f, 0.77f, -0.68f);
		hatch(s, 1, 0.27f, -0.93f, 0.41f, -0.74f);
		hatch(s, 1, 0.45f, -0.57f, 0.72f, -0.16f);
		hatch(s, -1, 0.31f, -0.68f, 0.66f, -0.24f);
		for (float x : new float[] {0.58f, 0.69f})
			loft(BODY, METAL, 6, new Matrix4f().translate(s * x, thickness(x, 0.88f) + 0.022f, 0), new float[][] {{-1.12f, 0.007f, 0.007f}, {-0.9f, 0.007f, 0.007f}});
		loft(BODY, DARK, 8, new Matrix4f().translate(s * 0.665f, 0, 0), new float[][] {{-0.05f, 0.02f, 0.02f}, {0.2f, 0.018f, 0.018f}, {0.21f, 0.007f, 0.007f}, {s > 0 ? 0.36f : 0.28f, 0.005f, 0.005f}});
	}

	private static void engine() {
		prism(BODY, DARK, NONE, new float[][] {{-1.25f, 0.06f}, {-1.05f, 0.07f}}, 0, 0.07f);
		for (int i = 0; i < 4; i++) {
			float[][] fins = new float[10][];
			for (int k = 0; k < fins.length; k++) fins[k] = new float[] {0.05f + k * 0.013f, k % 2 == 0 ? 0.03f : 0.043f, k % 2 == 0 ? 0.03f : 0.043f};
			loft(BODY, METAL, 10, new Matrix4f().translate(0, 0.01f, i < 2 ? -1.1f : -1.2f).rotateY(i % 2 == 0 ? TURN / 4 : -TURN / 4), fins);
		}
		loft(PROPELLER, METAL, 12, NONE, new float[][] {{-1.37f, 0.004f, 0.004f}, {-1.355f, 0.025f, 0.025f}, {-1.32f, 0.042f, 0.042f}, {-1.25f, 0.045f, 0.045f}});
		for (int s = -1; s <= 1; s += 2) {
			Matrix4f side = new Matrix4f().translate(0, 0, -1.29f).rotateY(s * TURN / 4);
			grid(PROPELLER, WOOD, 8, 8, true, (i, j) -> {
				float r = i / 8f, a = j * TURN / 8, chord = 0.018f + 0.022f * Math.sin((float) Math.PI * Math.min(1, 0.25f + r * 0.72f)), twist = 0.9f - 0.65f * r;
				return new Vector3f(0.006f * Math.cos(a), chord * Math.sin(a), 0.03f + r * 0.33f).rotateZ(twist).mulPosition(side);
			});
		}
	}

	private static float front(float x) {
		return 0.725f - (x - 0.16f) * 1.366f;
	}

	private static float thickness(float x, float t) {
		return (0.088f - 0.036f * x) * 10 * (0.2969f * Math.sqrt(t) - 0.126f * t - 0.3516f * t * t + 0.2843f * t * t * t - 0.1015f * t * t * t * t);
	}

	private static void hatch(int s, int up, float x0, float z0, float x1, float z1) {
		line(s, up, x0, z0, x1, z0);
		line(s, up, x0, z1, x1, z1);
		line(s, up, x0, z0, x0, z1);
		line(s, up, x1, z0, x1, z1);
	}

	private static void line(int s, int up, float x0, float z0, float x1, float z1) {
		float w = 0.009f, dx = x0 == x1 ? w : 0, dz = w - dx;
		grid(BODY, SEAM, 6, 1, false, (i, j) -> {
			float x = x0 + (x1 - x0) * i / 6 + dx * (j * 2 - 1), z = z0 + (z1 - z0) * i / 6 + dz * (j * 2 - 1);
			return new Vector3f(s * x, up * (thickness(x, (front(x) - z) / (front(x) + 1.2f)) + 0.01f), z);
		});
	}

	private static void prism(List<Vertex> out, int rgb, Matrix4f m, float[][] rows, float x, float half) {
		int n = rows.length - 1;
		Surface corner = (i, j) -> new Vector3f(x + (j == 1 || j == 2 ? half : -half), j < 2 ? -rows[i][1] : rows[i][1], rows[i][0]).mulPosition(m);
		for (int i = 0; i < n; i++)
			for (int j = 0; j < 4; j++) flat(out, rgb, new Vector3f(x, 0, (rows[i][0] + rows[i + 1][0]) / 2).mulPosition(m), corner.at(i, j), corner.at(i + 1, j), corner.at(i + 1, (j + 1) % 4), corner.at(i, (j + 1) % 4));
		for (int i = 0; i <= n; i += n) flat(out, rgb, corner.at(n - i, 0).lerp(corner.at(n - i, 2), 0.5f), corner.at(i, 0), corner.at(i, 1), corner.at(i, 2), corner.at(i, 3));
	}

	private static void flat(List<Vertex> out, int rgb, Vector3f center, Vector3f... p) {
		Vector3f normal = p[2].sub(p[0], new Vector3f()).cross(p[3].sub(p[1], new Vector3f())).normalize();
		if (normal.dot(p[0].sub(center, new Vector3f())) < 0) normal.negate();
		quad(out, new Vertex(p[0], normal, rgb), new Vertex(p[1], normal, rgb), new Vertex(p[2], normal, rgb), new Vertex(p[3], normal, rgb));
	}

	private static void quad(List<Vertex> out, Vertex a, Vertex b, Vertex c, Vertex d) {
		boolean front = c.pos.sub(a.pos, new Vector3f()).cross(d.pos.sub(b.pos, new Vector3f())).dot(a.normal.add(c.normal, new Vector3f())) > 0;
		out.addAll(front ? List.of(a, b, c, d) : List.of(d, c, b, a));
	}

	private static void loft(List<Vertex> out, int rgb, int sides, Matrix4f m, float[][] rows) {
		grid(out, rgb, rows.length - 1, sides, true, (i, j) -> new Vector3f(rows[i][1] * Math.cos(j * TURN / sides), rows[i][2] * Math.sin(j * TURN / sides), rows[i][0]).mulPosition(m));
	}

	private static void grid(List<Vertex> out, int rgb, int rows, int cols, boolean ring, Surface surface) {
		Vertex[][] v = new Vertex[rows + 1][cols + 1];
		for (int i = 0; i <= rows; i++) {
			Vector3f center = new Vector3f();
			for (int j = 0; j < cols; j++) center.add(surface.at(i, j).div(cols));
			for (int j = 0; j <= cols; j++) {
				Vector3f p = surface.at(i, j);
				Vector3f along = surface.at(Math.min(i + 1, rows), j).sub(surface.at(Math.max(i - 1, 0), j));
				Vector3f across = surface.at(i, ring ? j + 1 : Math.min(j + 1, cols)).sub(surface.at(i, ring ? j - 1 : Math.max(j - 1, 0)));
				Vector3f normal = along.cross(across).normalize();
				if (cols == 1 ? normal.y * p.y < 0 : normal.dot(p.sub(center, new Vector3f())) < 0) normal.negate();
				v[i][j] = new Vertex(p, normal, rgb);
			}
		}
		for (int i = 0; i < rows; i++)
			for (int j = 0; j < cols; j++) quad(out, v[i][j], v[i + 1][j], v[i + 1][j + 1], v[i][j + 1]);
	}
}
