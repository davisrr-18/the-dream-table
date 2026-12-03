package com.davisr.thedreamtable.fabric;

//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.CustomPayload;
import com.davisr.thedreamtable.network.codec.PayloadTypes;
*///?} else {
//?}
import com.davisr.thedreamtable.platform.ClientNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
//? if <1.21 {
/*import net.minecraft.network.PacketByteBuf;
*///?} else {
import net.minecraft.network.packet.CustomPayload;
//?}

import java.util.function.Consumer;

/** Fabric API networking for the client side. Only loaded by the client entrypoint. */
final class FabricClientNetwork implements ClientNetwork {
	@Override
	public <T extends CustomPayload> void registerReceiver(CustomPayload.Id<T> id, Consumer<T> receiver) {
		//? if <1.21 {
		/*// Decoded on the network thread, where the buffer is still valid; received on the client thread.
		ClientPlayNetworking.registerGlobalReceiver(id.id(), (client, network, buf, sender) -> {
			T payload = PayloadTypes.decode(id, buf);
			client.execute(() -> receiver.accept(payload));
		});
		*///?} else {
		ClientPlayNetworking.registerGlobalReceiver(id, (payload, context) -> receiver.accept(payload));
		//?}
	}

	@Override
	public boolean canSend(CustomPayload.Id<?> id) {
		//? if <1.21 {
		/*return ClientPlayNetworking.canSend(id.id());
		*///?} else {
		return ClientPlayNetworking.canSend(id);
		//?}
	}

	@Override
	public void send(CustomPayload payload) {
		//? if <1.21 {
		/*PacketByteBuf body = PayloadTypes.encodeOrWarn(payload);
		if (body != null) {
			ClientPlayNetworking.send(payload.getId().id(), body);
		}
		*///?} else {
		ClientPlayNetworking.send(payload);
		//?}
	}
}
