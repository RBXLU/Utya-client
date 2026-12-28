package dev.utya.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.util.StringUtil;

public class TextSetting extends Setting<String> {
	private final int max;

	public TextSetting(String name, String value) {
		this(name, value, 100);
	}

	public TextSetting(String name, String value, int max) {
		super(name, value);
		this.max = max;
	}

	@Override
	public void set(String text) {
		value = StringUtil.truncateStringIfNecessary(StringUtil.filterText(text), max, false);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		set(json.getAsString());
	}
}
