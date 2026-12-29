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

/** Feeds ready animals in a finished farm to breed them; the server checks the farm, count and food cost. */
public record FeedFarmMobsPayload(BlockPos table, String key, FarmMobs.Mob mob, int count) implements CustomPayload {
	private static final int MAX_KEY_LENGTH = 256;
	static final RequestThrottle THROTTLE = new RequestThrottle(2, RequestThrottle.DEFAULT_WINDOW_TICKS);
	public static final Id<FeedFarmMobsPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "feed_farm_mobs"));
	public static final PacketCodec<RegistryByteBuf, FeedFarmMobsPayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				buf.writeBlockPos(payload.table());
				buf.writeString(payload.key(), MAX_KEY_LENGTH);
				buf.writeEnumConstant(payload.mob());
				buf.writeVarInt(payload.count());
			},
			buf -> new FeedFarmMobsPayload(buf.readBlockPos(), buf.readString(MAX_KEY_LENGTH), buf.readEnumConstant(FarmMobs.Mob.class), buf.readVarInt()));

	public static void register() {
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(ID, CODEC, (payload, player) -> handle(player, payload));
	}

	private static void handle(ServerPlayerEntity player, FeedFarmMobsPayload payload) {
		if (!THROTTLE.allow(player.getUuid(), Entities.server(player).getTicks())) {
			return;
		}
		FarmNetwork.Checked checked = FarmNetwork.authorize(player, payload.table(), payload.key(), FarmAction.CONTROLS, FarmActionResultPayload.Action.REPAIR);
		if (checked == null) {
			return;
		}
		FarmMobs.Mob before = checked.farm().farm().animal();
		if (FarmCare.feed(checked.table().session(player), player, FarmLoader.Located.of(checked.farm()), payload.mob(), payload.count())) {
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
