package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.network.RequestSessionPayload;
import com.davisr.thedreamtable.network.SessionSyncPayload;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Receives the local player's own session from the server. A table's copy on the client starts without one,
 * for example after its chunk loads again, so the table the hologram follows asks for it once a second, and so does
 * one table in view at a time.
 */
public final class OwnSessions {
	private static final int RETRY_TICKS = 20;
	private static int cooldown;
	/** Tables drawn without a session, oldest first. A drawn table adds itself again until it has one. */
	private static final Set<BlockPos> WANTED = new LinkedHashSet<>();
	/** When each drawn table last asked, so a table that just appeared asks at once instead of waiting for its turn in the queue. */
	private static final Map<BlockPos, Integer> ASKED = new HashMap<>();
	private static int now;

	private OwnSessions() {
	}

	public static void register() {
		Platform.clientNetwork().registerReceiver(SessionSyncPayload.ID, payload -> {
			MinecraftClient client = MinecraftClient.getInstance();
			if (client.world != null && client.player != null && client.world.getBlockEntity(payload.table()) instanceof DreamTableBlockEntity table) {
				table.receiveOwnSession(client.player.getUuid(), payload.session());
				ASKED.remove(payload.table());
				BuildProgressLine.observe(payload.table(), table.session(client.player));
			}
		});
		Platform.clientEvents().onTickEnd(OwnSessions::requestMissing);
	}

	static void want(BlockPos table) {
		BlockPos key = table.toImmutable();
		WANTED.add(key);
		MinecraftClient client = MinecraftClient.getInstance();
		Integer last = ASKED.get(key);
		if (client.world != null && client.player != null && (last == null || now - last >= RETRY_TICKS)) {
			ASKED.put(key, now);
			request(client, key);
		}
	}

	private static void requestMissing(MinecraftClient client) {
		now++;
		if (client.world == null || client.player == null) {
			WANTED.clear();
			ASKED.clear();
			return;
		}
		if (cooldown-- > 0) {
			return;
		}
		cooldown = RETRY_TICKS;
		request(client, DreamTableHologram.trackedTable());
		request(client, BuildProgressLine.watched());
		Iterator<BlockPos> wanted = WANTED.iterator();
		if (wanted.hasNext()) {
			BlockPos next = wanted.next();
			wanted.remove();
			request(client, next);
		}
	}

	private static void request(MinecraftClient client, BlockPos pos) {
		if (pos != null && client.world.getBlockEntity(pos) instanceof DreamTableBlockEntity table && !table.hasOwnSession()
				&& Platform.clientNetwork().canSend(RequestSessionPayload.ID)) {
			Platform.clientNetwork().send(new RequestSessionPayload(pos));
		}
	}
}
