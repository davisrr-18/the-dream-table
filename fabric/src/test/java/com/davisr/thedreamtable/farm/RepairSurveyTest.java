package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How a repair sees each farm spot: still the farm's, missing, which it fills, or changed by the player, which it keeps. */
class RepairSurveyTest {
	private static final BlockState HOPPER = Blocks.HOPPER.getDefaultState();

	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void theFarmsOwnBlockIsFarm() {
		assertEquals(FarmAreas.Spot.FARM, FarmAreas.spot(HOPPER, HOPPER));
	}

	@Test
	void whatTheGameTurnsBlocksIntoIsStillFarm() {
		assertEquals(FarmAreas.Spot.FARM, FarmAreas.spot(Blocks.DIRT.getDefaultState(), Blocks.FARMLAND.getDefaultState()));
		assertEquals(FarmAreas.Spot.FARM, FarmAreas.spot(Blocks.BAMBOO.getDefaultState(), Blocks.BAMBOO_SAPLING.getDefaultState()));
	}

	@Test
	void emptyOrReplaceableSpotsAreMissing() {
		assertEquals(FarmAreas.Spot.MISSING, FarmAreas.spot(Blocks.AIR.getDefaultState(), HOPPER));
		//? if <1.21 {
		/*assertEquals(FarmAreas.Spot.MISSING, FarmAreas.spot(Blocks.GRASS.getDefaultState(), HOPPER));
		*///?} else {
		assertEquals(FarmAreas.Spot.MISSING, FarmAreas.spot(Blocks.SHORT_GRASS.getDefaultState(), HOPPER));
		//?}
		assertEquals(FarmAreas.Spot.MISSING, FarmAreas.spot(Fluids.FLOWING_WATER.getFlowing(3, false).getBlockState(), HOPPER));
	}

	@Test
	void anotherSolidBlockIsChanged() {
		assertEquals(FarmAreas.Spot.CHANGED, FarmAreas.spot(Blocks.STONE.getDefaultState(), HOPPER));
		assertEquals(FarmAreas.Spot.CHANGED, FarmAreas.spot(Blocks.CHEST.getDefaultState(), HOPPER));
	}

	@Test
	void presenceListsMissingPaidEntitiesOnceAndSkipsPresentUnpaidOrLegacyFree() {
		FarmTemplate template = FarmTemplate.of("test:entities", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				FarmStep.block(1, 0, 0, Blocks.WATER_CAULDRON.getDefaultState(), null),
				FarmStep.entity(0, 1, 0, EntityType.ARMOR_STAND, false).withItem(Items.ARMOR_STAND),
				FarmStep.entity(0, 1, 0, EntityType.ARMOR_STAND, false).withItem(Items.ARMOR_STAND),
				FarmStep.entity(1, 1, 0, EntityType.ITEM_FRAME, false).withItem(Items.ITEM_FRAME),
				FarmStep.entity(2, 1, 0, EntityType.ARROW, false),
				FarmStep.minecart(3, 1, 0, EntityType.ZOMBIE).withItem(Items.MINECART)
		));
		FarmSite site = new FarmSite(new BlockPos(0, 64, 0), new BlockPos(10, 64, 10), Direction.NORTH);
		BlockPos armorPos = site.target(template, template.steps().get(2));
		BlockPos framePos = site.target(template, template.steps().get(4));

		FarmAreas.Presence missing = FarmAreas.presence(
				template, site, Map.of(),
				pos -> true,
				pos -> true,
				pos -> Blocks.STONE.getDefaultState(),
				(pos, step) -> {
					if (pos.equals(framePos)) {
						return FarmSpawns.Result.PRESENT;
					}
					if (step.minecart()) {
						return FarmSpawns.Result.BLOCKED;
					}
					return FarmSpawns.Result.FAILED;
				});
		assertEquals(100, missing.percent());
		assertEquals(0, missing.missing());
		assertEquals(0, missing.changed());
		assertFalse(missing.unloaded());
		assertEquals(Map.of(Items.ARMOR_STAND, 1), missing.needs());

		FarmAreas.Presence present = FarmAreas.presence(
				template, site, Map.of(),
				pos -> true,
				pos -> true,
				pos -> Blocks.STONE.getDefaultState(),
				(pos, step) -> pos.equals(armorPos) || pos.equals(framePos)
						? FarmSpawns.Result.PRESENT
						: FarmSpawns.Result.BLOCKED);
		assertEquals(0, present.missing());
		assertEquals(Map.of(), present.needs());

		FarmAreas.Presence unloadedEntityChunk = FarmAreas.presence(
				template, site, Map.of(),
				pos -> true,
				pos -> false,
				pos -> Blocks.STONE.getDefaultState(),
				(pos, step) -> FarmSpawns.Result.FAILED);
		assertTrue(unloadedEntityChunk.unloaded());
		assertEquals(Map.of(), unloadedEntityChunk.needs());
	}
}
