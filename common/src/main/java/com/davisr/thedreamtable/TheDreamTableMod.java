package com.davisr.thedreamtable;

//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
*///?}
import com.davisr.thedreamtable.network.TableNoticePayload;
import com.davisr.thedreamtable.block.entity.MaterialDelivery;
import com.davisr.thedreamtable.block.entity.TableBreakGuard;
import com.davisr.thedreamtable.command.DreamTableCommands;
import com.davisr.thedreamtable.farm.FarmAreas;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmPreferences;
import com.davisr.thedreamtable.farm.FarmProductionMonitor;
import com.davisr.thedreamtable.farm.FarmProtection;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.PendingRefunds;
import com.davisr.thedreamtable.farm.alert.FarmAlertMonitor;
import com.davisr.thedreamtable.network.CheckPlacementPayload;
import com.davisr.thedreamtable.network.CoopDeliverPayload;
import com.davisr.thedreamtable.network.CoopStatePayload;
import com.davisr.thedreamtable.network.CoopTrustPayload;
import com.davisr.thedreamtable.network.FarmAreasPayload;
import com.davisr.thedreamtable.network.FarmActionResultPayload;
import com.davisr.thedreamtable.network.FarmAlertAckPayload;
import com.davisr.thedreamtable.network.FarmAlertsPayload;
import com.davisr.thedreamtable.network.AddFarmMobsPayload;
import com.davisr.thedreamtable.network.ApplySwapsPayload;
import com.davisr.thedreamtable.network.FeedFarmMobsPayload;
import com.davisr.thedreamtable.network.SetFarmAnimalPayload;
import com.davisr.thedreamtable.network.SmelterRefuelPayload;
import com.davisr.thedreamtable.network.WoolFarmActionPayload;
import com.davisr.thedreamtable.network.FarmCarePayload;
import com.davisr.thedreamtable.network.FarmDetailsPayload;
import com.davisr.thedreamtable.network.FarmPreferencePayload;
import com.davisr.thedreamtable.network.LoadedFarmsPayload;
import com.davisr.thedreamtable.network.ManageSchematicPayload;
import com.davisr.thedreamtable.network.PlaceFarmPayload;
import com.davisr.thedreamtable.network.CaptureAreaPayload;
import com.davisr.thedreamtable.network.QueueFarmPayload;
import com.davisr.thedreamtable.network.PlacementResultPayload;
import com.davisr.thedreamtable.network.RequestSessionPayload;
import com.davisr.thedreamtable.network.ServerSchematicsPayload;
import com.davisr.thedreamtable.network.TrackedFarmPayload;
import com.davisr.thedreamtable.network.SessionSyncPayload;
import com.davisr.thedreamtable.registry.ModBlockEntities;
import com.davisr.thedreamtable.registry.ModBlocks;
import com.davisr.thedreamtable.registry.ModItems;
import com.davisr.thedreamtable.registry.ModScreenHandlers;
//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.registry.ModTicketTypes;
*///?}
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.util.WorldSavePath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The loader-neutral setup, run by the loader's entrypoint right after it installs the platform. */
public final class TheDreamTableMod {
	public static final String MOD_ID = "the_dream_table";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private TheDreamTableMod() {
	}

	public static void init() {
		ModBlocks.register();
		ModBlockEntities.register();
		ModItems.register();
		ModScreenHandlers.register();
		//? if <1.21.11 {
		//?} else {
		/*ModTicketTypes.register();
		*///?}
		FarmTemplates.load();
		DreamTableConfig.load();
		Platform.serverEvents().onServerStarted(server -> {
			server.getWorlds().forEach(FarmAreas::of);
			FarmLoader.of(server).migrateLegacyKeys(server);
		});
		Platform.serverEvents().onServerStarting(server -> {
			DreamTableConfig.load();
			FarmTemplates.reloadImports(server.getSavePath(WorldSavePath.ROOT));
		});
		Platform.serverEvents().onServerStopped(server -> FarmTemplates.clearSaved());
		//? if <1.21.11 {
		//?} else {
		/*Platform.serverEvents().onTickEnd(server -> DreamTableBlockEntity.settleReplaced());
		Platform.serverEvents().onServerStopped(server -> DreamTableBlockEntity.forgetReplaced());
		*///?}
		MaterialDelivery.register();
		PlaceFarmPayload.register();
		QueueFarmPayload.register();
		CaptureAreaPayload.register();
		ManageSchematicPayload.register();
		CheckPlacementPayload.register();
		PlacementResultPayload.register();
		SessionSyncPayload.register();
		RequestSessionPayload.register();
		FarmAreasPayload.register();
		FarmActionResultPayload.register();
		FarmAlertsPayload.register();
		FarmAlertAckPayload.register();
		FarmPreferencePayload.register();
		FarmCarePayload.register();
		AddFarmMobsPayload.register();
		FeedFarmMobsPayload.register();
		SetFarmAnimalPayload.register();
		SmelterRefuelPayload.register();
		WoolFarmActionPayload.register();
		ApplySwapsPayload.register();
		CoopStatePayload.register();
		CoopTrustPayload.register();
		CoopDeliverPayload.register();
		TrackedFarmPayload.register();
		FarmLoader.register();
		FarmPreferences.register();
		FarmProtection.register();
		PendingRefunds.register();
		DreamTableCommands.register();
		FarmTemplates.onImportsChanged(ServerSchematicsPayload::sendToOpenTables);
		TableBreakGuard.register();
		FarmAlertMonitor.register();
		FarmProductionMonitor.register();
		LoadedFarmsPayload.register();
		ServerSchematicsPayload.register();
		FarmDetailsPayload.register();
		TableNoticePayload.register();
		LOGGER.info("The Dream Table loaded");
	}
}
