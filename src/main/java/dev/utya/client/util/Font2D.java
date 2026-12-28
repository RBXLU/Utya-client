package dev.utya.client.util;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.utya.client.UtyaClient;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FreeType;

public enum Font2D {
	MEDIUM("inter-medium", 0.7275f),
	BOLD("inter-semibold", 0.7275f),
	ICON("icons", 1);

	private final String file;
	private final float cap;
	private final Int2FloatOpenHashMap advances = new Int2FloatOpenHashMap();
	private final Int2ObjectOpenHashMap<Atlas> atlases = new Int2ObjectOpenHashMap<>();
	private final Int2BooleanOpenHashMap foreign = new Int2BooleanOpenHashMap();
	private @Nullable FT_Face face;
	private @Nullable ByteBuffer data;
	private int pixels;

	Font2D(String file, float cap) {
		this.file = file;
		this.cap = cap;
	}

	public float width(String text, float size) {
		text = Lang.tr(text);
		float w = 0;
		for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) w += advance(text.codePointAt(i));
		return w * size;
	}

	public void draw(GuiGraphicsExtractor g, String text, float x, float cy, float size, int color) {
		int c = Render2D.tint(color);
		text = Lang.tr(text);
		if (text.isEmpty() || ARGB.alpha(c) == 0) return;
		float k = Render2D.enter(g);
		Atlas atlas = atlas(size * k);
		float pen = Render2D.px(x);
		int base = Math.round(Render2D.py(cy) + cap * atlas.px / 2);
		for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) {
			int cp = text.codePointAt(i);
			if (foreign(cp)) vanilla(g, cp, pen, base, size * k / 8, c);
			else atlas.get(cp).blit(g, atlas, Math.round(pen), base, c);
			pen += advance(cp) * size * k;
		}
		Render2D.exit(g);
	}

	public void drawRight(GuiGraphicsExtractor g, String text, float right, float cy, float size, int color) {
		draw(g, text, right - width(text, size), cy, size, color);
	}

	public void drawCentered(GuiGraphicsExtractor g, String text, float cx, float cy, float size, int color) {
		draw(g, text, cx - width(text, size) / 2, cy, size, color);
	}

	public void icon(GuiGraphicsExtractor g, char icon, float cx, float cy, float size, float angle, int color) {
		int c = Render2D.tint(color);
		if (ARGB.alpha(c) == 0) return;
		float k = Render2D.enter(g);
		Atlas atlas = atlas(size * k);
		g.pose().translate(Render2D.px(cx), Render2D.py(cy));
		g.pose().rotate(angle);
		atlas.get(icon).blit(g, atlas, -atlas.px / 2, atlas.px / 2, c);
		Render2D.exit(g);
	}

	public String ellipsis(String text, float size, float max) {
		text = Lang.tr(text);
		if (width(text, size) <= max) return text;
		int end = text.length();
		while (end > 0 && width(text.substring(0, end) + "…", size) > max) end--;
		return text.substring(0, end).replaceAll("[\\s,.·—-]+$", "") + "…";
	}

	private Atlas atlas(float pixelSize) {
		return atlases.computeIfAbsent(Math.max(1, Math.round(pixelSize)), Atlas::new);
	}

	private boolean foreign(int cp) {
		return this != ICON && foreign.computeIfAbsent(cp, c -> FreeType.FT_Get_Char_Index(face(), c) == 0 && switch (Character.getType(c)) {
			case Character.CONTROL, Character.FORMAT, Character.PRIVATE_USE, Character.NON_SPACING_MARK, Character.ENCLOSING_MARK -> false;
			default -> true;
		});
	}

	private static void vanilla(GuiGraphicsExtractor g, int cp, float x, int base, float scale, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, base - 7 * scale);
		g.pose().scale(scale, scale);
		g.text(Minecraft.getInstance().font, Character.toString(cp), 0, 0, color, false);
		g.pose().popMatrix();
	}

	private float advance(int cp) {
		float a = advances.getOrDefault(cp, -1f);
		if (a < 0) {
			FT_Face f = face();
			int index = FreeType.FT_Get_Char_Index(f, cp);
			a = index != 0 && FreeType.FT_Load_Glyph(f, index, FreeType.FT_LOAD_NO_SCALE) == 0 ? f.glyph().advance().x() / (float) f.units_per_EM() : foreign(cp) ? Minecraft.getInstance().font.width(Character.toString(cp)) / 8f : 0;
			advances.put(cp, a);
		}
		return a;
	}

	private FT_Face face() {
		if (face == null) {
			try (InputStream in = Font2D.class.getResourceAsStream("/assets/utya/fonts/" + file + ".ttf"); MemoryStack stack = MemoryStack.stackPush()) {
				data = TextureUtil.readResource(in);
				PointerBuffer ptr = stack.mallocPointer(1);
				synchronized (FreeTypeUtil.LIBRARY_LOCK) {
					FreeTypeUtil.assertError(FreeType.FT_New_Memory_Face(FreeTypeUtil.getLibrary(), data, 0, ptr), "Loading " + file);
				}
				face = FT_Face.create(ptr.get());
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		return face;
	}

	private record Glyph(int u, int v, int w, int h, int left, int top) {
		static final Glyph EMPTY = new Glyph(0, 0, 0, 0, 0, 0);

		void blit(GuiGraphicsExtractor g, Atlas atlas, int x, int base, int color) {
			if (w > 0) g.blit(GuiPipeline.TEXTURED, atlas.id, x + left, base - top, u, v, w, h, w, h, atlas.size, atlas.size, color);
		}
	}

	private final class Atlas {
		final int px, size;
		final Identifier id;
		final GpuTexture texture;
		final Int2ObjectOpenHashMap<Glyph> glyphs = new Int2ObjectOpenHashMap<>();
		int x, y, row;

		Atlas(int px) {
			this.px = px;
			size = px > 28 ? 1024 : 512;
			id = Identifier.fromNamespaceAndPath(UtyaClient.ID, "font/" + file + "/" + px);
			texture = Render2D.texture(id, size, size);
		}

		Glyph get(int cp) {
			Glyph glyph = glyphs.get(cp);
			if (glyph == null) glyphs.put(cp, glyph = load(cp));
			return glyph;
		}

		Glyph load(int cp) {
			FT_Face f = face();
			if (pixels != px) FreeType.FT_Set_Pixel_Sizes(f, 0, pixels = px);
			int index = FreeType.FT_Get_Char_Index(f, cp);
			if (index == 0 || FreeType.FT_Load_Glyph(f, index, FreeType.FT_LOAD_RENDER | FreeType.FT_LOAD_TARGET_LIGHT) != 0) return Glyph.EMPTY;
			FT_GlyphSlot slot = f.glyph();
			FT_Bitmap bitmap = slot.bitmap();
			int w = bitmap.width(), h = bitmap.rows(), pitch = bitmap.pitch();
			if (w == 0 || h == 0) return Glyph.EMPTY;
			if (x + w + 2 > size) {
				x = 0;
				y += row;
				row = 0;
			}
			if (y + h + 2 > size) return Glyph.EMPTY;
			ByteBuffer buffer = bitmap.buffer(pitch * h);
			try (NativeImage image = new NativeImage(w + 2, h + 2, true)) {
				for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) image.setPixel(i + 1, j + 1, (buffer.get(j * pitch + i) & 0xFF) << 24 | 0xFFFFFF);
				image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture, 0, 0, x, y);
			}
			Glyph glyph = new Glyph(x + 1, y + 1, w, h, slot.bitmap_left(), slot.bitmap_top());
			x += w + 2;
			row = Math.max(row, h + 2);
			return glyph;
		}
	}
}
