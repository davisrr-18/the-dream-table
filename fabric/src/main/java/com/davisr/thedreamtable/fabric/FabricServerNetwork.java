package com.davisr.thedreamtable.fabric;

//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.CustomPayload;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.PayloadTypes;
import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
*///?} else {
//?}
import com.davisr.thedreamtable.platform.ServerNetwork;
//? if <1.21 {
//?} else {
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
//?}
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
//? if <1.21 {
/*import net.minecraft.network.PacketByteBuf;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
//?}
import net.minecraft.server.network.ServerPlayerEntity;

//? if <1.21 {
/*/^* Fabric API networking for the server side: one channel per payload, named by its id. ^/
final class FabricServerNetwork implements ServerNetwork {
*///?} else {
/** Fabric API networking for the server side. */
final class FabricServerNetwork implements ServerNetwork {
//?}
	@Override
	public <T extends CustomPayload> void registerServerToClient(CustomPayload.Id<T> id, PacketCodec<RegistryByteBuf, T> codec) {
		//? if <1.21 {
		/*PayloadTypes.register(id, codec);
		*///?} else {
		PayloadTypeRegistry.playS2C().register(id, codec);
		//?}
	}

	@Override
	public <T extends CustomPayload> void registerClientToServer(CustomPayload.Id<T> id, PacketCodec<RegistryByteBuf, T> codec, Handler<T> handler) {
		//? if <1.21 {
		/*PayloadTypes.register(id, codec);
		// 1.20.1 calls this on the network thread with a buffer released afterwards, so it is decoded here and handled on the server thread.
		ServerPlayNetworking.registerGlobalReceiver(id.id(), (server, player, network, buf, sender) -> {
			T payload = PayloadTypes.decode(id, buf);
			server.execute(() -> handler.handle(payload, player));
		});
		*///?} else {
		PayloadTypeRegistry.playC2S().register(id, codec);
		ServerPlayNetworking.registerGlobalReceiver(id, (payload, context) -> context.server().execute(() -> handler.handle(payload, context.player())));
		//?}
	}

	@Override
	public void send(ServerPlayerEntity player, CustomPayload payload) {
		if (player.networkHandler != null) {
			//? if <1.21 {
			/*PacketByteBuf body = PayloadTypes.encodeOrWarn(payload);
			if (body != null) {
				ServerPlayNetworking.send(player, payload.getId().id(), body);
			}
			*///?} else {
			ServerPlayNetworking.send(player, payload);
			//?}
		}
	}

	@Override
	public boolean canSend(ServerPlayerEntity player, CustomPayload.Id<?> id) {
		// A fake player has no connection, and Fabric's check reads it.
		//? if <1.21 {
		/*return player.networkHandler != null && ServerPlayNetworking.canSend(player, id.id());
		*///?} else {
		return player.networkHandler != null && ServerPlayNetworking.canSend(player, id);
		//?}
	}
}
