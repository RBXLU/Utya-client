package dev.utya.client.util;

public final class RibbonStrip {
	private static final int STEP = 4;
	private final float[] points;
	private final int[] colors;
	private int size;

	public RibbonStrip(int capacity) {
		points = new float[capacity * STEP];
		colors = new int[capacity * 2];
	}

	public void add(float x, float y, float z, float width, int core, int edge) {
		int i = size * STEP;
		points[i] = x;
		points[i + 1] = y;
		points[i + 2] = z;
		points[i + 3] = width;
		colors[size * 2] = core;
		colors[size * 2 + 1] = edge;
		size++;
	}

	public interface Sink {
		void vertex(float x, float y, float z, int color);
	}

	public void draw(Sink sink) {
		float sx = 0, sy = 0, sz = 0;
		for (int i = 0; i < size; i++) {
			int a = Math.max(0, i - 1) * STEP, b = i * STEP, c = Math.min(size - 1, i + 1) * STEP;
			float dx = points[c] - points[a], dy = points[c + 1] - points[a + 1], dz = points[c + 2] - points[a + 2];
			float nx = dy * points[b + 2] - dz * points[b + 1];
			float ny = dz * points[b] - dx * points[b + 2];
			float nz = dx * points[b + 1] - dy * points[b];
			float len2 = nx * nx + ny * ny + nz * nz;
			if (len2 < 1e-8f) {
				nx = sx;
				ny = sy;
				nz = sz;
			} else {
				float k = points[b + 3] / (float) Math.sqrt(len2);
				if (nx * sx + ny * sy + nz * sz < 0) k = -k;
				nx *= k;
				ny *= k;
				nz *= k;
			}
			if (i > 0 && (colors[2 * i - 2] >>> 24 | colors[2 * i] >>> 24) != 0) {
				int edgeA = colors[2 * i - 1], edgeB = colors[2 * i + 1];
				for (int sign = -1; sign <= 1; sign += 2) {
					float inner = sign * 0.22f;
					sink.vertex(points[a], points[a + 1], points[a + 2], colors[2 * i - 2]);
					emit(sink, a, sx, sy, sz, inner, edgeA);
					emit(sink, b, nx, ny, nz, inner, edgeB);
					sink.vertex(points[b], points[b + 1], points[b + 2], colors[2 * i]);
					emit(sink, a, sx, sy, sz, inner, edgeA);
					emit(sink, a, sx, sy, sz, sign, edgeA & 0xFFFFFF);
					emit(sink, b, nx, ny, nz, sign, edgeB & 0xFFFFFF);
					emit(sink, b, nx, ny, nz, inner, edgeB);
				}
			}
			sx = nx;
			sy = ny;
			sz = nz;
		}
	}

	private void emit(Sink sink, int i, float x, float y, float z, float k, int color) {
		sink.vertex(points[i] + x * k, points[i + 1] + y * k, points[i + 2] + z * k, color);
	}
}
