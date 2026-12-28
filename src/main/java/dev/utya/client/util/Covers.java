package dev.utya.client.util;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.utya.client.UtyaClient;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public final class Covers {
	private static final Map<int[], Slot> SLOTS = new LinkedHashMap<>(16, 0.75f, true);

	private record Slot(Identifier id, GpuTexture texture, int size) {}

	public static void draw(GuiGraphicsExtractor g, int @Nullable [] pixels, float x, float y, float w) {
		if (pixels == null) {
			Render2D.roundRect(g, x, y, w, w, w * 0.16f, Theme.ELEVATED);
			Font2D.ICON.icon(g, Icons.MUSIC, x + w / 2, y + w / 2, w * 0.45f, 0, Theme.ACCENT);
			return;
		}
		Slot slot = SLOTS.get(pixels);
		if (slot == null) SLOTS.put(pixels, slot = load(pixels));
		Render2D.image(g, slot.id, x, y, w, w, 0, 0, slot.size, slot.size, slot.size, slot.size, 0xFFFFFFFF);
	}

	private static Slot load(int[] pixels) {
		int size = Math.round(Mth.sqrt(pixels.length));
		int[] old = SLOTS.size() < 48 ? null : SLOTS.keySet().stream().filter(p -> p.length == pixels.length).findFirst().orElse(null);
		Slot slot = SLOTS.remove(old);
		if (slot == null) {
			Identifier id = Identifier.fromNamespaceAndPath(UtyaClient.ID, "cover/" + SLOTS.size());
			slot = new Slot(id, Render2D.texture(id, size, size), size);
		}
		float r = size * 0.16f, edge = size / 2f - r;
		try (NativeImage image = new NativeImage(size, size, false)) {
			for (int i = 0; i < pixels.length; i++) {
				float dx = Math.max(Math.abs(i % size + 0.5f - size / 2f) - edge, 0), dy = Math.max(Math.abs(i / size + 0.5f - size / 2f) - edge, 0);
				image.setPixel(i % size, i / size, Math.round(Math.clamp(r + 0.5f - Mth.sqrt(dx * dx + dy * dy), 0, 1) * 255) << 24 | pixels[i] & 0xFFFFFF);
			}
			image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), slot.texture);
		}
		return slot;
	}
}
