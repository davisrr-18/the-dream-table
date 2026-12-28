package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.alert.FarmAlertMonitor;
import com.davisr.thedreamtable.farm.alert.FarmAlertType;
import com.davisr.thedreamtable.screen.page.AlertText;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Covers Farm Controls v2: Trading Hall & Wool spots, Smelter layout/refuel, Storage alert threshold, My Builds summary. */
class FarmControlsV2Test {
	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	@Test
	void tradingHallAndWoolFarmHaveExactUnobstructedStallSpots() {
		FarmTemplate trading = FarmTemplates.get("villager_trading_hall");
		assertNotNull(trading);
		List<BlockPos> villagerSpots = FarmMobs.spots(trading, FarmMobs.Mob.TRADING_VILLAGER);
		assertEquals(8, villagerSpots.size());
		assertEquals(8, new java.util.HashSet<>(villagerSpots).size(), "distinct villager stalls");
		assertClearStalls(trading, villagerSpots);
		assertTrue(FarmMobs.Mob.TRADING_VILLAGER.onePerSpot());

		FarmTemplate wool = FarmTemplates.get("wool");
		assertNotNull(wool);
		List<BlockPos> sheepSpots = FarmMobs.spots(wool, FarmMobs.Mob.WOOL_SHEEP);
		assertEquals(6, sheepSpots.size());
		assertEquals(6, new java.util.HashSet<>(sheepSpots).size(), "distinct sheep stalls");
		assertClearStalls(wool, sheepSpots);
		assertTrue(FarmMobs.Mob.WOOL_SHEEP.onePerSpot());
		assertEquals(6, FarmWool.dispensers(wool).size());
		assertTrue(FarmWool.isWoolId("wool"));
		assertFalse(FarmWool.isWoolId("animal"));
		assertNotNull(FarmWool.colorName(DyeColor.BLUE));
	}

	private static void assertClearStalls(FarmTemplate template, List<BlockPos> spots) {
		java.util.Set<BlockPos> occupied = new java.util.HashSet<>();
		for (FarmStep step : template.steps()) {
			if (!step.isEntity()) {
				occupied.add(new BlockPos(step.x(), step.y(), step.z()));
			}
		}
		for (BlockPos spot : spots) {
			assertFalse(occupied.contains(spot), "stall feet blocked at " + spot);
			assertFalse(occupied.contains(spot.up()), "stall head blocked at " + spot.up());
			assertTrue(occupied.contains(spot.down()), "stall floor missing under " + spot);
		}
	}

	@Test
	void smelterFuelFilterRejectsBuildingAndUtilityBlocksAndSplitsAsymmetrically() {
		assertTrue(FarmSmelter.isSolidFuel(null, new ItemStack(Items.COAL)));
		assertTrue(FarmSmelter.isSolidFuel(null, new ItemStack(Items.CHARCOAL)));
		assertTrue(FarmSmelter.isSolidFuel(null, new ItemStack(Items.COAL_BLOCK)));
		assertTrue(FarmSmelter.isSolidFuel(null, new ItemStack(Items.DRIED_KELP_BLOCK)));
		assertTrue(FarmSmelter.isSolidFuel(null, new ItemStack(Items.BLAZE_ROD)));
		assertTrue(FarmSmelter.isSolidFuel(null, new ItemStack(Items.BAMBOO)));
		assertFalse(FarmSmelter.isSolidFuel(null, new ItemStack(Items.CHEST)), "never burn player chests");
		assertFalse(FarmSmelter.isSolidFuel(null, new ItemStack(Items.CRAFTING_TABLE)), "never burn crafting tables");
		assertFalse(FarmSmelter.isSolidFuel(null, new ItemStack(Items.OAK_PLANKS)), "never burn building planks");
		assertFalse(FarmSmelter.isSolidFuel(null, new ItemStack(Items.SCAFFOLDING)), "never burn scaffolding");
		assertFalse(FarmSmelter.isSolidFuel(null, new ItemStack(Items.LAVA_BUCKET)), "never take lava buckets");

		SimpleInventory playerInv = new SimpleInventory(3);
		playerInv.setStack(0, new ItemStack(Items.CHEST, 16));
		playerInv.setStack(1, new ItemStack(Items.COAL, 64));
		SimpleInventory chestA = new SimpleInventory(1);
		chestA.setStack(0, new ItemStack(Items.COAL, 60)); // only 4 room
		SimpleInventory chestB = new SimpleInventory(2); // plenty of room
		int moved = FarmSmelter.transferPlayerFuel(null, playerInv, List.of(chestA, chestB), 64);
		assertEquals(64, moved);
		assertEquals(16, playerInv.getStack(0).getCount(), "chests in hotbar untouched");
		assertTrue(playerInv.getStack(1).isEmpty());
		assertEquals(64, chestA.getStack(0).getCount());
		assertEquals(60, chestB.getStack(0).getCount());

		SimpleInventory picky = new SimpleInventory(2) {
			@Override
			public boolean isValid(int slot, ItemStack stack) {
				return slot == 1;
			}
		};
		assertEquals(10, FarmSmelter.insertInto(picky, new ItemStack(Items.COAL, 10)));
		assertTrue(picky.getStack(0).isEmpty(), "insertInto honors Inventory.isValid");
		assertEquals(10, picky.getStack(1).getCount());
	}

	@Test
	void woolRefillPrioritizesEmptyDispensersFirst() {
		SimpleInventory d0 = new SimpleInventory(9);
		d0.setStack(0, new ItemStack(Items.SHEARS));
		SimpleInventory d1 = new SimpleInventory(9);
		SimpleInventory d2 = new SimpleInventory(9);
		int placed = FarmWool.refillPrioritized(List.of(d0, d1, d2), 2);
		assertEquals(2, placed);
		assertEquals(1, FarmWool.countShears(d0), "already stocked dispenser skipped while empty ones exist");
		assertEquals(1, FarmWool.countShears(d1));
		assertEquals(1, FarmWool.countShears(d2));
	}

	@Test
	void blockMatchStillFarmCoversGrownKelpAndAttachedStems() {
		assertTrue(BlockMatch.stillFarm(net.minecraft.block.Blocks.KELP_PLANT.getDefaultState(), net.minecraft.block.Blocks.KELP.getDefaultState()));
		assertTrue(BlockMatch.stillFarm(net.minecraft.block.Blocks.ATTACHED_PUMPKIN_STEM.getDefaultState(), net.minecraft.block.Blocks.PUMPKIN_STEM.getDefaultState()));
		assertTrue(BlockMatch.stillFarm(net.minecraft.block.Blocks.ATTACHED_MELON_STEM.getDefaultState(), net.minecraft.block.Blocks.MELON_STEM.getDefaultState()));
		assertFalse(BlockMatch.stillFarm(net.minecraft.block.Blocks.ATTACHED_MELON_STEM.getDefaultState(), net.minecraft.block.Blocks.PUMPKIN_STEM.getDefaultState()));
	}

	@Test
	void builtInSmeltersExposeFurnacesFuelInputAndOutputChests() {
		for (String id : List.of("furnace_smelter", "blast_smelter", "smoker_smelter")) {
			FarmTemplate template = FarmTemplates.get(id);
			assertNotNull(template, id);
			assertTrue(FarmSmelter.isSmelter(template), id);
			FarmSmelter.Layout layout = FarmSmelter.layout(template);
			assertEquals(6, layout.furnaces().size(), id);
			assertEquals(2, layout.fuelChests().size(), id);
			assertEquals(2, layout.inputChests().size(), id);
			assertEquals(2, layout.outputChests().size(), id);
		}
		assertFalse(FarmSmelter.isSmelter(FarmTemplates.get("starter_house")));
	}

	@Test
	void smelterInsertIntoRespectsStackSizeAndRemainingCapacity() {
		SimpleInventory chest = new SimpleInventory(2);
		chest.setStack(0, new ItemStack(Items.COAL, 60));
		int moved = FarmSmelter.insertInto(chest, new ItemStack(Items.COAL, 80));
		assertEquals(68, moved);
		assertEquals(64, chest.getStack(0).getCount());
		assertEquals(64, chest.getStack(1).getCount());
		assertEquals(0, FarmSmelter.insertInto(chest, new ItemStack(Items.COAL, 10)));
	}

	@Test
	void storageAlertThresholdPersistsAndSurvivesPruning() {
		UUID player = UUID.randomUUID();
		FarmPreferences prefs = new FarmPreferences();
		assertEquals(100, prefs.storageAlertThreshold(player));
		assertEquals(0, prefs.cycleStorageAlert(player));
		assertEquals(75, prefs.cycleStorageAlert(player));
		assertEquals(85, prefs.cycleStorageAlert(player));
		assertEquals(90, prefs.cycleStorageAlert(player));
		assertEquals(95, prefs.cycleStorageAlert(player));
		assertEquals(100, prefs.cycleStorageAlert(player));

		prefs.setStorageAlertThreshold(player, 82);
		assertEquals(85, prefs.storageAlertThreshold(player));
		assertEquals(0, prefs.prune((p, k) -> false));
		assertEquals(85, prefs.storageAlertThreshold(player));

		//? if <1.21 {
		/*NbtCompound saved = prefs.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound saved = prefs.writeNbt(new NbtCompound(), null);
		//?}
		FarmPreferences reloaded = FarmPreferences.read(saved, null);
		assertEquals(85, reloaded.storageAlertThreshold(player));

		reloaded.setStorageAlertThreshold(player, 100);
		//? if <1.21 {
		/*NbtCompound defaultSaved = reloaded.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound defaultSaved = reloaded.writeNbt(new NbtCompound(), null);
		//?}
		assertFalse(defaultSaved.contains("StorageAlert"), "default threshold is omitted from NBT");
	}

	@Test
	void storageAlertRespectsCustomThresholdAndAlertFormatting() {
		assertFalse(FarmStorage.triggersAlert(FarmStorage.FULL, 100, 0));
		assertTrue(FarmStorage.triggersAlert(FarmStorage.FULL, 100, 100));
		assertFalse(FarmStorage.triggersAlert(FarmStorage.RUNNING, 95, 100));
		assertTrue(FarmStorage.triggersAlert(FarmStorage.RUNNING, 85, 85));
		assertFalse(FarmStorage.triggersAlert(FarmStorage.RUNNING, 84, 85));
		assertFalse(FarmStorage.triggersAlert(FarmStorage.UNLOADED, 95, 75));

		Map<FarmAlertType, Integer> seen = new EnumMap<>(FarmAlertType.class);
		FarmAlertMonitor.observe(seen::put, new FarmAlertMonitor.Observation(true, true, FarmStorage.RUNNING, 86, 85, 0));
		assertEquals(86, seen.get(FarmAlertType.STORAGE_FULL));

		seen.clear();
		FarmAlertMonitor.observe(seen::put, new FarmAlertMonitor.Observation(true, true, FarmStorage.FULL, 100, 0, 0));
		assertEquals(0, seen.get(FarmAlertType.STORAGE_FULL));

		TranslatableTextContent nearFull = (TranslatableTextContent) ((net.minecraft.text.Text) ((TranslatableTextContent) AlertText.line("STORAGE_FULL", 85).getContent()).getArgs()[0]).getContent();
		assertEquals("gui.the_dream_table.alert.storage_near_full", nearFull.getKey());
		TranslatableTextContent full = (TranslatableTextContent) ((net.minecraft.text.Text) ((TranslatableTextContent) AlertText.line("STORAGE_FULL", 100).getContent()).getArgs()[0]).getContent();
		assertEquals("gui.the_dream_table.alert.storage_full", full.getKey());
		TranslatableTextContent legacyFull = (TranslatableTextContent) ((net.minecraft.text.Text) ((TranslatableTextContent) AlertText.line("STORAGE_FULL", 1).getContent()).getArgs()[0]).getContent();
		assertEquals("gui.the_dream_table.alert.storage_full", legacyFull.getKey());
	}

	@Test
	void myBuildsSummaryAndControlsAvailability() {
		FarmLoader.Entry running = new FarmLoader.Entry("k1", "furnace_smelter", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, true, false, FarmStorage.RUNNING, 0, true, 40, 0, null);
		FarmLoader.Entry alerted = new FarmLoader.Entry("k2", "wool", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.RUNNING, 0, true, 88, 1, null);
		FarmLoader.Entry unloaded = new FarmLoader.Entry("k3", "starter_house", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.UNLOADED, -1, true, -1, 0, null);
		FarmLoader.Entry trading = new FarmLoader.Entry("k4", "villager_trading_hall", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.RUNNING, 0, true, 0, 0, null);

		FarmListing.Summary summary = FarmListing.summarize(List.of(running, alerted, unloaded, trading));
		assertEquals(4, summary.total());
		assertEquals(3, summary.running());
		assertEquals(1, summary.loaded());
		assertEquals(1, summary.unloaded());
		assertEquals(1, summary.attention());
		assertTrue(FarmListing.needsAttention(alerted));
		assertFalse(FarmListing.needsAttention(running));
	}
}
