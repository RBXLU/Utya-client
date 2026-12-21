package dev.utya.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.utya.client.module.Module;
import dev.utya.client.module.Widget;
import dev.utya.client.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UtyaClient implements ClientModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("Utya Client");
	public static final String ID = "utya";
	private boolean left, right;

	public void onInitializeClient() {
		Modules.load();
		Rules.register();
		Ribbons.register();
		net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay)
				return;
			String text = message.getString();
			Modules.KILL.onChat(text);
			if (Modules.LAST_LIFE.enabled
				&& text.matches("(?iu).*(your bed|ваш[уа] кроват|тво[юя] кроват|all beds|все кровати).*")
				&& text.matches("(?iu).*(destr|dismant|broke|break|разруш|слом|уничтож|сн[её]с).*"))
				Modules.LAST_LIFE.destroyed();
		});
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
		var menu =
			KeyMappingHelper.registerKeyMapping(new KeyMapping("key.utya.menu", InputConstants.KEY_RSHIFT, category));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (menu.consumeClick())
				if (mc.screen == null && mc.player != null)
					mc.setScreen(new Panel());
			Target.tick(mc);
			for (Module m : Modules.ALL) m.tick();
		});
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && entity instanceof LivingEntity) {
				Target.attack(entity);
				Modules.SOUND.onHit();
				Modules.HIT.onHit();
				Modules.PARTICLES.onHit(entity);
			}
			return InteractionResult.PASS;
		});
		HudElementRegistry.replaceElement(
			net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CROSSHAIR, original -> (g, delta) -> {
				Minecraft mc = Minecraft.getInstance();
				if (!Modules.CROSSHAIR.enabled || mc.player == null || mc.player.isSpectator()
					|| !mc.options.getCameraType().isFirstPerson())
					original.render(g, delta);
				else
					Modules.CROSSHAIR.draw(g);
			});
		HudElementRegistry.replaceElement(
			net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.STATUS_EFFECTS,
			original -> (g, delta) -> {
				if (!Modules.EFFECTS.hidesVanilla())
					original.render(g, delta);
			});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(ID, "hud"), (g, delta) -> {
			var mc = Minecraft.getInstance();
			if (mc.player == null || mc.options.hideGui || mc.screen instanceof Panel)
				return;
			boolean l = mc.options.keyAttack.isDown(), r = mc.options.keyUse.isDown();
			if (l && !left)
				Clicks.click(true);
			if (r && !right)
				Clicks.click(false);
			left = l;
			right = r;
			for (Module m : Modules.ALL) {
				if (m instanceof Widget w)
					w.draw(g, false);
				else if (m.enabled)
					m.hud(g);
			}
			Toasts.render(g);
		});
	}
}
