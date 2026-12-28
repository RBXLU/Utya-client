package dev.utya.client.music;

import dev.utya.client.Modules;
import dev.utya.client.UtyaClient;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import net.minecraft.util.Util;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

public final class Media {
	public static final int BIG = 128, SMALL = 48;
	private static final BlockingQueue<Button> CLICKS = new ArrayBlockingQueue<>(4);
	private static volatile @Nullable Track track;

	public enum Button { PREVIOUS, TOGGLE, NEXT }

	public record Track(String title, String artist, boolean playing, long length, long position, long at, @Nullable Cover cover) {
		public Track {
			title = StringUtils.left(title, 200);
			artist = StringUtils.left(artist, 200);
		}

		public long now() {
			return Math.clamp(playing ? System.currentTimeMillis() - at + position : position, 0, length);
		}
	}

	public record Cover(int[] pixels, String art) {
		static @Nullable Cover read(byte[] bytes) {
			try {
				BufferedImage image = ImageIO.read(new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes)));
				ByteBuffer small = ByteBuffer.allocate(SMALL * SMALL * 3);
				for (int c : scale(image, SMALL)) small.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c);
				return new Cover(scale(image, BIG), Base64.getEncoder().encodeToString(small.array()));
			} catch (IOException | RuntimeException e) {
				return null;
			}
		}

		private static int[] scale(BufferedImage image, int size) {
			int w = image.getWidth(), h = image.getHeight(), s = Math.min(w, h);
			BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
			out.createGraphics().drawImage(image.getSubimage((w - s) / 2, (h - s) / 2, s, s).getScaledInstance(size, size, Image.SCALE_AREA_AVERAGING), 0, 0, null);
			return out.getRGB(0, 0, size, size, null, 0, size);
		}

		public static int @Nullable [] pixels(String art) {
			byte[] b = Base64.getDecoder().decode(art);
			if (b.length != SMALL * SMALL * 3) return null;
			int[] out = new int[SMALL * SMALL];
			for (int i = 0; i < out.length; i++) out[i] = (b[i * 3] & 255) << 16 | (b[i * 3 + 1] & 255) << 8 | b[i * 3 + 2] & 255;
			return out;
		}
	}

	interface Source {
		@Nullable Track read() throws Exception;

		byte @Nullable [] cover() throws Exception;

		void press(Button button) throws Exception;
	}

	public static void start() {
		if (Util.getPlatform() == Util.OS.WINDOWS || Util.getPlatform() == Util.OS.LINUX) Thread.ofPlatform().daemon().name("Utya Music").start(Media::run);
	}

	public static @Nullable Track track() {
		return track;
	}

	public static void press(Button button) {
		CLICKS.offer(button);
	}

	private static void run() {
		for (String problem = ""; ; pause()) {
			try {
				if (Modules.PLAYER.enabled) listen(Util.getPlatform() == Util.OS.WINDOWS ? new WindowsMedia() : new LinuxMedia());
			} catch (Exception | LinkageError e) {
				if (!e.toString().equals(problem)) UtyaClient.LOG.warn("Плеер: {}", problem = e.toString());
			}
			track = null;
		}
	}

	private static void pause() {
		try {
			Thread.sleep(2000);
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void listen(Source source) throws Exception {
		String song = "";
		byte[] bytes = null;
		Cover cover = null;
		for (int tries = 0; Modules.PLAYER.enabled; tries--) {
			Track now = source.read();
			String name = now == null ? "" : now.title + "\n" + now.artist;
			if (!name.equals(song)) {
				song = name;
				cover = null;
				bytes = null;
				tries = 6;
			}
			if (now != null && tries > 0) {
				byte[] next = source.cover();
				if (next != null && !Arrays.equals(next, bytes)) cover = Cover.read(bytes = next);
			}
			track = now == null ? null : new Track(now.title, now.artist, now.playing, now.length, now.position, now.at, cover);
			Button button = CLICKS.poll(1, TimeUnit.SECONDS);
			if (button == null) continue;
			source.press(button);
			Thread.sleep(250);
		}
	}
}
