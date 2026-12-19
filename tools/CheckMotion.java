package dev.utya.client.util;

class CheckMotion {
	public static void main(String[] args) {
		for (int fps : new int[]{30, 60, 120, 144, 240}) {
			Anim anim = new Anim(0);
			long start = System.nanoTime();
			anim.updateAt(0, 0.1f, start);
			for (int frame = 1; frame <= fps / 2; frame++)
				anim.updateAt(1, 0.1f, start + frame * 1_000_000_000L / fps);
			assert Math.abs(anim.get() - (1 - Math.pow(0.9, 30))) < 0.00001;
			System.out.println(fps + " FPS   " + anim.get());
		}
	}
}
