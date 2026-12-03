package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepairOperationTest {
	private static final UUID OWNER = UUID.fromString("10000000-0000-0000-0000-000000000001");
	private static final UUID OPERATION = UUID.fromString("30000000-0000-0000-0000-000000000003");
	private static final BlockPos TABLE = new BlockPos(4, 64, 8);

	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	private static FarmAreas areas() {
		FarmAreas areas = new FarmAreas();
		FarmSite site = new FarmSite(TABLE, new BlockPos(10, 64, 10), Direction.NORTH);
		areas.recordFinished(OWNER, FarmTemplates.get(FarmOptions.SUGAR_CANE.id()), site, Map.of(), UUID.randomUUID(), "River Works");
		areas.setDirty(false);
		return areas;
	}

	@Test
	void repairLeaseIsAtomicAndRequiresTheMatchingToken() {
		FarmAreas areas = areas();
		//? if <1.21 {
		/*UUID farm = areas.finishedBy(OWNER).get(0).instanceId();
		*///?} else {
		UUID farm = areas.finishedBy(OWNER).getFirst().instanceId();
		//?}

		assertTrue(areas.beginRepair(farm, OWNER, TABLE, OPERATION).isPresent());
		assertTrue(areas.beginRepair(farm, OWNER, TABLE, UUID.randomUUID()).isEmpty());
		assertEquals(FarmOperation.REPAIRING, areas.finished(farm).orElseThrow().operation());
		assertFalse(areas.completeRepair(farm, UUID.randomUUID()));
		assertEquals(FarmOperation.REPAIRING, areas.finished(farm).orElseThrow().operation());
		assertTrue(areas.completeRepair(farm, OPERATION));
		assertEquals(FarmOperation.READY, areas.finished(farm).orElseThrow().operation());
	}

	@Test
	void leaseRoundTripPreservesOwnershipIdentityAndMetadata() {
		FarmAreas areas = areas();
		//? if <1.21 {
		/*FarmAreas.Finished before = areas.finishedBy(OWNER).get(0);
		*///?} else {
		FarmAreas.Finished before = areas.finishedBy(OWNER).getFirst();
		//?}
		areas.beginRepair(before.instanceId(), OWNER, TABLE, OPERATION).orElseThrow();

		//? if <1.21 {
		/*FarmAreas restored = FarmAreas.read(areas.writeNbt(new NbtCompound()), null);
		*///?} else {
		FarmAreas restored = FarmAreas.read(areas.writeNbt(new NbtCompound(), null), null);
		//?}
		FarmAreas.Finished after = restored.finished(before.instanceId()).orElseThrow();

		assertEquals(OWNER, after.ownerUuid());
		assertEquals(before.instanceId(), after.instanceId());
		assertEquals("River Works", after.customName());
		assertEquals(FarmOperation.REPAIRING, after.operation());
		assertEquals(new RepairLease(OPERATION, OWNER, TABLE), after.repairLease());
	}
}
