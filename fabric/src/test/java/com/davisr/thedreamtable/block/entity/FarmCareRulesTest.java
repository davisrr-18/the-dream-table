package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.FarmAreas;
import com.davisr.thedreamtable.farm.FarmSite;
import com.davisr.thedreamtable.farm.FarmStep;
import com.davisr.thedreamtable.farm.FarmTemplate;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression tests for FarmCare chunk readiness, neighbour-farm exclusion and chicken flock counting. */
class FarmCareRulesTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void chunksLoadedRequiresEveryChunkTouchedByTheCountingBox() {
		// Box spans x in [13, 19), z in [13, 19), touching chunks (0,0), (1,0), (0,1), (1,1).
		Box box = new Box(13, 64, 13, 19, 70, 19);
		assertTrue(FarmCare.chunksLoaded(box, (cx, cz) -> true));
		assertFalse(FarmCare.chunksLoaded(box, (cx, cz) -> !(cx == 1 && cz == 0)));
		assertFalse(FarmCare.chunksLoaded(box, (cx, cz) -> !(cx == 0 && cz == 1)));
		assertFalse(FarmCare.chunksLoaded(box, (cx, cz) -> !(cx == 1 && cz == 1)));
		// Exact chunk boundary [0, 16) touches only chunk (0, 0), not (1, 0).
		Box exact = new Box(0, 64, 0, 16, 70, 16);
		assertTrue(FarmCare.chunksLoaded(exact, (cx, cz) -> cx == 0 && cz == 0));
	}

	@Test
	void inOtherFinishedExcludesNeighbourFarmsButNotSelfOrOpenMargin() {
		FarmTemplate boxTemplate = FarmTemplate.of("animal", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				FarmStep.block(3, 3, 3, Blocks.STONE.getDefaultState(), Items.STONE)));
		FarmAreas areas = new FarmAreas();
		UUID player = UUID.randomUUID();
		UUID farmA = UUID.randomUUID();
		UUID farmB = UUID.randomUUID();
		FarmSite siteA = new FarmSite(BlockPos.ORIGIN, new BlockPos(0, 64, 0), Direction.NORTH);
		FarmSite siteB = new FarmSite(BlockPos.ORIGIN, new BlockPos(4, 64, 0), Direction.NORTH);
		areas.recordFinished(player, boxTemplate, siteA, Map.of(), farmA, null);
		areas.recordFinished(player, boxTemplate, siteB, Map.of(), farmB, null);
		// A non-finished BUILD claim is not a finished farm.
		areas.claim(FarmAreas.Key.build(new BlockPos(0, 64, 10), player), new Box(0, 64, 10, 4, 68, 14));

		Box boxA = siteA.footprint(boxTemplate);
		Box boxB = siteB.footprint(boxTemplate);
		BlockPos insideA = new BlockPos((int) boxA.minX, (int) boxA.minY, (int) boxA.minZ);
		BlockPos insideB = new BlockPos((int) boxB.minX, (int) boxB.minY, (int) boxB.minZ);
		BlockPos outsideBoth = new BlockPos((int) boxA.minX - 1, (int) boxA.minY, (int) boxA.minZ);
		BlockPos insideBuild = new BlockPos(1, 65, 11);

		assertTrue(areas.inOtherFinished(insideB, farmA));
		assertFalse(areas.inOtherFinished(insideA, farmA));
		assertFalse(areas.inOtherFinished(outsideBoth, farmA));
		assertFalse(areas.inOtherFinished(insideBuild, farmA));
	}

	@Test
	void flockSizeCountsLivingAndBabiesOnTheWay() {
		assertEquals(10, FarmCare.flockSize(10, 0));
		assertEquals(11, FarmCare.flockSize(10, 2));
		assertEquals(11, FarmCare.flockSize(10, 3));
		assertEquals(16, FarmCare.flockSize(14, 4));
	}
}
