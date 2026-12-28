package dev.utya.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.utya.client.gui.ClickGui;
import dev.utya.client.gui.HudEditor;
import dev.utya.client.module.Module;
import dev.utya.client.module.Widget;
import dev.utya.client.modules.ChinaHat;
import dev.utya.client.modules.Cosmetics;
import dev.utya.client.modules.FreeLook;
import dev.utya.client.modules.Marks;
import dev.utya.client.modules.Phrases;
import dev.utya.client.modules.SlotLock;
import dev.utya.client.modules.Squad;
import dev.utya.client.modules.Zoom;
import dev.utya.client.music.Media;
import dev.utya.client.util.Ribbons;
import dev.utya.client.util.Rules;
import dev.utya.client.util.Target;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.client.player.ClientHotbarScrollEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UtyaClient implements ClientModInitializer {
	public static final String ID = "utya";
	public static final Logger LOG = LoggerFactory.getLogger("Utya Client");
	private static final Set<Integer> HELD = new HashSet<>();
	private static KeyMapping menu;

	@Override
	public void onInitializeClient() {
		Config.load();
		Theme.accent(Modules.UI.accent(), true);
		Ribbons.register();
		Rules.register();
		Discord.start();
		Media.start();
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
		menu = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.utya.menu", InputConstants.KEY_RSHIFT, category));
		Zoom.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.utya.zoom", InputConstants.KEY_C, category));
		Marks.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.utya.mark", InputConstants.KEY_B, category));
		FreeLook.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.utya.freelook", InputConstants.KEY_LALT, category));
		SlotLock.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.utya.lock", InputConstants.KEY_K, category));
		Phrases.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.utya.phrases", InputConstants.KEY_H, category));
		Squad.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.utya.team", InputConstants.KEY_Y, category));
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(Modules.MARKS.command()));

		ClientTickEvents.END_CLIENT_TICK.register(UtyaClient::tick);
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Config.save());
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) return;
			Modules.ISLANDS.onChat(message.getString());
			Modules.KILL_EFFECT.onChat(message.getString());
		});
		ClientHotbarScrollEvents.ALLOW.register((inventory, from, to, x, y) -> !Modules.ZOOM.onScroll(y) && !Modules.MARKS.scroll(y));
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			ScreenEvents.afterExtract(screen).register((s, g) -> {
				if (Modules.PLAYER.over() && !mc.gui.hud.isHidden()) Modules.PLAYER.draw(g, false);
			});
			ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> !Modules.PLAYER.click(event));
		});
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && entity instanceof LivingEntity) {
				Target.attack(entity);
				Modules.HIT_SOUND.onHit();
				Modules.HIT_PARTICLES.onHit(entity);
				Modules.HITMARKER.onHit();
			}
			return InteractionResult.PASS;
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide()) Target.interact(entity);
			return InteractionResult.PASS;
		});
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (!(renderer instanceof AvatarRenderer<?> avatar)) return;
			helper.register(new Cosmetics.Layer(avatar));
			helper.register(new ChinaHat.Layer(avatar));
		});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(ID, "hud"), g -> {
			boolean editor = Minecraft.getInstance().gui.screen() instanceof HudEditor;
			for (Module m : Modules.ALL) {
				if (m instanceof Widget w) {
					if (!editor && w != Modules.ISLAND && !(w == Modules.PLAYER && Modules.PLAYER.over())) w.draw(g, false);
				} else if (m.enabled) m.hud(g);
			}
			if (!editor) Modules.ISLAND.draw(g, false);
			Modules.PHRASES.wheel.draw(g, "");
			Modules.MARKS.wheel(g);
			Toasts.render(g);
		});
	}

	public static KeyMapping menuKey() {
		return menu;
	}

	private static void tick(Minecraft mc) {
		Modules.ALL.forEach(Module::tick);
		Target.tick(mc);
		Profiles.tick(mc);
		Online.tick(mc);
		Discord.tick(mc);
		Hub.tick();
		Modules.PLAYER.share();
		while (menu.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new ClickGui(null));
		if (mc.gui.screen() != null) return;
		for (Module m : Modules.ALL) {
			if (m.key == -1) continue;
			boolean down = InputConstants.isKeyDown(m.key);
			if (down && HELD.add(m.key)) m.toggle();
			else if (!down) HELD.remove(m.key);
		}
	}
}
