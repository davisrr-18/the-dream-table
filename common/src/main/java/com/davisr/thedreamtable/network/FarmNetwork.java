package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.farm.FarmAction;
import com.davisr.thedreamtable.farm.FarmDirectory;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Shared table, key, directory, and owner checks for farm payload handlers. */
final class FarmNetwork {
	private static final RefreshCoalescer REFRESHES = new RefreshCoalescer();

	private FarmNetwork() {
	}

	record Checked(DreamTableBlockEntity table, FarmDirectory.Located farm) {
	}

	static @Nullable DreamTableBlockEntity table(ServerPlayerEntity player, BlockPos pos) {
		if (!(player.currentScreenHandler instanceof DreamTableScreenHandler handler)
				|| !handler.getTablePos().equals(pos) || !handler.canUse(player)) {
			return null;
		}
		//? if <1.21.11 {
		return player.getWorld().getBlockEntity(pos) instanceof DreamTableBlockEntity table ? table : null;
		//?} else {
		/*return player.getEntityWorld().getBlockEntity(pos) instanceof DreamTableBlockEntity table ? table : null;
		*///?}
	}

	static @Nullable Checked authorize(ServerPlayerEntity player, BlockPos tablePos, String externalKey, FarmAction action,
			FarmActionResultPayload.Action resultAction) {
		DreamTableBlockEntity table = table(player, tablePos);
		if (table == null) {
			result(player, externalKey, resultAction, FarmActionResultPayload.Result.FORBIDDEN);
			return null;
		}
		FarmDirectory.Located farm = authorizeFarm(player, externalKey, action, resultAction);
		return farm == null ? null : new Checked(table, farm);
	}

	/** The key and owner checks without an open table, for work that finishes after the player left the screen. */
	static @Nullable FarmDirectory.Located authorizeFarm(ServerPlayerEntity player, String externalKey, FarmAction action,
			FarmActionResultPayload.Action resultAction) {
		FarmPayloadGuard.Parsed parsed = FarmPayloadGuard.parse(externalKey);
		if (parsed.key() == null) {
			result(player, externalKey, resultAction, FarmActionResultPayload.Result.INVALID_INPUT);
			return null;
		}
		//? if <1.21.11 {
		FarmDirectory.Located located = FarmDirectory.resolve(player.getServer(), parsed.key()).orElse(null);
		//?} else {
		/*FarmDirectory.Located located = FarmDirectory.resolve(player.getEntityWorld().getServer(), parsed.key()).orElse(null);
		*///?}
		FarmActionResultPayload.Result authorization = FarmPayloadGuard.authorize(
				located == null ? null : located.record(), player.getUuid(), action);
		if (authorization != FarmActionResultPayload.Result.SUCCESS) {
			result(player, externalKey, resultAction, authorization);
			return null;
		}
		return located;
	}

	static void result(ServerPlayerEntity player, String key, FarmActionResultPayload.Action action, FarmActionResultPayload.Result result) {
		Platform.network().send(player, new FarmActionResultPayload(key, action, result));
	}

	/**
	 * Sends the player's My Farms list now, or merges the request into one later send when the last one went out less
	 * than {@link RefreshCoalescer#DEFAULT_INTERVAL_TICKS} ago. Every handler that changes a farm calls this, including
	 * for a third party, so the refreshes those mutations cause cost at most two full scans a second for one player. It
	 * does not bound the plain list read, which has its own budget and short repeat cache in {@link LoadedFarmsPayload},
	 * nor the other handlers' scans, which each have their own {@link RequestThrottle}.
	 */
	static void refresh(ServerPlayerEntity player) {
		//? if <1.21.11 {
		if (REFRESHES.request(player.getUuid(), player.getServer().getTicks())) {
		//?} else {
		/*if (REFRESHES.request(player.getUuid(), player.getEntityWorld().getServer().getTicks())) {
		*///?}
			LoadedFarmsPayload.send(player);
		}
	}

	/** Releases the merged refreshes once due and forgets leaving players; called once from {@code LoadedFarmsPayload.register}. */
	static void register() {
		Platform.serverEvents().onTickEnd(server -> {
			for (UUID id : REFRESHES.flush(server.getTicks())) {
				ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
				if (player != null) {
					LoadedFarmsPayload.send(player);
				}
			}
		});
		Platform.serverEvents().onPlayerDisconnect((player, server) -> server.execute(() -> REFRESHES.forget(player.getUuid())));
	}
}
