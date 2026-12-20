import dev.utya.client.util.HudFade;

class CheckHud {
	public static void main(String[] args) {
		for (int fps : new int[]{30, 60, 120, 144, 240}) {
			HudFade fade = new HudFade();
			long start = 10_000_000_000L;
			assert fade.update(true, start) == 0;
			float prev = 0;
			for (int i = 1; i <= fps; i++) {
				long dt = i * 1_000_000_000L / fps;
				float value = fade.update(true, start + dt);
				double t = Math.min(1, dt / 180_000_000.0);
				assert value >= prev && Math.abs(value - t*t*(3-2*t)) < 0.00001;
				prev = value;
			}
			assert fade.shown();
			start += 1_000_000_000L;
			assert fade.update(false, start) == 1;
			float mid = fade.update(false, start + 50_000_000L);
			assert mid > 0 && mid < 1;
			assert fade.update(true, start + 60_000_000L) == mid;
			assert fade.update(false, start + 70_000_000L) == mid;
			for (int i = 1; i <= fps; i++) {
				float value = fade.update(false, start + 70_000_000L + i * 1_000_000_000L / fps);
				assert value <= mid && value >= 0;
				mid = value;
			}
			assert !fade.shown() && mid == 0;
		}
	}
}
