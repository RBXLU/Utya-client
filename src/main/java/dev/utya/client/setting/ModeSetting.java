package dev.utya.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.List;

public class ModeSetting extends Setting<String> {
	public final List<String> modes;

	public ModeSetting(String name, String... modes) {
		super(name, modes[0]);
		this.modes = List.of(modes);
	}

	public boolean is(String mode) {
		return value.equals(mode);
	}

	public int index() {
		return modes.indexOf(value);
	}

	public void cycle(int dir) {
		value = modes.get(Math.floorMod(index() + dir, modes.size()));
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		if (modes.contains(json.getAsString())) value = json.getAsString();
	}
}
