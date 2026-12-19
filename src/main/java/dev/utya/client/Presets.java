package dev.utya.client;

import com.google.gson.JsonObject;
import dev.utya.client.module.Module;
import dev.utya.client.util.Icons;
import java.util.List;

import static dev.utya.client.Modules.*;
import static dev.utya.client.Profiles.set;

public final class Presets {
	public static final List<Preset> ALL = List.of(
		new Preset("Максимум FPS", "Без частиц, аур, следов, плаща и анимаций меню", Icons.ZAP, () -> set(false, PARADE, AURA, TRAILS, JUMP, HIT_PARTICLES, AMBIENT, UI_ANIM, CAPE, TARGET_ESP, KILL_EFFECT, STEP_ARROWS, WINTER, FALLING_LEAVES, RAIN_RIPPLES)),
		new Preset("Красота", "Аура, следы, круги, частицы, цвет удара и плащ", Icons.SPARKLES, () -> set(true, AURA, TRAILS, JUMP, HIT_PARTICLES, HIT_COLOR, HIT_ANIMATION, UI_ANIM, CAPE)),
		new Preset("Турнир", "Без эффектов: прицел, хитмаркер, клавиши и броня", Icons.TROPHY, () -> {
			set(false, PARADE, AURA, TRAILS, JUMP, HIT_PARTICLES, AMBIENT, WEATHER, SKY, TIME, CAPE, TARGET_ESP, KILL_EFFECT, CHINA_HAT, STEP_ARROWS, WINTER, DAMAGE_NUMBERS, COMPANION, HIT_COLOR);
			set(true, CROSSHAIR, HITMARKER, KEYS, ARMOR, TARGET, LOW_FIRE);
		}),
		new Preset("Утиная бухта", "Пастельные утята, переливы неба и звёздная пыль", Icons.BIRD, () -> {
			set(true, PARADE, SKY, AMBIENT);
			set(false, WINTER);
			load(PARADE, "Палитра", "Пастель");
			load(SKY, "Стиль", "Перламутр");
			load(AMBIENT, "Эффект", "Звёздная пыль");
		}),
		new Preset("Уютный вечер", "Закат, светлячки и тёплое небо", Icons.MOON, () -> {
			set(true, TIME, SKY, AMBIENT);
			load(TIME, "Время", "Закат");
			load(SKY, "Стиль", "Закат");
			load(AMBIENT, "Эффект", "Светлячки");
		}),
		new Preset("Зимняя ночь", "Снегопад, иней, ночь и космическое небо", Icons.SNOW, () -> {
			set(true, TIME, SKY, WINTER);
			set(false, AMBIENT);
			load(TIME, "Время", "Ночь");
			load(SKY, "Стиль", "Космос");
		}));

	private static void load(Module m, String setting, String value) {
		JsonObject o = new JsonObject();
		o.addProperty(setting, value);
		m.loadSettings(o);
	}

	public record Preset(String title, String hint, char icon, Runnable apply) {
		public void use() {
			apply.run();
			Config.save();
		}
	}
}
