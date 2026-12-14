package dev.utya.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.util.Mth;

public class ColorSetting extends Setting<Float> {
	public ColorSetting(String name, float hue) {
		super(name, hue);
	}

	public int rgb() {
		return Mth.hsvToRgb(value, 0.7f, 1f);
	}

	@Override
	public void set(Float hue) {
		value = Math.clamp(hue, 0f, 1f);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		set(json.getAsFloat());
	}
}
