package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Icons;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;

public class SkyColor extends Module {
	private final ModeSetting preset = add(new ModeSetting("Стиль", "Закат", "Космос", "Мята", "Сакура", "Свой"));
	private final ColorSetting sky = add(new ColorSetting("Цвет неба", 0.6f));
	private final ColorSetting fog = add(new ColorSetting("Цвет тумана", 0.65f));
	private final BoolSetting tintFog = add(new BoolSetting("Красить туман", true));
	private final BoolSetting clouds = add(new BoolSetting("Красить облака", true));

	public SkyColor() {
		super("Небо и туман", "Свои цвета неба, тумана и облаков", Category.WORLD, Icons.PALETTE);
	}

	@SuppressWarnings("unchecked")
	public <V> V apply(EnvironmentAttribute<V> attribute, V value) {
		if (!enabled) return value;
		int[] c = switch (preset.get()) {
			case "Закат" -> new int[] {0xFF8A5C, 0xFFB27A};
			case "Космос" -> new int[] {0x140A2E, 0x2A1652};
			case "Мята" -> new int[] {0x7FE0C8, 0xB8F2E2};
			case "Сакура" -> new int[] {0xFFA6C9, 0xFFD3E4};
			default -> new int[] {Mth.hsvToRgb(sky.get(), 0.55f, 1f), Mth.hsvToRgb(fog.get(), 0.4f, 1f)};
		};
		if (attribute == EnvironmentAttributes.SKY_COLOR) return (V) ARGB.vector3fFromRGB24(c[0]);
		if (attribute == EnvironmentAttributes.FOG_COLOR && tintFog.on()) return (V) ARGB.vector3fFromRGB24(c[1]);
		if (attribute == EnvironmentAttributes.CLOUD_COLOR && clouds.on()) return (V) ARGB.vector4fFromARGB32(0xCC000000 | ARGB.average(c[1], 0xFFFFFF));
		return value;
	}
}
