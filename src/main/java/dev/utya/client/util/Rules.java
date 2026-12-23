package dev.utya.client.util;

import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class Rules {
	private static final CustomPacketPayload.Type<OptOut> TYPE = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("utya", "rules"));
	private static volatile boolean optOut;

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, StreamCodec.<FriendlyByteBuf, OptOut>of((buf, payload) -> {}, buf -> {
			buf.skipBytes(buf.readableBytes());
			return new OptOut();
		}));
		ClientPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> optOut = true);
		ClientPlayConnectionEvents.INIT.register((handler, mc) -> optOut = false);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
			if (funtime()) Toasts.push(Utya.COOL, "Правила FunTime", "Метка цели, подсветка игроков, перезарядки и автоинструмент здесь выключены");
		});
	}

	public static boolean strict() {
		return optOut || on("hypixel");
	}

	public static boolean funtime() {
		return on("funtime");
	}

	private static boolean on(String name) {
		ServerData server = Minecraft.getInstance().getCurrentServer();
		return server != null && server.ip.toLowerCase(Locale.ROOT).contains(name);
	}

	private record OptOut() implements CustomPacketPayload {
		@Override
		public Type<OptOut> type() {
			return TYPE;
		}
	}
}
