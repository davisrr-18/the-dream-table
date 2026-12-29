package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.farm.FarmAction;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmWool;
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
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockPos;

/** Runs Wool Farm maintenance from Farm Controls: refilling shears in dispensers or dyeing the sheep flock. */
public record WoolFarmActionPayload(BlockPos table, String key, Action action, DyeColor color) implements CustomPayload {
	public enum Action {
		REFILL_SHEARS,
		DYE_SHEEP
	}

	private static final int MAX_KEY_LENGTH = 256;
	static final RequestThrottle THROTTLE = new RequestThrottle(2, RequestThrottle.DEFAULT_WINDOW_TICKS);
	public static final Id<WoolFarmActionPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "wool_farm_action"));
	public static final PacketCodec<RegistryByteBuf, WoolFarmActionPayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				buf.writeBlockPos(payload.table());
				buf.writeString(payload.key(), MAX_KEY_LENGTH);
				buf.writeEnumConstant(payload.action());
				buf.writeEnumConstant(payload.color());
			},
			buf -> new WoolFarmActionPayload(buf.readBlockPos(), buf.readString(MAX_KEY_LENGTH),
					buf.readEnumConstant(Action.class), buf.readEnumConstant(DyeColor.class)));

	public static void register() {
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(ID, CODEC, (payload, player) -> handle(player, payload));
	}

	private static void handle(ServerPlayerEntity player, WoolFarmActionPayload payload) {
		if (!THROTTLE.allow(player.getUuid(), Entities.server(player).getTicks())) {
			return;
		}
		FarmNetwork.Checked checked = FarmNetwork.authorize(player, payload.table(), payload.key(), FarmAction.CONTROLS, FarmActionResultPayload.Action.REPAIR);
		if (checked == null) {
			return;
		}
		boolean changed = switch (payload.action()) {
			case REFILL_SHEARS -> FarmWool.refillShears(checked.table().session(player), player, FarmLoader.Located.of(checked.farm()));
			case DYE_SHEEP -> FarmWool.dyeSheep(checked.table().session(player), player, FarmLoader.Located.of(checked.farm()), payload.color());
		};
		if (changed) {
			FarmDetailsPayload.send(player, checked);
		}
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
