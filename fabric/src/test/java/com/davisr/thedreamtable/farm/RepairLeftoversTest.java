package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression tests for moved entities during Repair and skipped upper halves of two-block plants. */
class RepairLeftoversTest {
	private static final FarmSite SITE = new FarmSite(new BlockPos(0, 64, 0), new BlockPos(10, 64, 10), Direction.NORTH);

	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void movedEntityInsideGrownFootprintSatisfiesPaidStepOnce() {
		FarmTemplate template = FarmTemplate.of("test:carts", List.of(
				FarmStep.block(0, 0, 0, Blocks.RAIL.getDefaultState(), Items.RAIL),
				FarmStep.entity(0, 0, 0, EntityType.HOPPER_MINECART, false).withItem(Items.HOPPER_MINECART),
				FarmStep.entity(1, 0, 0, EntityType.HOPPER_MINECART, false).withItem(Items.HOPPER_MINECART)
		));
		Box box = SITE.footprint(template).expand(FarmSpawns.ENTITY_SEARCH_MARGIN);
		List<FarmSpawns.PaidEntityStep> steps = FarmSpawns.paidEntitySteps(template, SITE);
		BlockPos pos1 = steps.get(0).pos();
		BlockPos pos2 = steps.get(1).pos();

		// One cart rolled 1.5 blocks outside the footprint, inside the 2.0-block margin: matches step 1, leaves step 2 missing.
		FarmSpawns.EntitySurvey oneMoved = FarmSpawns.surveyEntities(
				steps, box, pos -> true, null,
				List.of(new FarmSpawns.LoadedEntity<>("cart1", EntityType.HOPPER_MINECART,
						new Vec3d(pos1.getX() - 1.5, pos1.getY(), pos1.getZ() + 0.5), null, 0)));
		assertEquals(FarmSpawns.Result.PRESENT, oneMoved.ofStep(1));
		assertEquals(FarmSpawns.Result.FAILED, oneMoved.ofStep(2));

		// Step 2 has a cart at its own spot, step 1 does not: Pass 1 claims pos2 for step 2, so step 1 stays missing.
		FarmSpawns.EntitySurvey ownSpotFirst = FarmSpawns.surveyEntities(
				steps, box, pos -> true, null,
				List.of(new FarmSpawns.LoadedEntity<>("cart2", EntityType.HOPPER_MINECART,
						new Vec3d(pos2.getX() + 0.5, pos2.getY(), pos2.getZ() + 0.5), null, 0)));
		assertEquals(FarmSpawns.Result.FAILED, ownSpotFirst.ofStep(1));
		assertEquals(FarmSpawns.Result.PRESENT, ownSpotFirst.ofStep(2));

		// Cart outside the grown footprint does not count.
		FarmSpawns.EntitySurvey outside = FarmSpawns.surveyEntities(
				steps, box, pos -> true, null,
				List.of(new FarmSpawns.LoadedEntity<>("far", EntityType.HOPPER_MINECART,
						new Vec3d(pos1.getX() - 3.5, pos1.getY(), pos1.getZ() + 0.5), null, 0)));
		assertEquals(FarmSpawns.Result.FAILED, outside.ofStep(1));
		assertEquals(FarmSpawns.Result.FAILED, outside.ofStep(2));
	}

	@Test
	void minecartPairingKeepsMountedRuleWhenMoved() {
		FarmTemplate template = FarmTemplate.of("test:minecart_pair", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				FarmStep.minecart(0, 1, 0, EntityType.ZOMBIE).withItem(Items.MINECART)
		));
		Box box = SITE.footprint(template).expand(FarmSpawns.ENTITY_SEARCH_MARGIN);
		List<FarmSpawns.PaidEntityStep> steps = FarmSpawns.paidEntitySteps(template, SITE);
		BlockPos pos = steps.get(0).pos();
		Vec3d moved = new Vec3d(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);

		// A free zombie without a minecart does not satisfy a minecart pairing step.
		FarmSpawns.EntitySurvey freeZombie = FarmSpawns.surveyEntities(
				steps, box, pos1 -> true, null,
				List.of(new FarmSpawns.LoadedEntity<>("zombie", EntityType.ZOMBIE, moved, null, 0)));
		assertEquals(FarmSpawns.Result.FAILED, freeZombie.ofStep(1));

		// A zombie mounted in a vanilla minecart inside the grown footprint satisfies it.
		FarmSpawns.EntitySurvey intactMoved = FarmSpawns.surveyEntities(
				steps, box, pos1 -> true, null,
				List.of(
						new FarmSpawns.LoadedEntity<>("cart", EntityType.MINECART, moved, null, 0),
						new FarmSpawns.LoadedEntity<>("zombie", EntityType.ZOMBIE, moved, "cart", 1)
				));
		assertEquals(FarmSpawns.Result.PRESENT, intactMoved.ofStep(1));
	}

	@Test
	void unloadedChunkInSearchBoxMeansUnknownWhenMissing() {
		FarmTemplate template = FarmTemplate.of("test:unloaded_box", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				FarmStep.entity(0, 1, 0, EntityType.HOPPER_MINECART, false).withItem(Items.HOPPER_MINECART)
		));
		Box box = SITE.footprint(template).expand(FarmSpawns.ENTITY_SEARCH_MARGIN);
		List<FarmSpawns.PaidEntityStep> steps = FarmSpawns.paidEntitySteps(template, SITE);
		BlockPos pos = steps.get(0).pos();
		BlockPos unloadedSpot = pos.east(2);

		FarmSpawns.EntitySurvey unknown = FarmSpawns.surveyEntities(
				steps, box, p -> true, unloadedSpot, List.of());
		assertEquals(FarmSpawns.Result.UNLOADED, unknown.ofStep(1));
		assertEquals(unloadedSpot, unknown.unloadedSpot());

		// Already present at its own spot does not wait on another unloaded chunk in the box.
		FarmSpawns.EntitySurvey present = FarmSpawns.surveyEntities(
				steps, box, p -> true, unloadedSpot,
				List.of(new FarmSpawns.LoadedEntity<>("cart", EntityType.HOPPER_MINECART,
						new Vec3d(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5), null, 0)));
		assertEquals(FarmSpawns.Result.PRESENT, present.ofStep(1));
	}

	@Test
	void stationaryEntitiesNeverMatchInSecondPass() {
		FarmTemplate template = FarmTemplate.of("test:stationary", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				FarmStep.entity(0, 1, 0, EntityType.ITEM_FRAME, false).withItem(Items.ITEM_FRAME),
				FarmStep.entity(1, 1, 0, EntityType.GLOW_ITEM_FRAME, false).withItem(Items.GLOW_ITEM_FRAME),
				FarmStep.entity(2, 1, 0, EntityType.PAINTING, false).withItem(Items.PAINTING),
				FarmStep.entity(3, 1, 0, EntityType.ARMOR_STAND, false).withItem(Items.ARMOR_STAND)
		));
		Box box = SITE.footprint(template).expand(FarmSpawns.ENTITY_SEARCH_MARGIN);
		List<FarmSpawns.PaidEntityStep> steps = FarmSpawns.paidEntitySteps(template, SITE);
		BlockPos pos1 = steps.get(0).pos();
		Vec3d nearby = new Vec3d(box.minX + 0.5, pos1.getY(), box.minZ + 0.5);

		FarmSpawns.EntitySurvey nearbyOnly = FarmSpawns.surveyEntities(
				steps, box, p -> true, pos1.east(5),
				List.of(
						new FarmSpawns.LoadedEntity<>("frame", EntityType.ITEM_FRAME, nearby, null, 0),
						new FarmSpawns.LoadedEntity<>("glow", EntityType.GLOW_ITEM_FRAME, nearby, null, 0),
						new FarmSpawns.LoadedEntity<>("painting", EntityType.PAINTING, nearby, null, 0),
						new FarmSpawns.LoadedEntity<>("stand", EntityType.ARMOR_STAND, nearby, null, 0)
				));
		assertEquals(FarmSpawns.Result.FAILED, nearbyOnly.ofStep(1));
		assertEquals(FarmSpawns.Result.FAILED, nearbyOnly.ofStep(2));
		assertEquals(FarmSpawns.Result.FAILED, nearbyOnly.ofStep(3));
		assertEquals(FarmSpawns.Result.FAILED, nearbyOnly.ofStep(4));
	}

	@Test
	void upperHalfOfTwoBlockPlantIsNotMissingWhenLowerSpotHoldsAnotherBlock() {
		BlockState lowerRose = Blocks.ROSE_BUSH.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
		BlockState upperRose = Blocks.ROSE_BUSH.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
		FarmTemplate template = FarmTemplate.of("test:rose", List.of(
				FarmStep.block(0, 0, 0, lowerRose, Items.ROSE_BUSH),
				FarmStep.block(0, 1, 0, upperRose, null)
		));
		BlockPos lowerPos = SITE.target(template, template.steps().get(0));
		BlockPos upperPos = SITE.target(template, template.steps().get(1));

		// Lower spot holds stone (Repair keeps it and skips the upper half): 0 missing.
		FarmAreas.Presence keptLower = FarmAreas.presence(
				template, SITE, Map.of(),
				pos -> true, pos -> true,
				pos -> pos.equals(lowerPos) ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState(),
				(pos, step) -> FarmSpawns.Result.FAILED);
		assertEquals(0, keptLower.missing());
		assertFalse(keptLower.unloaded());
		assertTrue(keptLower.needs().isEmpty());

		// Lower spot is air (Repair will place it): upper half still counts as missing.
		FarmAreas.Presence missingLower = FarmAreas.presence(
				template, SITE, Map.of(),
				pos -> true, pos -> true,
				pos -> Blocks.AIR.getDefaultState(),
				(pos, step) -> FarmSpawns.Result.FAILED);
		assertEquals(2, missingLower.missing());
		assertEquals(Map.of(Items.ROSE_BUSH, 1), missingLower.needs());

		// Lower spot has the matching lower half and upper spot is air: upper half counts as missing.
		FarmAreas.Presence missingUpperOnly = FarmAreas.presence(
				template, SITE, Map.of(),
				pos -> true, pos -> true,
				pos -> pos.equals(lowerPos) ? lowerRose : Blocks.AIR.getDefaultState(),
				(pos, step) -> FarmSpawns.Result.FAILED);
		assertEquals(1, missingUpperOnly.missing());
		assertTrue(missingUpperOnly.needs().isEmpty());
	}
}
