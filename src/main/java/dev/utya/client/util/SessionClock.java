package dev.utya.client.util;

public final class SessionClock {
	private int ticks, interval;
	private boolean finished;

	public void reset() {
		ticks = 0;
		finished = false;
	}

	public boolean advance(int minutes, boolean repeat) {
		int duration = minutes * 1200;
		if (interval != duration) {
			reset();
			interval = duration;
		}
		if (finished) return false;
		ticks++;
		if (duration == 0 || ticks < duration) return false;
		if (repeat) ticks = 0;
		else finished = true;
		return true;
	}

	public int seconds() {
		return interval == 0 ? ticks / 20 : (interval - ticks + 19) / 20;
	}

	public static String format(int seconds) {
		int s = seconds % 60, m = seconds / 60;
		return (m < 10 ? "0" : "") + m + ":" + (s < 10 ? "0" : "") + s;
	}
}
