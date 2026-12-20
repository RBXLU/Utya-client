package dev.utya.client.util;

public final class EffectBudget {
	private int level = 4, recovery;

	public void reset() {
		level = 4;
		recovery = 0;
	}

	public void sample(int fps, int target) {
		sample(fps, target, false);
	}

	public void sample(int fps, int target, boolean crowded) {
		if (fps <= 0) return;
		if (fps < target * (crowded ? 0.96f : 0.9f)) level = Math.max(1, level - 1);
		if (fps >= target * 0.98f && level < 4) {
			if (++recovery >= 3) {
				level++;
				recovery = 0;
			}
		} else recovery = 0;
	}

	public int scale(int count) {
		return Math.max(1, (count * level + 2) / 4);
	}
}
