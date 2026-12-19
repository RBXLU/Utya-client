package dev.utya.client.util;

public final class Anim {
	private float value;
	private long last = System.nanoTime();

	public Anim(float value) {
		this.value = value;
	}

	public float update(float target, float speed) {
		return updateAt(target, speed, System.nanoTime());
	}

	float updateAt(float target, float speed, long now) {
		float dt = Math.min((now - last) / 1e9f, 0.1f) * 60;
		last = now;
		if (value == target) return value;
		value += (target - value) * (1 - (float) Math.pow(1 - Math.clamp(speed, 0, 1), dt));
		if (Math.abs(target - value) < 1e-4f) value = target;
		return value;
	}

	public float get() {
		return value;
	}

	public void set(float value) {
		this.value = value;
	}

	public static float ease(float t) {
		float u = 1 - Math.clamp(t, 0, 1);
		return 1 - u * u * u;
	}

	public static float since(long start, float millis) {
		return ease((System.currentTimeMillis() - start) / millis);
	}
}
