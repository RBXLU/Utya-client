package dev.utya.client.util;

public final class HudFade {
	private long last;
	private float phase;
	private boolean showing;

	public float update(boolean visible, long now) {
		if (visible == showing) {
			long elapsed = Math.clamp(now - last, 0L, 50_000_000L);
			phase = Math.clamp(phase + elapsed / (visible ? 180_000_000f : -150_000_000f), 0, 1);
		}
		showing = visible;
		last = now;
		return phase * phase * (3 - 2 * phase);
	}

	public boolean shown() {
		return phase > 0.5f;
	}
}
