package dev.utya.client.module;

import com.google.gson.JsonObject;
import dev.utya.client.Modules;
import dev.utya.client.setting.Setting;
import dev.utya.client.util.Lang;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class Module {
	protected static final Minecraft mc = Minecraft.getInstance();
	private static final String EN = "qwertyuiop[]asdfghjkl;'zxcvbnm,.`", RU = "йцукенгшщзхъфывапролджэячсмитьбюё";

	public final String id = getClass().getSimpleName();
	public final String name, description;
	public final Category category;
	public final char icon;
	public final List<Setting<?>> settings = new ArrayList<>();
	public boolean enabled;
	public int key = -1;

	protected Module(String name, String description, Category category, char icon) {
		this.name = name;
		this.description = description;
		this.category = category;
		this.icon = icon;
	}

	protected <S extends Setting<?>> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	public JsonObject settingsJson() {
		JsonObject o = new JsonObject();
		settings.forEach(s -> o.add(s.name, s.toJson()));
		return o;
	}

	public void loadSettings(JsonObject o) {
		for (Setting<?> s : settings) if (o.has(s.name)) s.fromJson(o.get(s.name));
	}

	public void toggle() {
		enabled = !enabled;
		Modules.TOGGLE_SOUNDS.play(enabled);
	}

	public boolean matches(String query) {
		String q = query.toLowerCase(Locale.ROOT);
		StringBuilder ru = new StringBuilder();
		for (char c : q.toCharArray()) ru.append(EN.indexOf(c) < 0 ? c : RU.charAt(EN.indexOf(c)));
		return find(q) || find(ru.toString());
	}

	private boolean find(String q) {
		return Stream.of(name, description, Lang.tr(name), Lang.tr(description)).anyMatch(s -> s.toLowerCase(Locale.ROOT).contains(q))
			|| settings.stream().anyMatch(s -> !s.hidden && Stream.of(s.name, Lang.tr(s.name)).anyMatch(n -> n.toLowerCase(Locale.ROOT).contains(q)));
	}

	public void tick() {
	}

	public void hud(GuiGraphicsExtractor g) {
	}
}
