package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.setting.TextSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Rules;
import dev.utya.client.util.Target;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import dev.utya.client.util.Wheel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;

public class Phrases extends Module {
	public static KeyMapping key;
	private final NumSetting pause = add(new NumSetting("Пауза между повторами", 30, 5, 120, 5, " с"));
	private final List<TextSetting> phrases = new ArrayList<>();
	private final Map<TextSetting, Long> sent = new HashMap<>();
	public final Wheel wheel = new Wheel(() -> phrases.stream().map(p -> new Wheel.Item(text(p), '\0', 0)).toList());

	public Phrases() {
		super("Быстрые фразы", "Нажми H, и в чат уйдёт первая фраза. Удерживай H и веди мышь, чтобы выбрать другую. На Hypixel выключены", Category.UTIL, Icons.CHAT);
		String[] texts = {"спек", "!спек", "gg", "{nick}, го 1 на 1", "спасибо", ""};
		for (int i = 0; i < texts.length; i++) phrases.add(add(new TextSetting("Фраза " + (i + 1), texts[i])));
	}

	@Override
	public void tick() {
		int i = wheel.tick(key, enabled && !Rules.strict());
		if (i >= 0) send(phrases.get(i));
	}

	private String text(TextSetting p) {
		String text = p.get().strip().replace("{xyz}", mc.player.blockPosition().toShortString());
		return Target.get() == null ? text : text.replace("{nick}", Target.get().getName().getString());
	}

	private void send(TextSetting p) {
		String text = text(p);
		long now = System.currentTimeMillis(), wait = sent.getOrDefault(p, 0L) + pause.i() * 1000L - now;
		if (text.isEmpty()) return;
		if (text.contains("{nick}")) Toasts.push(Utya.CRY, "Некого подставить", "Сначала ударь игрока, тогда вместо {nick} встанет его ник");
		else if (wait > 0) Toasts.push(Utya.CRY, "Фраза уже отправлена", Lang.tr("Повторить можно через %d с").formatted(wait / 1000 + 1));
		else {
			sent.put(p, now);
			if (text.startsWith("/")) mc.player.connection.sendCommand(text.substring(1));
			else mc.player.connection.sendChat(text);
		}
	}
}
