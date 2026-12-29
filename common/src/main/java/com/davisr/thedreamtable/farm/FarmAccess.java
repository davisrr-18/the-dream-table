package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.DreamTableConfig;
import net.minecraft.server.MinecraftServer;

import java.util.UUID;

/**
 * The one access rule for finished farms, evaluated from server-owned records: the owner may perform every action,
 * and a player trusted by the owner may view, favorite, track, inspect alerts, repair and use Farm Controls when
 * {@code trusted_players_enabled} is on. Destructive and quota actions (Keep Loaded, Take Down, Forget) stay owner-only.
 * Server operators keep their own power over protected farms in {@link FarmProtection}, not here.
 */
public final class FarmAccess {
	private FarmAccess() {
	}

	public static boolean isOwner(FarmRecord farm, UUID actorUuid) {
		return farm.ownerUuid().equals(actorUuid);
	}

	/** Owner-only check without co-op trust. */
	public static boolean allows(FarmRecord farm, UUID actorUuid, FarmAction action) {
		return isOwner(farm, actorUuid);
	}

	/** Pure access check given whether {@code actorUuid} is currently trusted by the farm's owner. */
	public static boolean allows(FarmRecord farm, UUID actorUuid, FarmAction action, boolean trusted) {
		if (isOwner(farm, actorUuid)) {
			return true;
		}
		return trusted && trustedMay(action);
	}

	/** Server-authoritative access check consulting {@link DreamTableConfig} and {@link FarmPreferences}. */
	public static boolean allows(FarmRecord farm, UUID actorUuid, FarmAction action, MinecraftServer server) {
		if (isOwner(farm, actorUuid)) {
			return true;
		}
		boolean trusted = server != null && DreamTableConfig.trustedPlayersEnabled()
				&& FarmPreferences.of(server).isTrusted(farm.ownerUuid(), actorUuid);
		return trusted && trustedMay(action);
	}

	/** Capabilities granted to a player trusted by the farm's owner. */
	public static boolean trustedMay(FarmAction action) {
		return switch (action) {
			case VIEW, FAVORITE, TRACK, ALERTS, REPAIR, CONTROLS -> true;
			case KEEP_LOADED, TAKE_DOWN, FORGET -> false;
		};
	}
}
