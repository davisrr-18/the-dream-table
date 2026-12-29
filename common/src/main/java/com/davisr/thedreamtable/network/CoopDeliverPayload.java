package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.DreamTableConfig;
import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.farm.FarmPreferences;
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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/** Delivers matching plain items from a trusted co-op helper's inventory into a teammate's active project at this table. */
public record CoopDeliverPayload(BlockPos table, UUID ownerUuid) implements CustomPayload {
	public static final Id<CoopDeliverPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "coop_deliver"));
	private static final RequestThrottle THROTTLE = new RequestThrottle(4, RequestThrottle.DEFAULT_WINDOW_TICKS);

	public static final PacketCodec<RegistryByteBuf, CoopDeliverPayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				buf.writeBlockPos(payload.table());
				CoopStatePayload.writeUuid(buf, payload.ownerUuid());
			},
			buf -> new CoopDeliverPayload(buf.readBlockPos(), CoopStatePayload.readUuid(buf)));

	public static void register() {
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(ID, CODEC, (payload, player) -> handle(player, payload));
	}

	private static void handle(ServerPlayerEntity player, CoopDeliverPayload payload) {
		MinecraftServer server = Entities.server(player);
		if (!THROTTLE.allow(player.getUuid(), server.getTicks())) {
			return;
		}
		DreamTableBlockEntity table = FarmNetwork.table(player, payload.table());
		if (table == null) {
			return;
		}
		if (!DreamTableConfig.trustedPlayersEnabled()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.coop_off_server"));
			CoopStatePayload.send(player, table);
			return;
		}
		if (!FarmPreferences.of(server).isTrusted(payload.ownerUuid(), player.getUuid())) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.action_result.forbidden"));
			CoopStatePayload.send(player, table);
			return;
		}
		TableSession session = table.existingSession(payload.ownerUuid());
		if (session == null || session.remainingMaterialCount() <= 0) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.coop_no_project"));
			CoopStatePayload.send(player, table);
			return;
		}
		session.deliverForHelper(player);
		CoopStatePayload.send(player, table);
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
