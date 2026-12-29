package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.DreamTableConfig;
import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.farm.FarmPreferences;
import com.davisr.thedreamtable.farm.FarmProtection;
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

/** Adds or removes a player from the sender's trusted co-op list from the Settings -> Trusted Players screen. */
public record CoopTrustPayload(BlockPos table, UUID target, boolean trust) implements CustomPayload {
	public static final Id<CoopTrustPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "coop_trust"));
	private static final RequestThrottle THROTTLE = new RequestThrottle(4, RequestThrottle.DEFAULT_WINDOW_TICKS);

	public static final PacketCodec<RegistryByteBuf, CoopTrustPayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				buf.writeBlockPos(payload.table());
				CoopStatePayload.writeUuid(buf, payload.target());
				buf.writeBoolean(payload.trust());
			},
			buf -> new CoopTrustPayload(buf.readBlockPos(), CoopStatePayload.readUuid(buf), buf.readBoolean()));

	public static void register() {
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(ID, CODEC, (payload, player) -> handle(player, payload));
	}

	private static void handle(ServerPlayerEntity player, CoopTrustPayload payload) {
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
		FarmPreferences preferences = FarmPreferences.of(server);
		if (payload.trust()) {
			ServerPlayerEntity other = server.getPlayerManager().getPlayer(payload.target());
			if (other == null) {
				TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.command_trust_not_online",
						FarmProtection.playerDisplayName(server, payload.target())));
				CoopStatePayload.send(player, table);
				return;
			}
			Text targetName = other.getName();
			FarmPreferences.TrustResult result = preferences.trust(player.getUuid(), payload.target());
			switch (result) {
				case ADDED -> {
					TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.coop_trusted", targetName));
					TableNoticePayload.info(other, Text.translatable("gui.the_dream_table.coop_trusted_by", player.getName()));
					CoopStatePayload.notifyTrustChanged(server, player.getUuid(), payload.target());
				}
				case ALREADY_TRUSTED -> TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.coop_already_trusted", targetName));
				case SELF -> TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.coop_trust_self"));
				case LIMIT_REACHED -> TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.coop_trust_limit", FarmPreferences.MAX_TRUSTED_PER_PLAYER));
			}
		} else {
			Text targetName = Text.literal(FarmProtection.playerDisplayName(server, payload.target()));
			if (preferences.untrust(player.getUuid(), payload.target())) {
				TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.coop_untrusted", targetName));
				ServerPlayerEntity other = server.getPlayerManager().getPlayer(payload.target());
				if (other != null) {
					TableNoticePayload.problem(other, Text.translatable("gui.the_dream_table.coop_untrusted_by", player.getName()));
				}
				CoopStatePayload.notifyTrustChanged(server, player.getUuid(), payload.target());
			} else {
				TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.coop_not_trusted", targetName));
				CoopStatePayload.send(player, table);
			}
		}
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
