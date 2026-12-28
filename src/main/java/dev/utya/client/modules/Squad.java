package dev.utya.client.modules;

import dev.utya.client.Hub;
import dev.utya.client.Modules;
import dev.utya.client.gui.ClickGui;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

public class Squad extends Module {
	private static final Map<String, String> PROBLEMS = Map.ofEntries(
		Map.entry("short", "Название слишком короткое"),
		Map.entry("busy", "Сначала выйди из своей команды"),
		Map.entry("exists", "Такое название уже занято"),
		Map.entry("owner", "Это может только глава команды"),
		Map.entry("nick", "Проверь ник"),
		Map.entry("member", "Этот игрок уже в команде"),
		Map.entry("declined", "Игрок отказался. Позвать снова можно через день"),
		Map.entry("full", "В команде нет мест"),
		Map.entry("gone", "Эта команда больше не зовёт тебя"),
		Map.entry("kicked", "Тебя исключили из этой команды"),
		Map.entry("slow", "Слишком часто. Подожди немного"),
		Map.entry("offline", "Нет связи с сервером команд"));
	public static KeyMapping key;
	private final BoolSetting chat = add(new BoolSetting("Чат команды в игре", true));
	private final BoolSetting sound = add(new BoolSetting("Звук сообщений", true));
	public String problem = "";
	public long failed;
	public boolean writing;

	public Squad() {
		super("Команда", "Общие метки и чат с друзьями. Создать команду или вступить можно в разделе «Команда» слева", Category.UTIL, Icons.USERS);
		enabled = true;
	}

	@Override
	public void tick() {
		while (key.consumeClick()) {
			if (!enabled || mc.player == null || mc.gui.screen() != null) continue;
			if (Hub.team == null) Toasts.push(Utya.CRY, "Команды пока нет", "Создай её в меню, в разделе «Команда»");
			else {
				mc.gui.openChatScreen(ChatComponent.ChatMethod.MESSAGE);
				writing = true;
			}
		}
	}

	public boolean on() {
		return enabled && Hub.team != null;
	}

	public boolean say(String text) {
		if (!on() || !writing || text.startsWith("/")) return false;
		if (Hub.online) Hub.send("say", "text", text);
		else problem("offline");
		return true;
	}

	public void message(Hub.Message m) {
		if (!enabled || !chat.on() || mc.player == null) return;
		mc.gui.hud.getChat().addClientSystemMessage(Component.empty().append(Component.literal(Lang.tr("Команда") + " · " + m.n() + ": ").withColor(Theme.ACCENT & 0xFFFFFF)).append(m.m()));
		if (sound.on() && !m.n().equals(Hub.name())) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, 1.4f, 0.4f));
	}

	public void changed(Hub.@Nullable Team old, Hub.@Nullable Team now) {
		if (old == null || now == null || old.id() != now.id()) return;
		now.members().stream().map(Hub.Member::n).filter(n -> old.members().stream().noneMatch(m -> m.n().equals(n))).forEach(n -> Toasts.push(Utya.LIKE, now.name(), Lang.tr("%s теперь в команде").formatted(n)));
		old.members().stream().map(Hub.Member::n).filter(n -> now.members().stream().noneMatch(m -> m.n().equals(n))).forEach(n -> Toasts.push(Utya.CRY, now.name(), Lang.tr("%s больше не в команде").formatted(n)));
		now.marks().stream().filter(m -> old.marks().stream().noneMatch(o -> o.id() == m.id())).forEach(Modules.MARKS::fresh);
	}

	public void problem(String code) {
		problem = PROBLEMS.getOrDefault(code, code);
		failed = System.currentTimeMillis();
		if (!(mc.gui.screen() instanceof ClickGui)) Toasts.push(Utya.CRY, "Команда", problem);
	}
}
