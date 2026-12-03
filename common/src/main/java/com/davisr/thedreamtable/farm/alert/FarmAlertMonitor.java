package com.davisr.thedreamtable.farm.alert;

import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmStorage;
import com.davisr.thedreamtable.farm.FarmAreas;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;

import java.util.function.BiConsumer;

/** Translates loaded-world farm health observations into stable alert transitions. */
public final class FarmAlertMonitor {
	private static final int INTERVAL_TICKS = 100;
	public record Observation(boolean loaded, boolean designAvailable, int storageStatus, int missingBlocks) {
	}

	private FarmAlertMonitor() {
	}

	/** Polls existing chunks only; alerts never cause a farm or its storage to load. */
	public static void register() {
		Platform.serverEvents().onTickEnd(server -> {
			if (server.getTicks() % INTERVAL_TICKS == 0) {
				tick(server);
			}
		});
	}

	static void tick(MinecraftServer server) {
		long time = System.currentTimeMillis();
		for (ServerWorld world : server.getWorlds()) {
			FarmAreas areas = FarmAreas.of(world);
			for (FarmAreas.Finished farm : areas.finished()) {
				observe((type, quantity) -> areas.observeAlert(farm.instanceId(), type, quantity, time), observation(world, farm));
			}
		}
	}

	private static Observation observation(ServerWorld world, FarmAreas.Finished farm) {
		FarmTemplate layout = farm.layout();
		if (layout == null) {
			return new Observation(false, false, FarmStorage.UNLOADED, FarmLoader.UNKNOWN);
		}
		// The cheap chunk check comes first so a farm nobody has loaded costs no scan of its blocks; nothing here loads a chunk.
		int storage = FarmStorage.status(world, layout, farm.site());
		if (storage == FarmStorage.UNLOADED) {
			return new Observation(false, true, storage, FarmLoader.UNKNOWN);
		}
		FarmAreas.Presence presence = FarmAreas.presence(world, layout, farm.site(), farm.swaps());
		return presence.unloaded() ? new Observation(false, true, storage, FarmLoader.UNKNOWN)
				: new Observation(true, true, storage, presence.missing());
	}

	/** Never resolves a world-derived problem while its chunks are unavailable: an unloaded farm changes nothing. */
	public static void observe(BiConsumer<FarmAlertType, Integer> alerts, Observation observation) {
		if (!observation.designAvailable()) {
			alerts.accept(FarmAlertType.DESIGN_UNAVAILABLE, 1);
			return;
		}
		alerts.accept(FarmAlertType.DESIGN_UNAVAILABLE, 0);
		if (!observation.loaded()) {
			return;
		}
		alerts.accept(FarmAlertType.STORAGE_FULL, observation.storageStatus() == FarmStorage.FULL ? 1 : 0);
		alerts.accept(FarmAlertType.BLOCKS_MISSING, observation.missingBlocks() == FarmLoader.UNKNOWN ? 0 : observation.missingBlocks());
	}
}
