package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.farm.FarmAction;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmSmelter;
import com.davisr.thedreamtable.platform.Platform;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.CustomPayload;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
//?}
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/** Refuels a finished smelter array from the player's inventory (or coal in Creative). */
public record SmelterRefuelPayload(BlockPos table, String key, int maxItems) implements CustomPayload {
	private static final int MAX_KEY_LENGTH = 256;
	static final RequestThrottle THROTTLE = new RequestThrottle(2, RequestThrottle.DEFAULT_WINDOW_TICKS);
	public static final Id<SmelterRefuelPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "smelter_refuel"));
	public static final PacketCodec<RegistryByteBuf, SmelterRefuelPayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				buf.writeBlockPos(payload.table());
				buf.writeString(payload.key(), MAX_KEY_LENGTH);
				buf.writeVarInt(payload.maxItems());
			},
			buf -> new SmelterRefuelPayload(buf.readBlockPos(), buf.readString(MAX_KEY_LENGTH), buf.readVarInt()));

	public static void register() {
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(ID, CODEC, (payload, player) -> handle(player, payload));
	}

	private static void handle(ServerPlayerEntity player, SmelterRefuelPayload payload) {
		if (!THROTTLE.allow(player.getUuid(), Entities.server(player).getTicks())) {
			return;
		}
		FarmNetwork.Checked checked = FarmNetwork.authorize(player, payload.table(), payload.key(), FarmAction.CONTROLS, FarmActionResultPayload.Action.REPAIR);
		if (checked == null) {
			return;
		}
		if (FarmSmelter.refuel(checked.table().session(player), player, FarmLoader.Located.of(checked.farm()), payload.maxItems())) {
			FarmDetailsPayload.send(player, checked);
		}
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
