package com.davisr.thedreamtable.farm.alert;

import com.davisr.thedreamtable.farm.FarmAreas;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmPreferences;
import com.davisr.thedreamtable.farm.FarmStorage;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;

import java.util.function.BiConsumer;

/** Translates loaded-world farm health observations into stable alert transitions. */
public final class FarmAlertMonitor {
	private static final int INTERVAL_TICKS = 100;

	public record Observation(boolean loaded, boolean designAvailable, int storageStatus, int storagePercent, int storageThreshold, int missingBlocks) {
		public Observation(boolean loaded, boolean designAvailable, int storageStatus, int missingBlocks) {
			this(loaded, designAvailable, storageStatus,
					storageStatus == FarmStorage.FULL ? 100 : FarmLoader.UNKNOWN,
					FarmPreferences.DEFAULT_STORAGE_ALERT, missingBlocks);
		}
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
		FarmPreferences preferences = FarmPreferences.of(server);
		for (ServerWorld world : server.getWorlds()) {
			FarmAreas areas = FarmAreas.of(world);
			for (FarmAreas.Finished farm : areas.finished()) {
				int threshold = preferences.storageAlertThreshold(farm.ownerUuid());
				observe((type, quantity) -> areas.observeAlert(farm.instanceId(), type, quantity, time), observation(world, farm, threshold));
			}
		}
	}

	private static Observation observation(ServerWorld world, FarmAreas.Finished farm, int threshold) {
		FarmTemplate layout = farm.layout();
		if (layout == null) {
			return new Observation(false, false, FarmStorage.UNLOADED, FarmLoader.UNKNOWN, threshold, FarmLoader.UNKNOWN);
		}
		// The cheap chunk check comes first so a farm nobody has loaded costs no scan of its blocks; nothing here loads a chunk.
		FarmStorage.Reading reading = FarmStorage.read(world, layout, farm.site());
		if (reading.status() == FarmStorage.UNLOADED) {
			return new Observation(false, true, reading.status(), FarmLoader.UNKNOWN, threshold, FarmLoader.UNKNOWN);
		}
		int percent = FarmStorage.percent(reading.contents());
		FarmAreas.Presence presence = FarmAreas.presence(world, layout, farm.site(), farm.swaps());
		return presence.unloaded() ? new Observation(false, true, reading.status(), percent, threshold, FarmLoader.UNKNOWN)
				: new Observation(true, true, reading.status(), percent, threshold, presence.missing());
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
		boolean storageTriggered = FarmStorage.triggersAlert(observation.storageStatus(), observation.storagePercent(), observation.storageThreshold());
		int storageQuantity = !storageTriggered ? 0
				: observation.storageStatus() == FarmStorage.FULL ? 100 : Math.max(1, observation.storagePercent());
		alerts.accept(FarmAlertType.STORAGE_FULL, storageQuantity);
		alerts.accept(FarmAlertType.BLOCKS_MISSING, observation.missingBlocks() == FarmLoader.UNKNOWN ? 0 : observation.missingBlocks());
	}
}
