package dev.utya.client;

import com.google.gson.JsonObject;
import dev.utya.client.module.Module;
import dev.utya.client.util.Icons;
import java.util.List;
import org.jspecify.annotations.Nullable;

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
		new Preset("Неоновая ночь", "Бирюзовые орбиты, двойной след и звёздная пыль", Icons.ORBIT, Scene.NEON),
		new Preset("Сакура на рассвете", "Розовые лепестки, нимб и лотос при прыжке", Icons.LEAF, Scene.BLOSSOM),
		new Preset("Золотая осень", "Янтарные кольца, закат и осенние листья", Icons.SUN, Scene.AUTUMN),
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

	public enum Scene {
		NEON("Лаванда", "Ночь", "Космос", "Звёздная пыль", "Сатурн", "Двойное кольцо", 0.49f, 0.77f, 0xFF140A2E, 0xFF54358F, 0xFF52FFEF),
		BLOSSOM("Сакура", "Рассвет", "Сакура", "Лепестки сакуры", "Нимб", "Лотос", 0.94f, 0.90f, 0xFFAE6593, 0xFFFFB4C8, 0xFFFFE3EF),
		AUTUMN("Закат", "Закат", "Медовый час", "Осенние листья", "Кольцо", "Кольцо", 0.10f, 0.045f, 0xFFB74739, 0xFFFFBF66, 0xFFFFE794);

		private final String theme, time, sky, ambient, aura, jump;
		private final float hue, trail;
		public final int top, horizon, light;

		Scene(String theme, String time, String sky, String ambient, String aura, String jump, float hue, float trail, int top, int horizon, int light) {
			this.theme = theme;
			this.time = time;
			this.sky = sky;
			this.ambient = ambient;
			this.aura = aura;
			this.jump = jump;
			this.hue = hue;
			this.trail = trail;
			this.top = top;
			this.horizon = horizon;
			this.light = light;
		}

		private void apply() {
			set(true, TIME, SKY, AMBIENT, AURA, JUMP, TRAILS);
			set(false, WINTER, FALLING_LEAVES, PARADE);
			UI.theme.set(theme);
			load(TIME, "Время", time);
			load(SKY, "Стиль", sky);
			load(AMBIENT, "Эффект", ambient);
			load(AURA, "Форма", aura);
			load(JUMP, "Стиль", jump);
			for (Module m : List.of(AURA, TRAILS, JUMP)) {
				JsonObject o = new JsonObject();
				o.addProperty("Цвет", m == TRAILS ? trail : hue);
				o.addProperty("Радуга", false);
				if (m != JUMP) o.addProperty("Частицы", "Свечение");
				if (m == TRAILS) o.addProperty("Переплетение", this == NEON);
				m.loadSettings(o);
			}
		}
	}

	private static void load(Module m, String setting, String value) {
		JsonObject o = new JsonObject();
		o.addProperty(setting, value);
		m.loadSettings(o);
	}

	public record Preset(String title, String hint, char icon, Runnable apply, @Nullable Scene scene) {
		Preset(String title, String hint, char icon, Runnable apply) {
			this(title, hint, icon, apply, null);
		}

		Preset(String title, String hint, char icon, Scene scene) {
			this(title, hint, icon, scene::apply, scene);
		}

		public void use() {
			apply.run();
			Config.save();
		}
	}
}
