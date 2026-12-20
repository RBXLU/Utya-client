import dev.utya.client.util.RibbonStrip;
import java.util.Arrays;

class CheckRibbons implements RibbonStrip.Sink {
	private int count;
	private double checksum;

	public void vertex(float x, float y, float z, int color) {
		assert Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z);
		checksum += x * 0.5 + y * 2 + z + (color >>> 24);
		count++;
	}

	private void run(int strips) {
		count = 0;
		for (int j = 0; j < strips; j++) {
			RibbonStrip line = new RibbonStrip(65);
			for (int i = 0; i <= 64; i++) {
				double angle = Math.PI * i / 32;
				line.add((float) Math.cos(angle), 0.5f, (float) Math.sin(angle) + j, 0.08f, 0xFFFFFFFF, 0x88FFFFFF);
			}
			line.draw(this);
		}
		assert count == strips * 64 * 16;
	}

	public static void main(String[] args) {
		CheckRibbons test = new CheckRibbons();
		RibbonStrip flat = new RibbonStrip(3);
		flat.add(0, 0, 0, 1, 0, 0);
		flat.add(0, 0, 0, 1, 0, 0);
		flat.add(0, 0, 1, 1, 0xFFFFFFFF, 0x88FFFFFF);
		flat.draw(test);
		assert test.count == 16;
		for (int i = 0; i < 3000; i++) test.run(12);
		long[] nanos = new long[5000];
		for (int i = 0; i < nanos.length; i++) {
			long start = System.nanoTime();
			test.run(12);
			nanos[i] = System.nanoTime() - start;
		}
		Arrays.sort(nanos);
		System.out.printf("12 x 64 segments, %d vertices, CPU median %.3f ms, p95 %.3f ms, checksum %.0f%n",
			test.count, nanos[2500] / 1e6, nanos[4750] / 1e6, test.checksum);
	}
}
