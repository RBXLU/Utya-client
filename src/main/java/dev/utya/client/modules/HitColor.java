package dev.utya.client.modules;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

public class HitColor extends Module {
	private static final int VANILLA = 0xB3FF0000;
	public static @Nullable GpuTexture overlay;
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", false));
	private final NumSetting strength = add(new NumSetting("Яркость", 0.45, 0.1, 0.9, 0.05));
	private int applied = VANILLA;

	public HitColor() {
		super("Цвет удара", "Своя вспышка на том, кто получил урон, вместо красной", Category.COMBAT, Icons.DROPLET);
	}

	@Override
	public void tick() {
		int c = enabled && !Modules.FOCUS.hidesCombat() ? ARGB.color(Math.round((1 - strength.f()) * 255), rainbow.on() ? Fx.rainbow(0) : color.rgb()) : VANILLA;
		if (overlay == null || c == applied) return;
		applied = c;
		try (NativeImage image = new NativeImage(16, 16, false)) {
			for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) image.setPixel(x, y, y < 8 ? c : ARGB.white((int) ((1 - x / 15f * 0.75f) * 255)));
			image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), overlay);
		}
	}
}
