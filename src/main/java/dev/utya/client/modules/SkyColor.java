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
	private final ModeSetting preset = add(new ModeSetting("Стиль", "Закат", "Космос", "Мята", "Сакура", "Перламутр", "Медовый час", "Свой"));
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
		boolean isSky = attribute == EnvironmentAttributes.SKY_COLOR;
		boolean isFog = attribute == EnvironmentAttributes.FOG_COLOR && tintFog.on();
		if (!isSky && !isFog && !(attribute == EnvironmentAttributes.CLOUD_COLOR && clouds.on())) return value;
		int top, horizon;
		switch (preset.get()) {
			case "Закат" -> { top = 0xFF8A5C; horizon = 0xFFB27A; }
			case "Космос" -> { top = 0x140A2E; horizon = 0x2A1652; }
			case "Мята" -> { top = 0x7FE0C8; horizon = 0xB8F2E2; }
			case "Сакура" -> { top = 0xFFA6C9; horizon = 0xFFD3E4; }
			case "Медовый час" -> { top = 0xE77F74; horizon = 0xFFCE72; }
			case "Перламутр" -> {
				float t = 0.5f - 0.5f * Mth.cos(System.currentTimeMillis() % 90000 * Mth.TWO_PI / 90000);
				top = ARGB.srgbLerp(t, 0x679EDB, 0x9F88E7);
				horizon = ARGB.srgbLerp(t, 0xA5E9DF, 0xFFD0C2);
			}
			default -> {
				top = Mth.hsvToRgb(sky.get(), 0.55f, 1f);
				horizon = Mth.hsvToRgb(fog.get(), 0.4f, 1f);
			}
		}
		if (isSky) return (V) ARGB.vector3fFromRGB24(top);
		if (isFog) return (V) ARGB.vector3fFromRGB24(horizon);
		return (V) ARGB.vector4fFromARGB32(0xCC000000 | ARGB.average(top, 0xFFFFFF));
	}
}
