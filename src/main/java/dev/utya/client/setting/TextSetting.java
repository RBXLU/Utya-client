package dev.utya.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.util.StringUtil;

public class TextSetting extends Setting<String> {
	public TextSetting(String name, String value) {
		super(name, value);
	}

	@Override
	public void set(String text) {
		value = StringUtil.truncateStringIfNecessary(StringUtil.filterText(text), 100, false);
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
