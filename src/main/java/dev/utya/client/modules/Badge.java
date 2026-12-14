package dev.utya.client.modules;

import dev.utya.client.Online;
import dev.utya.client.UtyaClient;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Icons;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

public class Badge extends Module {
	private static final Component ICON = Component.literal("\ue000").withStyle(s -> s.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(UtyaClient.ID, "badge"))));
	public final BoolSetting head = add(new BoolSetting("Над головой", true));
	public final BoolSetting tab = add(new BoolSetting("В табе", true));

	public Badge() {
		super("Метка Utya", "Значок Ути у ников игроков с Utya Client. Сервер мода получает UUID игроков из таба и твою косметику", Category.VISUAL, Icons.BADGE);
		enabled = true;
	}

	public Component mark(Component name, UUID id, BoolSetting where) {
		return enabled && where.on() && Online.user(id) ? Component.empty().append(ICON).append(" ").append(name) : name;
	}
}
