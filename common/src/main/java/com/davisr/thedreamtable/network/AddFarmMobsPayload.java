package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.block.entity.FarmCare;
import com.davisr.thedreamtable.farm.FarmAction;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.platform.Platform;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.CustomPayload;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
//?}
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/** Buys mobs for a finished farm; the server checks the farm, the count and the price. */
public record AddFarmMobsPayload(BlockPos table, String key, FarmMobs.Mob mob, int count) implements CustomPayload {
	private static final int MAX_KEY_LENGTH = 256;
	static final RequestThrottle THROTTLE = new RequestThrottle(2, RequestThrottle.DEFAULT_WINDOW_TICKS);
	public static final Id<AddFarmMobsPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "add_farm_mobs"));
	public static final PacketCodec<RegistryByteBuf, AddFarmMobsPayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				buf.writeBlockPos(payload.table());
				buf.writeString(payload.key(), MAX_KEY_LENGTH);
				buf.writeEnumConstant(payload.mob());
				buf.writeVarInt(payload.count());
			},
			buf -> new AddFarmMobsPayload(buf.readBlockPos(), buf.readString(MAX_KEY_LENGTH), buf.readEnumConstant(FarmMobs.Mob.class), buf.readVarInt()));

	public static void register() {
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(ID, CODEC, (payload, player) -> handle(player, payload));
	}

	private static void handle(ServerPlayerEntity player, AddFarmMobsPayload payload) {
		if (!THROTTLE.allow(player.getUuid(), Entities.server(player).getTicks())) {
			return;
		}
		// The same owner-only permission as Repair: both put things into the farm.
		FarmNetwork.Checked checked = FarmNetwork.authorize(player, payload.table(), payload.key(), FarmAction.REPAIR, FarmActionResultPayload.Action.REPAIR);
		if (checked == null) {
			return;
		}
		FarmMobs.Mob before = checked.farm().farm().animal();
		if (FarmCare.addMobs(checked.table().session(player), player, FarmLoader.Located.of(checked.farm()), payload.mob(), payload.count())) {
			FarmDetailsPayload.send(player, checked);
			if (before == null && payload.mob().exclusive()) {
				FarmNetwork.refresh(player);
			}
		}
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
