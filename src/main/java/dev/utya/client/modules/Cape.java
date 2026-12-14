package dev.utya.client.modules;

import dev.utya.client.UtyaClient;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Icons;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

public class Cape extends Module {
	public static final List<ClientAsset.Texture> TEXTURES = Stream.of("utya", "night", "sakura", "flame", "neon")
		.<ClientAsset.Texture>map(f -> new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath(UtyaClient.ID, "cape/" + f))).toList();
	public final ModeSetting style = add(new ModeSetting("Стиль", "Утя", "Ночь", "Сакура", "Пламя", "Неон"));

	public Cape() {
		super("Плащ", "HD-плащ с Утей и другими стилями. Видишь его только ты", Category.VISUAL, Icons.FLAG);
	}

	public PlayerSkin apply(PlayerSkin skin) {
		return enabled ? new PlayerSkin(skin.body(), TEXTURES.get(style.index()), skin.elytra(), skin.model(), skin.secure()) : skin;
	}
}
