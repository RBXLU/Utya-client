package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Icons;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

public class Chat extends Module {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final int GRAY = 0x8A8F98;
	private final BoolSetting time = add(new BoolSetting("Время сообщений", true));
	private final BoolSetting stack = add(new BoolSetting("Склеивать повторы", true));
	private String last = "";
	private int count;
	private @Nullable Component shown;

	public Chat() {
		super("Чат", "Время у сообщений, а одинаковые сообщения подряд склеиваются в одно со счётчиком", Category.VISUAL, Icons.MESSAGE);
	}

	public Component decorate(Component message, List<GuiMessage> history, Runnable refresh) {
		if (!enabled) return message;
		String text = message.getString();
		count = stack.on() && text.equals(last) && !history.isEmpty() && history.getFirst().content() == shown ? count + 1 : 1;
		if (count > 1) {
			history.removeFirst();
			refresh.run();
		}
		last = text;
		MutableComponent out = Component.empty();
		if (time.on()) out.append(Component.literal(LocalTime.now().format(TIME) + " ").withColor(GRAY));
		out.append(message);
		if (count > 1) out.append(Component.literal(" ×" + count).withColor(GRAY));
		return shown = out;
	}
}
