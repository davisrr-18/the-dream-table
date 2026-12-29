package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.GameSetup;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.CustomPayload;
*///?} else {
import net.minecraft.network.packet.CustomPayload;
//?}
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The payload ids are the wire protocol: renaming one breaks every client and server that has the other side's version. */
class PayloadIdsTest {
	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	@Test
	void payloadIdsAreFrozen() {
		List<CustomPayload.Id<?>> ids = List.of(
				PlaceFarmPayload.ID,
				QueueFarmPayload.ID,
				CaptureAreaPayload.ID,
				ManageSchematicPayload.ID,
				CheckPlacementPayload.ID,
				PlacementResultPayload.ID,
				SessionSyncPayload.ID,
				RequestSessionPayload.ID,
				FarmAreasPayload.ID,
				FarmAreasPayload.WatchAreasPayload.ID,
				FarmActionResultPayload.ID,
				FarmAlertsPayload.ID,
				FarmAlertsPayload.Request.ID,
				FarmAlertAckPayload.ID,
				FarmPreferencePayload.ID,
				FarmCarePayload.ID,
				AddFarmMobsPayload.ID,
				FeedFarmMobsPayload.ID,
				SetFarmAnimalPayload.ID,
				SmelterRefuelPayload.ID,
				WoolFarmActionPayload.ID,
				ApplySwapsPayload.ID,
				CoopStatePayload.ID,
				CoopStatePayload.Request.ID,
				CoopTrustPayload.ID,
				CoopDeliverPayload.ID,
				LoadedFarmsPayload.ID,
				LoadedFarmsPayload.Request.ID,
				ServerSchematicsPayload.ID,
				ServerSchematicsPayload.Request.ID,
				ServerSchematicsPayload.Farm.ID,
				FarmDetailsPayload.ID,
				FarmDetailsPayload.Request.ID,
				TrackedFarmPayload.ID,
				TableNoticePayload.ID);
		Set<String> actual = ids.stream().map(id -> id.id().toString()).collect(Collectors.toCollection(TreeSet::new));

		assertEquals(ids.size(), actual.size(), "payload ids must be unique");
		assertEquals(new TreeSet<>(Set.of(
				"the_dream_table:capture_area",
				"the_dream_table:check_placement",
				"the_dream_table:coop_deliver",
				"the_dream_table:coop_state",
				"the_dream_table:coop_state_request",
				"the_dream_table:coop_trust",
				"the_dream_table:farm_action_result",
				"the_dream_table:farm_alert_ack",
				"the_dream_table:farm_alerts",
				"the_dream_table:farm_alerts_request",
				"the_dream_table:farm_areas",
				"the_dream_table:add_farm_mobs",
				"the_dream_table:apply_swaps",
				"the_dream_table:farm_care",
				"the_dream_table:farm_details",
				"the_dream_table:farm_details_request",
				"the_dream_table:farm_preference",
				"the_dream_table:feed_farm_mobs",
				"the_dream_table:loaded_farms",
				"the_dream_table:loaded_farms_request",
				"the_dream_table:manage_schematic",
				"the_dream_table:place_farm",
				"the_dream_table:placement_result",
				"the_dream_table:queue_farm",
				"the_dream_table:request_session",
				"the_dream_table:schematic_farm",
				"the_dream_table:schematic_request",
				"the_dream_table:server_schematics",
				"the_dream_table:session_sync",
				"the_dream_table:set_farm_animal",
				"the_dream_table:smelter_refuel",
				"the_dream_table:table_notice",
				"the_dream_table:tracked_farm",
				"the_dream_table:watch_areas",
				"the_dream_table:wool_farm_action")), actual);
	}
}
