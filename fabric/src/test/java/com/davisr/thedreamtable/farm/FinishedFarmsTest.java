package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.Nbts;
*///?}
import com.davisr.thedreamtable.farm.alert.FarmAlertType;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
//? if <1.21.11 {
import net.minecraft.nbt.NbtElement;
//?} else {
//?}
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A player's finished farms survive saving, loading, and updates that change the farm they were built from. */
class FinishedFarmsTest {
	private static final UUID PLAYER = UUID.nameUUIDFromBytes("OfflinePlayer:Davi".getBytes());
	private static final FarmSite SITE = new FarmSite(new BlockPos(0, 64, 0), new BlockPos(10, 64, 10), Direction.NORTH);

	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	private static NbtCompound saved(FarmTemplate template) {
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, template, SITE, Map.of());
		//? if <1.21 {
		/*return areas.writeNbt(new NbtCompound());
		*///?} else {
		return areas.writeNbt(new NbtCompound(), null);
		//?}
	}

	@Test
	void aFinishedFarmKeepsItsDesignThroughASave() {
		FarmTemplate cane = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		List<FarmAreas.Finished> farms = FarmAreas.read(saved(cane), null).finishedBy(PLAYER);
		assertEquals(1, farms.size());
		FarmAreas.Finished farm = farms.get(0);
		assertEquals(FarmOptions.SUGAR_CANE.id(), farm.farmId());
		assertNotNull(farm.layout());
		assertEquals(cane.signature(), farm.layout().signature());
		assertEquals(cane.steps().size(), farm.layout().steps().size());
		assertEquals(cane.steps(), farm.layout().steps());
		assertEquals(cane.signature(), FarmTemplates.get(farm.layout().id()).signature());
		assertEquals(PLAYER, farm.ownerUuid());
	}

	@Test
	void instanceIdentitySurvivesARoundTrip() {
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, FarmTemplates.get(FarmOptions.SUGAR_CANE.id()), SITE, Map.of());
		//? if <1.21 {
		/*UUID before = areas.finishedBy(PLAYER).get(0).instanceId();
		*///?} else {
		UUID before = areas.finishedBy(PLAYER).getFirst().instanceId();
		//?}

		//? if <1.21 {
		/*FarmAreas restored = FarmAreas.read(areas.writeNbt(new NbtCompound()), null);
		*///?} else {
		FarmAreas restored = FarmAreas.read(areas.writeNbt(new NbtCompound(), null), null);
		//?}

		//? if <1.21 {
		/*assertEquals(before, restored.finishedBy(PLAYER).get(0).instanceId());
		*///?} else {
		assertEquals(before, restored.finishedBy(PLAYER).getFirst().instanceId());
		//?}
	}

	@Test
	void repairCanRestoreTheSameIdentityAndOwner() {
		FarmTemplate template = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		UUID instanceId = UUID.randomUUID();
		FarmAreas areas = new FarmAreas();

		areas.recordFinished(PLAYER, template, SITE, Map.of(), instanceId, "River Works");
		//? if <1.21 {
		/*FarmAreas restored = FarmAreas.read(areas.writeNbt(new NbtCompound()), null);
		FarmAreas.Finished farm = restored.finishedBy(PLAYER).get(0);
		*///?} else {
		FarmAreas restored = FarmAreas.read(areas.writeNbt(new NbtCompound(), null), null);
		FarmAreas.Finished farm = restored.finishedBy(PLAYER).getFirst();
		//?}

		assertEquals(instanceId, farm.instanceId());
		assertEquals("River Works", farm.customName());
		//? if <1.21 {
		/*FarmRecord record = FarmDirectory.record(new FarmKey(new net.minecraft.util.Identifier("minecraft", "overworld"), instanceId), farm);
		*///?} else {
		FarmRecord record = FarmDirectory.record(new FarmKey(net.minecraft.util.Identifier.of("minecraft", "overworld"), instanceId), farm);
		//?}
		assertTrue(FarmAccess.allows(record, PLAYER, FarmAction.REPAIR));
	}

	@Test
	void legacyFarmGetsAnInstanceIdentityAndMarksTheMigrationDirty() {
		NbtCompound nbt = saved(FarmTemplates.get(FarmOptions.BAMBOO.id()));
		//? if <1.21.11 {
		NbtCompound area = nbt.getList("Areas", 10).getCompound(0);
		//?} else {
		/*NbtCompound area = nbt.getListOrEmpty("Areas").getCompoundOrEmpty(0);
		*///?}
		area.remove("InstanceId");

		FarmAreas restored = FarmAreas.read(nbt, null);

		//? if <1.21 {
		/*assertNotNull(restored.finishedBy(PLAYER).get(0).instanceId());
		*///?} else {
		assertNotNull(restored.finishedBy(PLAYER).getFirst().instanceId());
		//?}
		assertTrue(restored.isDirty());
		//? if <1.21 {
		/*NbtCompound migrated = restored.writeNbt(new NbtCompound()).getList("Areas", 10).getCompound(0);
		assertTrue(migrated.containsUuid("InstanceId"));
		assertEquals(area.getLong("Table"), migrated.getLong("Table"));
		assertEquals(area.getLong("Spot"), migrated.getLong("Spot"));
		assertEquals(area.getUuid("Player"), migrated.getUuid("Player"));
		assertEquals(area.getString("Farm"), migrated.getString("Farm"));
		*///?} elif 1.21.1 {
		NbtCompound migrated = restored.writeNbt(new NbtCompound(), null).getList("Areas", 10).getCompound(0);
		assertTrue(migrated.containsUuid("InstanceId"));
		assertEquals(area.getLong("Table"), migrated.getLong("Table"));
		assertEquals(area.getLong("Spot"), migrated.getLong("Spot"));
		assertEquals(area.getUuid("Player"), migrated.getUuid("Player"));
		assertEquals(area.getString("Farm"), migrated.getString("Farm"));
		//?} else {
		/*NbtCompound migrated = restored.writeNbt(new NbtCompound(), null).getListOrEmpty("Areas").getCompoundOrEmpty(0);
		assertTrue(Nbts.containsUuid(migrated, "InstanceId"));
		assertEquals(area.getLong("Table", 0L), migrated.getLong("Table", 0L));
		assertEquals(area.getLong("Spot", 0L), migrated.getLong("Spot", 0L));
		assertEquals(Nbts.getUuid(area, "Player"), Nbts.getUuid(migrated, "Player"));
		assertEquals(area.getString("Farm", ""), migrated.getString("Farm", ""));
		*///?}
	}

	@Test
	void unsavedLegacyMigrationProducesTheSameIdentityOnTheNextLoad() {
		NbtCompound nbt = saved(FarmTemplates.get(FarmOptions.BAMBOO.id()));
		//? if <1.21.11 {
		nbt.getList("Areas", 10).getCompound(0).remove("InstanceId");
		//?} else {
		/*nbt.getListOrEmpty("Areas").getCompoundOrEmpty(0).remove("InstanceId");
		*///?}

		//? if <1.21 {
		/*UUID first = FarmAreas.read(nbt, null).finishedBy(PLAYER).get(0).instanceId();
		UUID second = FarmAreas.read(nbt, null).finishedBy(PLAYER).get(0).instanceId();
		*///?} else {
		UUID first = FarmAreas.read(nbt, null).finishedBy(PLAYER).getFirst().instanceId();
		UUID second = FarmAreas.read(nbt, null).finishedBy(PLAYER).getFirst().instanceId();
		//?}

		assertEquals(first, second);
	}

	@Test
	void oneCorruptFinishedRecordIsSkippedWithoutLosingTheOthers() {
		FarmTemplate template = FarmTemplates.get(FarmOptions.CROP.id());
		FarmAreas areas = new FarmAreas();
		FarmSite otherSite = new FarmSite(SITE.table(), new BlockPos(30, 64, 30), Direction.NORTH);
		areas.recordFinished(PLAYER, template, SITE, Map.of());
		areas.recordFinished(PLAYER, template, otherSite, Map.of());
		//? if <1.21 {
		/*NbtCompound nbt = areas.writeNbt(new NbtCompound());
		NbtCompound layout = nbt.getList("Areas", 10).getCompound(0).getCompound("Layout");
		*///?} elif 1.21.1 {
		NbtCompound nbt = areas.writeNbt(new NbtCompound(), null);
		NbtCompound layout = nbt.getList("Areas", 10).getCompound(0).getCompound("Layout");
		//?} else {
		/*NbtCompound nbt = areas.writeNbt(new NbtCompound(), null);
		NbtCompound layout = nbt.getListOrEmpty("Areas").getCompoundOrEmpty(0).getCompoundOrEmpty("Layout");
		*///?}
		layout.putIntArray("State", new int[0]);

		FarmAreas restored = FarmAreas.read(nbt, null);

		assertEquals(1, restored.finishedBy(PLAYER).size());
		assertTrue(restored.isDirty());
	}

	@Test
	void duplicateManipulatedInstanceIdentityIsRepairedWithoutDroppingEitherFarm() {
		FarmTemplate template = FarmTemplates.get(FarmOptions.CROP.id());
		FarmAreas areas = new FarmAreas();
		FarmSite otherSite = new FarmSite(SITE.table(), new BlockPos(30, 64, 30), Direction.NORTH);
		areas.recordFinished(PLAYER, template, SITE, Map.of());
		areas.recordFinished(PLAYER, template, otherSite, Map.of());
		//? if <1.21 {
		/*NbtCompound nbt = areas.writeNbt(new NbtCompound());
		NbtList list = nbt.getList("Areas", 10);
		list.getCompound(1).putUuid("InstanceId", list.getCompound(0).getUuid("InstanceId"));
		*///?} elif 1.21.1 {
		NbtCompound nbt = areas.writeNbt(new NbtCompound(), null);
		NbtList list = nbt.getList("Areas", 10);
		list.getCompound(1).putUuid("InstanceId", list.getCompound(0).getUuid("InstanceId"));
		//?} else {
		/*NbtCompound nbt = areas.writeNbt(new NbtCompound(), null);
		NbtList list = nbt.getListOrEmpty("Areas");
		Nbts.putUuid(list.getCompoundOrEmpty(1), "InstanceId", Nbts.getUuid(list.getCompoundOrEmpty(0), "InstanceId"));
		*///?}

		FarmAreas restored = FarmAreas.read(nbt, null);
		List<FarmAreas.Finished> farms = restored.finishedBy(PLAYER);

		assertEquals(2, farms.size());
		assertNotEquals(farms.get(0).instanceId(), farms.get(1).instanceId());
		assertTrue(restored.isDirty());
	}

	@Test
	void rebuildingAtTheSameSiteNeverInheritsTheRemovedFarmsIdentity() {
		FarmTemplate template = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, template, SITE, Map.of());
		//? if <1.21 {
		/*FarmAreas.Finished first = areas.finishedBy(PLAYER).get(0);
		*///?} else {
		FarmAreas.Finished first = areas.finishedBy(PLAYER).getFirst();
		//?}
		areas.release(first.key());

		areas.recordFinished(PLAYER, template, SITE, Map.of());

		//? if <1.21 {
		/*assertNotEquals(first.instanceId(), areas.finishedBy(PLAYER).get(0).instanceId());
		*///?} else {
		assertNotEquals(first.instanceId(), areas.finishedBy(PLAYER).getFirst().instanceId());
		//?}
	}

	@Test
	void aFarmIsFoundByItsInstanceIdAcrossTheChangesToItsRecords() {
		FarmTemplate cane = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		FarmSite otherSite = new FarmSite(new BlockPos(0, 64, 0), new BlockPos(60, 64, 60), Direction.NORTH);
		FarmAreas areas = new FarmAreas();
		assertTrue(areas.finished(UUID.randomUUID()).isEmpty());
		areas.recordFinished(PLAYER, cane, SITE, Map.of());
		//? if <1.21 {
		/*UUID first = areas.finishedBy(PLAYER).get(0).instanceId();
		*///?} else {
		UUID first = areas.finishedBy(PLAYER).getFirst().instanceId();
		//?}
		assertEquals(first, areas.finished(first).orElseThrow().instanceId());
		areas.recordFinished(PLAYER, cane, otherSite, Map.of(), UUID.randomUUID(), "Second");
		UUID second = areas.finishedBy(PLAYER).stream().map(FarmAreas.Finished::instanceId).filter(id -> !id.equals(first)).findFirst().orElseThrow();
		assertEquals(second, areas.finished(second).orElseThrow().instanceId());
		assertTrue(areas.hasFinished(first));

		assertEquals("Second", areas.finished(second).orElseThrow().customName());
		assertNull(areas.finished(first).orElseThrow().customName());

		areas.release(areas.finished(first).orElseThrow().key());
		assertTrue(areas.finished(first).isEmpty());
		assertFalse(areas.hasFinished(first));
		assertTrue(areas.alerts(first).isEmpty());
		assertEquals(second, areas.finished(second).orElseThrow().instanceId());

		//? if <1.21 {
		/*FarmAreas restored = FarmAreas.read(areas.writeNbt(new NbtCompound()), null);
		*///?} else {
		FarmAreas restored = FarmAreas.read(areas.writeNbt(new NbtCompound(), null), null);
		//?}
		assertEquals("Second", restored.finished(second).orElseThrow().customName());
		assertTrue(restored.finished(first).isEmpty());
	}

	@Test
	void savingTwiceWritesTheSameLayoutEvenIfTheFirstSaveWasChanged() {
		FarmTemplate cane = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, cane, SITE, Map.of());
		//? if <1.21 {
		/*NbtCompound first = areas.writeNbt(new NbtCompound());
		first.getList("Areas", NbtElement.COMPOUND_TYPE).getCompound(0).getCompound("Layout").putIntArray("State", new int[0]);
		NbtCompound second = areas.writeNbt(new NbtCompound());
		assertEquals(cane.steps(), FarmAreas.read(second, null).finishedBy(PLAYER).get(0).layout().steps());
		*///?} elif 1.21.1 {
		NbtCompound first = areas.writeNbt(new NbtCompound(), null);
		first.getList("Areas", NbtElement.COMPOUND_TYPE).getCompound(0).getCompound("Layout").putIntArray("State", new int[0]);
		NbtCompound second = areas.writeNbt(new NbtCompound(), null);
		assertEquals(cane.steps(), FarmAreas.read(second, null).finishedBy(PLAYER).getFirst().layout().steps());
		//?} else {
		/*NbtCompound first = areas.writeNbt(new NbtCompound(), null);
		first.getListOrEmpty("Areas").getCompoundOrEmpty(0).getCompoundOrEmpty("Layout").putIntArray("State", new int[0]);
		NbtCompound second = areas.writeNbt(new NbtCompound(), null);
		assertEquals(cane.steps(), FarmAreas.read(second, null).finishedBy(PLAYER).getFirst().layout().steps());
		*///?}
	}

	@Test
	void finishedFarmKeepsItsAlertStateThroughASave() {
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, FarmTemplates.get(FarmOptions.SUGAR_CANE.id()), SITE, Map.of());
		//? if <1.21 {
		/*UUID instanceId = areas.finishedBy(PLAYER).get(0).instanceId();
		*///?} else {
		UUID instanceId = areas.finishedBy(PLAYER).getFirst().instanceId();
		//?}
		areas.observeAlert(instanceId, FarmAlertType.BLOCKS_MISSING, 4, 120L);

		//? if <1.21 {
		/*FarmAreas restored = FarmAreas.read(areas.writeNbt(new NbtCompound()), null);
		*///?} else {
		FarmAreas restored = FarmAreas.read(areas.writeNbt(new NbtCompound(), null), null);
		//?}

		assertEquals(4, restored.alerts(instanceId).orElseThrow().active(FarmAlertType.BLOCKS_MISSING).orElseThrow().quantity());
	}

	@Test
	void repairingFarmIsNotForgottenByAConcurrentConflictWhenItsPresenceIsLow() {
		FarmTemplate template = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		UUID instanceId = UUID.randomUUID();
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, template, SITE, Map.of(), instanceId, "River Works");
		//? if <1.21 {
		/*NbtCompound saved = areas.writeNbt(new NbtCompound());
		NbtCompound item = saved.getList("Areas", NbtElement.COMPOUND_TYPE).getCompound(0);
		*///?} elif 1.21.1 {
		NbtCompound saved = areas.writeNbt(new NbtCompound(), null);
		NbtCompound item = saved.getList("Areas", NbtElement.COMPOUND_TYPE).getCompound(0);
		//?} else {
		/*NbtCompound saved = areas.writeNbt(new NbtCompound(), null);
		NbtCompound item = saved.getListOrEmpty("Areas").getCompoundOrEmpty(0);
		*///?}
		item.remove("Layout");
		item.putLong("FarmSignature", Long.MIN_VALUE);
		FarmAreas restored = FarmAreas.read(saved, null);
		FarmAreas.Finished before = restored.finished(instanceId).orElseThrow();
		UUID operationId = UUID.randomUUID();
		restored.beginRepair(instanceId, PLAYER, SITE.table(), operationId).orElseThrow();

		FarmAreas.Key concurrentBuild = FarmAreas.Key.build(new BlockPos(200, 64, 200), UUID.randomUUID());
		assertEquals(FarmAreas.Conflict.FINISHED, restored.conflict(null, concurrentBuild, before.box()));
		assertTrue(restored.completeRepair(instanceId, operationId));
		FarmAreas.Finished after = restored.finished(instanceId).orElseThrow();
		assertEquals(before.instanceId(), after.instanceId());
		assertEquals(before.customName(), after.customName());
	}

	@Test
	void observingAChangedAlertMarksFinishedFarmStateDirty() {
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, FarmTemplates.get(FarmOptions.SUGAR_CANE.id()), SITE, Map.of());
		//? if <1.21 {
		/*UUID instanceId = areas.finishedBy(PLAYER).get(0).instanceId();
		*///?} else {
		UUID instanceId = areas.finishedBy(PLAYER).getFirst().instanceId();
		//?}
		areas.setDirty(false);

		areas.observeAlert(instanceId, FarmAlertType.STORAGE_FULL, 1, 120L);

		assertTrue(areas.isDirty());
	}

	@Test
	void farmsSavedBeforeDesignsWereKeptAdoptTheMatchingDesign() {
		NbtCompound nbt = saved(FarmTemplates.get(FarmOptions.BAMBOO.id()));
		//? if <1.21.11 {
		nbt.getList("Areas", 10).getCompound(0).remove("Layout");
		//?} else {
		/*nbt.getListOrEmpty("Areas").getCompoundOrEmpty(0).remove("Layout");
		*///?}
		FarmAreas.Finished farm = FarmAreas.read(nbt, null).finishedBy(PLAYER).get(0);
		assertNotNull(farm.layout());
		assertEquals(FarmTemplates.get(FarmOptions.BAMBOO.id()).signature(), farm.layout().signature());
	}

	@Test
	void aFarmWhoseOldDesignIsGoneIsStillListed() {
		NbtCompound nbt = saved(FarmTemplates.get(FarmOptions.CROP.id()));
		//? if <1.21.11 {
		NbtCompound area = nbt.getList("Areas", 10).getCompound(0);
		//?} else {
		/*NbtCompound area = nbt.getListOrEmpty("Areas").getCompoundOrEmpty(0);
		*///?}
		area.remove("Layout");
		area.putLong("FarmSignature", 12345L);
		List<FarmAreas.Finished> farms = FarmAreas.read(nbt, null).finishedBy(PLAYER);
		assertEquals(1, farms.size());
		assertNull(farms.get(0).layout());
	}

	@Test
	void otherPlayersDontSeeTheFarm() {
		NbtCompound nbt = saved(FarmTemplates.get(FarmOptions.SUGAR_CANE.id()));
		//? if <1.21.11 {
		NbtList areas = nbt.getList("Areas", 10);
		//?} else {
		/*NbtList areas = nbt.getListOrEmpty("Areas");
		*///?}
		assertEquals(1, areas.size());
		assertEquals(0, FarmAreas.read(nbt, null).finishedBy(UUID.randomUUID()).size());
	}

	@Test
	void finishedFarmsWithTheSameShapeKeepTheirOwnBlockData() {
		NbtCompound firstData = new NbtCompound();
		firstData.putString("Lock", "first");
		NbtCompound secondData = new NbtCompound();
		secondData.putString("Lock", "second");
		FarmTemplate first = FarmTemplate.of("test:filtered_hopper", List.of(
				FarmStep.block(0, 0, 0, Blocks.HOPPER.getDefaultState(), Items.HOPPER, firstData)));
		FarmTemplate second = FarmTemplate.of("test:filtered_hopper", List.of(
				FarmStep.block(0, 0, 0, Blocks.HOPPER.getDefaultState(), Items.HOPPER, secondData)));
		assertEquals(first.signature(), second.signature());

		FarmAreas areas = new FarmAreas();
		FarmSite otherSite = new FarmSite(SITE.table(), new BlockPos(30, 64, 30), Direction.NORTH);
		areas.recordFinished(PLAYER, first, SITE, Map.of());
		areas.recordFinished(PLAYER, second, otherSite, Map.of());
		//? if <1.21 {
		/*List<FarmAreas.Finished> farms = FarmAreas.read(areas.writeNbt(new NbtCompound()), null).finishedBy(PLAYER);
		*///?} else {
		List<FarmAreas.Finished> farms = FarmAreas.read(areas.writeNbt(new NbtCompound(), null), null).finishedBy(PLAYER);
		//?}

		assertEquals(2, farms.size());
		FarmAreas.Finished firstFarm = farms.stream().filter(farm -> farm.where().equals(SITE.anchor())).findFirst().orElseThrow();
		FarmAreas.Finished secondFarm = farms.stream().filter(farm -> farm.where().equals(otherSite.anchor())).findFirst().orElseThrow();
		assertNotEquals(firstFarm.layout().id(), secondFarm.layout().id());
		//? if <1.21.11 {
		assertEquals("first", FarmTemplates.get(firstFarm.layout().id()).steps().get(0).blockNbt().getString("Lock"));
		assertEquals("second", FarmTemplates.get(secondFarm.layout().id()).steps().get(0).blockNbt().getString("Lock"));
		//?} else {
		/*assertEquals("first", FarmTemplates.get(firstFarm.layout().id()).steps().get(0).blockNbt().getString("Lock", ""));
		assertEquals("second", FarmTemplates.get(secondFarm.layout().id()).steps().get(0).blockNbt().getString("Lock", ""));
		*///?}
	}

	@Test
	void placedAndPaidStepsSurviveASaveAndLegacyRecordsHaveEveryStepSet() {
		FarmTemplate cane = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		BitSet placed = new BitSet();
		placed.set(1);
		placed.set(3);
		BitSet paid = new BitSet();
		paid.set(3);
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, cane, SITE, Map.of(), UUID.randomUUID(), null, placed, paid);
		//? if <1.21 {
		/*NbtCompound nbt = areas.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound nbt = areas.writeNbt(new NbtCompound(), null);
		//?}

		//? if <1.21 {
		/*FarmAreas.Finished farm = FarmAreas.read(nbt, null).finishedBy(PLAYER).get(0);
		*///?} else {
		FarmAreas.Finished farm = FarmAreas.read(nbt, null).finishedBy(PLAYER).getFirst();
		//?}
		assertEquals(placed, farm.placed());
		assertEquals(paid, farm.paid());

		//? if <1.21.11 {
		NbtCompound item = nbt.getList("Areas", NbtElement.COMPOUND_TYPE).getCompound(0);
		//?} else {
		/*NbtCompound item = nbt.getListOrEmpty("Areas").getCompoundOrEmpty(0);
		*///?}
		item.remove("PlacedSteps");
		item.remove("PaidSteps");
		//? if <1.21 {
		/*FarmAreas.Finished legacy = FarmAreas.read(nbt, null).finishedBy(PLAYER).get(0);
		*///?} else {
		FarmAreas.Finished legacy = FarmAreas.read(nbt, null).finishedBy(PLAYER).getFirst();
		//?}
		BitSet every = new BitSet();
		every.set(0, cane.steps().size());
		assertEquals(every, legacy.placed());
		assertEquals(every, legacy.paid());
	}

	@Test
	void aRepairAddsItsPlacementsAndTheirPaymentToTheRecord() {
		FarmTemplate cane = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		UUID instanceId = UUID.randomUUID();
		BitSet placed = new BitSet();
		placed.set(0);
		placed.set(1);
		BitSet paid = new BitSet();
		paid.set(0);
		paid.set(1);
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, cane, SITE, Map.of(), instanceId, null, placed, paid);
		UUID operationId = UUID.randomUUID();
		areas.beginRepair(instanceId, PLAYER, SITE.table(), operationId).orElseThrow();
		BitSet repaired = new BitSet();
		repaired.set(1);
		repaired.set(2);
		BitSet repairPaid = new BitSet();
		repairPaid.set(2);

		assertTrue(areas.completeRepair(instanceId, operationId,repaired, repairPaid));

		FarmAreas.Finished after = areas.finished(instanceId).orElseThrow();
		BitSet expectedPlaced = new BitSet();
		expectedPlaced.set(0, 3);
		BitSet expectedPaid = new BitSet();
		expectedPaid.set(0);
		expectedPaid.set(2);
		assertEquals(expectedPlaced, after.placed());
		assertEquals(expectedPaid, after.paid());
		assertFalse(areas.completeRepair(instanceId, operationId,repaired, repairPaid));
	}

	@Test
	void anUnreadableRecordIsKeptUnchangedThroughASaveSoALaterVersionCanReadIt() {
		FarmTemplate template = FarmTemplates.get(FarmOptions.CROP.id());
		FarmAreas areas = new FarmAreas();
		FarmSite otherSite = new FarmSite(SITE.table(), new BlockPos(30, 64, 30), Direction.NORTH);
		areas.recordFinished(PLAYER, template, SITE, Map.of());
		areas.recordFinished(PLAYER, template, otherSite, Map.of());
		//? if <1.21 {
		/*NbtCompound nbt = areas.writeNbt(new NbtCompound());
		NbtCompound broken = nbt.getList("Areas", 10).getCompound(0);
		broken.getCompound("Layout").putIntArray("State", new int[0]);
		*///?} elif 1.21.1 {
		NbtCompound nbt = areas.writeNbt(new NbtCompound(), null);
		NbtCompound broken = nbt.getList("Areas", 10).getCompound(0);
		broken.getCompound("Layout").putIntArray("State", new int[0]);
		//?} else {
		/*NbtCompound nbt = areas.writeNbt(new NbtCompound(), null);
		NbtCompound broken = nbt.getListOrEmpty("Areas").getCompoundOrEmpty(0);
		broken.getCompoundOrEmpty("Layout").putIntArray("State", new int[0]);
		*///?}
		NbtCompound original = broken.copy();

		FarmAreas restored = FarmAreas.read(nbt, null);
		assertEquals(1, restored.finishedBy(PLAYER).size());
		assertEquals(1, restored.unreadableCount());

		//? if <1.21 {
		/*NbtList resaved = restored.writeNbt(new NbtCompound()).getList("Areas", NbtElement.COMPOUND_TYPE);
		*///?} elif 1.21.1 {
		NbtList resaved = restored.writeNbt(new NbtCompound(), null).getList("Areas", NbtElement.COMPOUND_TYPE);
		//?} else {
		/*NbtList resaved = restored.writeNbt(new NbtCompound(), null).getListOrEmpty("Areas");
		*///?}
		assertEquals(2, resaved.size());
		assertTrue(resaved.stream().anyMatch(original::equals), "the unreadable record was written back as it was saved");

		// The record survives any number of load and save cycles, still untouched.
		//? if <1.21 {
		/*FarmAreas again = FarmAreas.read(restored.writeNbt(new NbtCompound()), null);
		*///?} else {
		FarmAreas again = FarmAreas.read(restored.writeNbt(new NbtCompound(), null), null);
		//?}
		assertEquals(1, again.unreadableCount());
		//? if <1.21 {
		/*assertTrue(again.writeNbt(new NbtCompound()).getList("Areas", NbtElement.COMPOUND_TYPE).stream().anyMatch(original::equals));
		*///?} elif 1.21.1 {
		assertTrue(again.writeNbt(new NbtCompound(), null).getList("Areas", NbtElement.COMPOUND_TYPE).stream().anyMatch(original::equals));
		//?} else {
		/*assertTrue(again.writeNbt(new NbtCompound(), null).getListOrEmpty("Areas").stream().anyMatch(original::equals));
		*///?}
	}

	@Test
	void aRecordWithoutABoxOrPlayerIsAlsoKeptNotDeleted() {
		NbtCompound nbt = saved(FarmTemplates.get(FarmOptions.CROP.id()));
		NbtCompound junk = new NbtCompound();
		junk.putString("Kind", "FINISHED");
		//? if <1.21.11 {
		nbt.getList("Areas", NbtElement.COMPOUND_TYPE).add(junk.copy());
		//?} else {
		/*nbt.getListOrEmpty("Areas").add(junk.copy());
		*///?}

		FarmAreas restored = FarmAreas.read(nbt, null);

		assertEquals(1, restored.finishedBy(PLAYER).size());
		assertEquals(1, restored.unreadableCount());
		//? if <1.21 {
		/*assertTrue(restored.writeNbt(new NbtCompound()).getList("Areas", NbtElement.COMPOUND_TYPE).stream().anyMatch(junk::equals));
		*///?} elif 1.21.1 {
		assertTrue(restored.writeNbt(new NbtCompound(), null).getList("Areas", NbtElement.COMPOUND_TYPE).stream().anyMatch(junk::equals));
		//?} else {
		/*assertTrue(restored.writeNbt(new NbtCompound(), null).getListOrEmpty("Areas").stream().anyMatch(junk::equals));
		*///?}
	}

	@Test
	void aRepairWhoseLeaseWasReconciledAwayStillMergesItsPlacements() {
		FarmTemplate cane = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		UUID instanceId = UUID.randomUUID();
		BitSet placed = new BitSet();
		placed.set(0);
		BitSet paid = new BitSet();
		paid.set(0);
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, cane, SITE, Map.of(), instanceId, null, placed, paid);
		UUID operationId = UUID.randomUUID();
		areas.beginRepair(instanceId, PLAYER, SITE.table(), operationId).orElseThrow();
		areas.failRepair(instanceId, operationId);
		BitSet repaired = new BitSet();
		repaired.set(1);
		repaired.set(2);
		BitSet repairPaid = new BitSet();
		repairPaid.set(2);

		assertFalse(areas.completeRepair(instanceId, operationId,repaired, repairPaid));
		assertEquals(placed, areas.finished(instanceId).orElseThrow().placed(), "the lease-bound path changes nothing");

		areas.mergePlacement(instanceId,repaired, repairPaid);

		BitSet expectedPlaced = new BitSet();
		expectedPlaced.set(0, 3);
		BitSet expectedPaid = new BitSet();
		expectedPaid.set(0);
		expectedPaid.set(2);
		assertEquals(expectedPlaced, areas.finished(instanceId).orElseThrow().placed());
		assertEquals(expectedPaid, areas.finished(instanceId).orElseThrow().paid());
		areas.mergePlacement(UUID.randomUUID(),repaired, repairPaid);
	}

	@Test
	void restoredAlertStateReplacesWhatReleasingTheRecordDropped() {
		FarmTemplate cane = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		UUID instanceId = UUID.randomUUID();
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, cane, SITE, Map.of(), instanceId, null);
		areas.observeAlert(instanceId, FarmAlertType.BLOCKS_MISSING, 4, 120L);
		NbtCompound snapshot = areas.alerts(instanceId).orElseThrow().write(new NbtCompound());

		areas.release(FarmAreas.Key.finished(PLAYER, SITE));
		areas.recordFinished(PLAYER, cane, SITE, Map.of(), instanceId, null);
		assertTrue(areas.alerts(instanceId).orElseThrow().active().isEmpty());
		areas.restoreAlerts(instanceId, com.davisr.thedreamtable.farm.alert.FarmAlerts.read(snapshot));

		assertEquals(4, areas.alerts(instanceId).orElseThrow().active(FarmAlertType.BLOCKS_MISSING).orElseThrow().quantity());
	}

	@Test
	void aPlacementPreviewSkipsAForgottenFinishedFarmWithoutRemovingItsRecord() {
		NbtCompound nbt = saved(FarmTemplates.get(FarmOptions.CROP.id()));
		//? if <1.21.11 {
		NbtCompound area = nbt.getList("Areas", 10).getCompound(0);
		//?} else {
		/*NbtCompound area = nbt.getListOrEmpty("Areas").getCompoundOrEmpty(0);
		*///?}
		area.remove("Layout");
		area.putLong("FarmSignature", 12345L);
		FarmAreas restored = FarmAreas.read(nbt, null);
		//? if <1.21 {
		/*FarmAreas.Finished farm = restored.finishedBy(PLAYER).get(0);
		*///?} else {
		FarmAreas.Finished farm = restored.finishedBy(PLAYER).getFirst();
		//?}
		restored.setDirty(false);
		FarmAreas.Key asker = FarmAreas.Key.build(new BlockPos(200, 64, 200), UUID.randomUUID());

		assertEquals(FarmAreas.Conflict.NONE, restored.conflict(null, asker, farm.box(), null, false));

		assertTrue(restored.finished(farm.instanceId()).isPresent());
		assertEquals(1, restored.finishedBy(PLAYER).size());
		assertFalse(restored.isDirty());
	}

	@Test
	void aBuildStartedOnAForgottenFinishedFarmReplacesItsRecord() {
		NbtCompound nbt = saved(FarmTemplates.get(FarmOptions.CROP.id()));
		//? if <1.21.11 {
		NbtCompound area = nbt.getList("Areas", 10).getCompound(0);
		//?} else {
		/*NbtCompound area = nbt.getListOrEmpty("Areas").getCompoundOrEmpty(0);
		*///?}
		area.remove("Layout");
		area.putLong("FarmSignature", 12345L);
		FarmAreas restored = FarmAreas.read(nbt, null);
		//? if <1.21 {
		/*FarmAreas.Finished old = restored.finishedBy(PLAYER).get(0);
		*///?} else {
		FarmAreas.Finished old = restored.finishedBy(PLAYER).getFirst();
		//?}
		FarmAreas.Key asker = FarmAreas.Key.build(new BlockPos(200, 64, 200), UUID.randomUUID());

		assertEquals(FarmAreas.Conflict.NONE, restored.conflict(null, asker, old.box(), null, true));
		assertTrue(restored.finishedBy(PLAYER).isEmpty());

		restored.recordFinished(PLAYER, FarmTemplates.get(FarmOptions.CROP.id()), SITE, Map.of());
		//? if <1.21 {
		/*FarmAreas.Finished replacement = restored.finishedBy(PLAYER).get(0);
		*///?} else {
		FarmAreas.Finished replacement = restored.finishedBy(PLAYER).getFirst();
		//?}
		assertNotEquals(old.instanceId(), replacement.instanceId());
	}

	@Test
	void faceChargedMarkerPersistsAcrossSaveLoadAndMixedRepair() {
		FarmTemplate cane = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		UUID instanceId = UUID.randomUUID();
		BitSet placed = new BitSet();
		placed.set(0, 3);
		BitSet paid = new BitSet();
		paid.set(0);
		paid.set(1);

		// Old record without FaceChargedSteps: faceCharged stays empty after save/load.
		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, cane, SITE, Map.of(), instanceId, null, placed, paid);
		//? if <1.21 {
		/*NbtCompound oldNbt = areas.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound oldNbt = areas.writeNbt(new NbtCompound(), null);
		//?}
		FarmAreas reloadedOld = FarmAreas.read(oldNbt, null);
		assertTrue(reloadedOld.finished(instanceId).orElseThrow().faceCharged().isEmpty());

		// Mixed repair: step 0 stays old (faceCharged=false), step 1 is re-placed and paid per face, step 2 is placed free.
		BitSet repaired = new BitSet();
		repaired.set(1);
		repaired.set(2);
		BitSet repairPaid = new BitSet();
		repairPaid.set(1);
		BitSet repairFaceCharged = new BitSet();
		repairFaceCharged.set(1);
		reloadedOld.mergePlacement(instanceId, repaired, repairPaid, repairFaceCharged);

		//? if <1.21 {
		/*NbtCompound mixedNbt = reloadedOld.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound mixedNbt = reloadedOld.writeNbt(new NbtCompound(), null);
		//?}
		FarmAreas reloadedMixed = FarmAreas.read(mixedNbt, null);
		FarmAreas.Finished finished = reloadedMixed.finished(instanceId).orElseThrow();
		assertFalse(finished.faceCharged().get(0));
		assertTrue(finished.faceCharged().get(1));
		assertFalse(finished.faceCharged().get(2));
	}

	@Test
	void animalChoiceSavesLoadsIgnoresUnknownAndSurvivesRepairAndTakeDownIdentity() {
		FarmTemplate animal = FarmTemplates.get(FarmOptions.ANIMAL.id());
		FarmTemplate cane = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
		UUID animalId = UUID.randomUUID();
		UUID caneId = UUID.randomUUID();
		FarmSite otherSite = new FarmSite(new BlockPos(50, 64, 50), new BlockPos(60, 64, 60), Direction.NORTH);

		FarmAreas areas = new FarmAreas();
		areas.recordFinished(PLAYER, animal, SITE, Map.of(), animalId, null);
		areas.recordFinished(PLAYER, cane, otherSite, Map.of(), caneId, null);
		assertNull(areas.finished(animalId).orElseThrow().animal());

		// Old record without Animal loads with null animal.
		//? if <1.21 {
		/*NbtCompound oldNbt = areas.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound oldNbt = areas.writeNbt(new NbtCompound(), null);
		//?}
		assertNull(FarmAreas.read(oldNbt, null).finished(animalId).orElseThrow().animal());

		// Non-animal farm or non-animal mob is refused.
		assertFalse(areas.setAnimal(caneId, FarmMobs.Mob.COW));
		assertFalse(areas.setAnimal(animalId, FarmMobs.Mob.VILLAGER));
		assertTrue(areas.setAnimal(animalId, FarmMobs.Mob.SHEEP));
		assertEquals(FarmMobs.Mob.SHEEP, areas.finished(animalId).orElseThrow().animal());

		// Survives Repair (mergePlacement) and save/load.
		BitSet repaired = new BitSet();
		repaired.set(0);
		areas.mergePlacement(animalId, repaired, repaired, new BitSet());
		//? if <1.21 {
		/*NbtCompound savedNbt = areas.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound savedNbt = areas.writeNbt(new NbtCompound(), null);
		//?}
		assertEquals(FarmMobs.Mob.SHEEP, FarmAreas.read(savedNbt, null).finished(animalId).orElseThrow().animal());

		// Unknown saved Animal string is ignored.
		NbtList list = com.davisr.thedreamtable.Nbts.list(savedNbt, "Areas", NbtCompound.class);
		for (int index = 0; index < list.size(); index++) {
			NbtCompound entry = com.davisr.thedreamtable.Nbts.getCompound(list, index);
			if ("animal".equals(com.davisr.thedreamtable.Nbts.getString(entry, "Farm"))) {
				entry.putString("Animal", "mooshroom");
			}
		}
		assertNull(FarmAreas.read(savedNbt, null).finished(animalId).orElseThrow().animal());

		// Survives FarmDismantler.Identity save/load.
		FarmDismantler job = new FarmDismantler(PLAYER, animal, SITE, Map.of(), new BitSet(), new BitSet(),
				SITE.table(), new FarmDismantler.Identity(animalId, PLAYER, "Woolly", FarmMobs.Mob.SHEEP, null, null));
		NbtCompound jobNbt = new NbtCompound();
		job.write(jobNbt);
		assertEquals("sheep", com.davisr.thedreamtable.Nbts.getString(jobNbt, "Animal"));
		FarmDismantler restoredJob = FarmDismantler.read(jobNbt);
		assertNotNull(restoredJob);
		NbtCompound jobNbt2 = new NbtCompound();
		restoredJob.write(jobNbt2);
		assertEquals("sheep", com.davisr.thedreamtable.Nbts.getString(jobNbt2, "Animal"));
	}
}
