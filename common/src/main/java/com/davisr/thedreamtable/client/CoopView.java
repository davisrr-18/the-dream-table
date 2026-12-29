package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.network.CoopDeliverPayload;
import com.davisr.thedreamtable.network.CoopStatePayload;
import com.davisr.thedreamtable.network.CoopTrustPayload;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/** Client cache of the server's co-op trust lists and active trusted-friend projects at the open Dream Table. */
public final class CoopView {
	private static final long RETRY_MS = 1000L;
	private static BlockPos requestedTable;
	private static long lastRequestAt;
	private static CoopStatePayload state;

	private CoopView() {
	}

	public static void register() {
		Platform.clientNetwork().registerReceiver(CoopStatePayload.ID, payload -> state = payload);
	}

	public static void ensure(BlockPos table) {
		if (table == null) {
			return;
		}
		boolean answered = state != null && state.enabled() && table.equals(state.table());
		long now = Util.getMeasuringTimeMs();
		if (table.equals(requestedTable) && (answered || now - lastRequestAt < RETRY_MS)) {
			return;
		}
		if (Platform.clientNetwork().canSend(CoopStatePayload.Request.ID)) {
			requestedTable = table;
			lastRequestAt = now;
			Platform.clientNetwork().send(new CoopStatePayload.Request(table));
		}
	}

	public static void invalidate() {
		requestedTable = null;
		lastRequestAt = 0;
		state = null;
	}

	public static boolean received(BlockPos table) {
		return state != null && state.table().equals(table);
	}

	public static boolean enabled() {
		return state == null || state.enabled();
	}

	public static List<CoopStatePayload.PlayerEntry> trusted() {
		return state == null ? List.of() : state.trusted();
	}

	public static List<CoopStatePayload.PlayerEntry> online() {
		return state == null ? List.of() : state.online();
	}

	public static List<String> trustingYou() {
		return state == null ? List.of() : state.trustingYou();
	}

	public static List<CoopStatePayload.HelperProject> projectsFor(BlockPos table) {
		return state != null && state.enabled() && state.table().equals(table) ? state.projects() : List.of();
	}

	public static void setTrust(BlockPos table, UUID target, boolean trust) {
		if (Platform.clientNetwork().canSend(CoopTrustPayload.ID)) {
			Platform.clientNetwork().send(new CoopTrustPayload(table, target, trust));
		}
	}

	public static void deliver(BlockPos table, UUID ownerUuid) {
		if (Platform.clientNetwork().canSend(CoopDeliverPayload.ID)) {
			Platform.clientNetwork().send(new CoopDeliverPayload(table, ownerUuid));
		}
	}
}
