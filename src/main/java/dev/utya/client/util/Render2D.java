package dev.utya.client.util;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import dev.utya.client.UtyaClient;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2f;
import org.joml.Quaternionf;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

public final class Render2D {
	private static final FloatArrayList OPACITY = new FloatArrayList();
	private static float opacity = 1, k = 1, tx, ty;
	private static final Map<Integer, Identifier> CORNERS = new HashMap<>();
	private static @Nullable Identifier shadow;

	public static void push(float alpha) {
		OPACITY.add(opacity);
		opacity *= Math.clamp(alpha, 0, 1);
	}

	public static void pop() {
		opacity = OPACITY.removeFloat(OPACITY.size() - 1);
	}

	public static int tint(int color) {
		return opacity >= 1 ? color : ARGB.multiplyAlpha(color, opacity);
	}

	public static int alpha(int color, float alpha) {
		return ARGB.multiplyAlpha(color, Math.clamp(alpha, 0, 1));
	}

	static float enter(GuiGraphics g) {
		Matrix3x2f m = g.pose();
		float gs = Minecraft.getInstance().getWindow().getGuiScale();
		k = m.m00() * gs;
		tx = m.m20() * gs;
		ty = m.m21() * gs;
		g.pose().pushMatrix();
		g.pose().identity();
		g.pose().scale(1 / gs, 1 / gs);
		return k;
	}

	static void exit(GuiGraphics g) {
		g.pose().popMatrix();
	}

	static float px(float x) {
		return x * k + tx;
	}

	static float py(float y) {
		return y * k + ty;
	}

	public static void rect(GuiGraphics g, float x, float y, float w, float h, int color) {
		int c = tint(color);
		if (w <= 0 || h <= 0 || ARGB.alpha(c) == 0) return;
		enter(g);
		g.fill(Math.round(px(x)), Math.round(py(y)), Math.round(px(x + w)), Math.round(py(y + h)), c);
		exit(g);
	}

	public static void roundRect(GuiGraphics g, float x, float y, float w, float h, float r, int color) {
		shape(g, x, y, w, h, r, false, color);
	}

	public static void border(GuiGraphics g, float x, float y, float w, float h, float r, int color) {
		shape(g, x, y, w, h, r, true, color);
	}

	private static void shape(GuiGraphics g, float x, float y, float w, float h, float r, boolean ring, int color) {
		int c = tint(color);
		if (w <= 0 || h <= 0 || ARGB.alpha(c) == 0) return;
		enter(g);
		int x0 = Math.round(px(x)), y0 = Math.round(py(y)), x1 = Math.round(px(x + w)), y1 = Math.round(py(y + h));
		float rad = Math.round(Math.min(r * k, Math.min(x1 - x0, y1 - y0) / 2f) * 2) / 2f;
		int n = Mth.ceil(rad), s = 2 * n, lw = Math.min(n, (x1 - x0 + 1) / 2), rw = Math.min(n, x1 - x0 - lw), th = Math.min(n, (y1 - y0 + 1) / 2), bh = Math.min(n, y1 - y0 - th);
		if (n > 0) {
			Identifier tex = corner(rad, ring);
			corner(g, tex, x0, y0, 0, 0, lw, th, s, c);
			corner(g, tex, x1 - rw, y0, s - rw, 0, rw, th, s, c);
			corner(g, tex, x0, y1 - bh, 0, s - bh, lw, bh, s, c);
			corner(g, tex, x1 - rw, y1 - bh, s - rw, s - bh, rw, bh, s, c);
		}
		if (ring) {
			fill(g, x0 + lw, y0, x1 - rw, Math.min(y0 + 1, y1), c);
			fill(g, x0 + lw, Math.max(y1 - 1, y0 + 1), x1 - rw, y1, c);
			fill(g, x0, y0 + th, Math.min(x0 + 1, x1), y1 - bh, c);
			fill(g, Math.max(x1 - 1, x0 + 1), y0 + th, x1, y1 - bh, c);
		} else {
			fill(g, x0 + lw, y0, x1 - rw, y0 + th, c);
			fill(g, x0, y0 + th, x1, y1 - bh, c);
			fill(g, x0 + lw, y1 - bh, x1 - rw, y1, c);
		}
		exit(g);
	}

	private static void fill(GuiGraphics g, int x0, int y0, int x1, int y1, int c) {
		if (x1 > x0 && y1 > y0) g.fill(x0, y0, x1, y1, c);
	}

	private static void corner(GuiGraphics g, Identifier tex, int x, int y, int u, int v, int w, int h, int size, int c) {
		if (w > 0 && h > 0) g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w, h, w, h, size, size, c);
	}

	private static Identifier corner(float rad, boolean ring) {
		return CORNERS.computeIfAbsent(Math.round(rad * 4) + (ring ? 1 : 0), key -> {
			int s = 2 * Mth.ceil(rad);
			Identifier id = Identifier.fromNamespaceAndPath(UtyaClient.ID, "corner_" + key);
			GpuTexture texture = texture(id, s, s);
			try (NativeImage image = new NativeImage(s, s, false)) {
				for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) {
					int i = Math.min(x, s - 1 - x), j = Math.min(y, s - 1 - y);
					float cov = ring ? coverage(i, j, rad, 0) - coverage(i, j, rad, 1) : coverage(i, j, rad, 0);
					image.setPixel(x, y, Math.round(Math.clamp(cov, 0, 1) * 255) << 24 | 0xFFFFFF);
				}
				RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image);
			}
			return id;
		});
	}

	private static float coverage(int i, int j, float rad, int inset) {
		float dx = rad - i - 0.5f, dy = rad - j - 0.5f;
		if (dx <= 0 || dy <= 0) return i >= inset && j >= inset ? 1 : 0;
		return Math.clamp(rad - inset + 0.5f - Mth.sqrt(dx * dx + dy * dy), 0, 1);
	}

	public static void circle(GuiGraphics g, float cx, float cy, float r, int color) {
		roundRect(g, cx - r, cy - r, r * 2, r * 2, r, color);
	}

	public static void shadow(GuiGraphics g, float x, float y, float w, float h, float blur, int color) {
		int c = tint(color);
		if (ARGB.alpha(c) == 0) return;
		Identifier tex = shadowTexture();
		enter(g);
		int b = Math.max(1, Math.round(blur * k));
		int x0 = Math.round(px(x)) - b, y0 = Math.round(py(y)) - b, x1 = Math.round(px(x + w)) + b, y1 = Math.round(py(y + h)) + b;
		int s = Math.min(2 * b, Math.min(x1 - x0, y1 - y0) / 2), mw = x1 - x0 - 2 * s, mh = y1 - y0 - 2 * s;
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x0, y0, 0, 0, s, s, 32, 32, 64, 64, c);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x1 - s, y0, 32, 0, s, s, 32, 32, 64, 64, c);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x0, y1 - s, 0, 32, s, s, 32, 32, 64, 64, c);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x1 - s, y1 - s, 32, 32, s, s, 32, 32, 64, 64, c);
		if (mw > 0) {
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x0 + s, y0, 31, 0, mw, s, 2, 32, 64, 64, c);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x0 + s, y1 - s, 31, 32, mw, s, 2, 32, 64, 64, c);
		}
		if (mh > 0) {
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x0, y0 + s, 0, 31, s, mh, 32, 2, 64, 64, c);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x1 - s, y0 + s, 32, 31, s, mh, 32, 2, 64, 64, c);
		}
		if (mw > 0 && mh > 0) g.fill(x0 + s, y0 + s, x1 - s, y1 - s, c);
		exit(g);
	}

	public static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float width, int color) {
		int c = tint(color);
		if (ARGB.alpha(c) == 0) return;
		enter(g);
		float ax = px(x0), ay = py(y0), bx = px(x1), by = py(y1);
		int len = Math.round(Mth.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay))), t = Math.max(1, Math.round(width * k)), top = -t / 2;
		g.pose().translate(ax, ay);
		g.pose().rotate((float) Math.atan2(by - ay, bx - ax));
		int aa = ARGB.multiplyAlpha(c, 0.35f);
		g.fill(0, top, len, top + t, c);
		g.fill(0, top - 1, len, top, aa);
		g.fill(0, top + t, len, top + t + 1, aa);
		exit(g);
	}

	public static float[] project(Vec3 target, float cx, float cy) {
		Minecraft mc = Minecraft.getInstance();
		Camera cam = mc.gameRenderer.getMainCamera();
		Vec3 eye = cam.position();
		Vector4f v = mc.gameRenderer.getProjectionMatrix(mc.gameRenderer.getFov(cam, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), true)).rotate(cam.rotation().conjugate(new Quaternionf())).transform(new Vector4f((float) (target.x - eye.x), (float) (target.y - eye.y), (float) (target.z - eye.z), 1));
		float dx = v.w > 0.05f ? v.x / v.w * cx : v.x * 1e4f, dy = v.w > 0.05f ? -v.y / v.w * cy : -v.y * 1e4f;
		return new float[] {dx, v.w <= 0.05f && Math.abs(dx) + Math.abs(dy) < 1 ? 1 : dy};
	}

	public static void sprite(GuiGraphics g, Identifier tex, float x, float y, float size, int frame, int frameSize, int sheetSize, int color) {
		int perRow = sheetSize / frameSize;
		image(g, tex, x, y, size, size, frame % perRow * frameSize, frame / perRow * frameSize, frameSize, frameSize, sheetSize, sheetSize, color);
	}

	public static void image(GuiGraphics g, Identifier tex, float x, float y, float w, float h, int u, int v, int uw, int vh, int texW, int texH, int color) {
		int c = tint(color);
		if (ARGB.alpha(c) == 0) return;
		enter(g);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, Math.round(px(x)), Math.round(py(y)), u, v, Math.round(w * k), Math.round(h * k), uw, vh, texW, texH, c);
		exit(g);
	}

	static GpuTexture texture(Identifier id, int w, int h) {
		GpuDevice device = RenderSystem.getDevice();
		AbstractTexture texture = new AbstractTexture() {{
			texture = device.createTexture(id.toString(), 5, TextureFormat.RGBA8, w, h, 1, 1);
			textureView = device.createTextureView(texture);
			sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		}};
		Minecraft.getInstance().getTextureManager().register(id, texture);
		return texture.getTexture();
	}

	private static Identifier shadowTexture() {
		if (shadow == null) {
			shadow = Identifier.fromNamespaceAndPath(UtyaClient.ID, "shadow");
			GpuTexture texture = texture(shadow, 64, 64);
			try (NativeImage image = new NativeImage(64, 64, false)) {
				for (int j = 0; j < 64; j++) for (int i = 0; i < 64; i++) image.setPixel(i, j, (int) (ramp(i) * ramp(j) * 255) << 24 | 0xFFFFFF);
				RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image);
			}
		}
		return shadow;
	}

	private static float ramp(int i) {
		float t = (Math.min(i, 63 - i) + 0.5f) / 32;
		return t * t * (3 - 2 * t);
	}
}
