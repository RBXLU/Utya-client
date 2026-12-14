package dev.utya.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumSetting extends Setting<Double> {
	public final double min, max, step;
	public final String suffix;

	public NumSetting(String name, double value, double min, double max, double step, String suffix) {
		super(name, value);
		this.min = min;
		this.max = max;
		this.step = step;
		this.suffix = suffix;
	}

	public NumSetting(String name, double value, double min, double max, double step) {
		this(name, value, min, max, step, "");
	}

	@Override
	public void set(Double v) {
		value = Math.clamp(Math.round(v / step) * step, min, max);
	}

	public float f() {
		return value.floatValue();
	}

	public int i() {
		return (int) Math.round(value);
	}

	public double progress() {
		return (value - min) / (max - min);
	}

	public String text() {
		return (step >= 1 ? String.valueOf(i()) : String.format("%.2f", value).replaceAll("0$", "")) + suffix;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		set(json.getAsDouble());
	}
}
