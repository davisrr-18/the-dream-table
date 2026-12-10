package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The places the sold mobs spawn at are found in the bundled designs themselves. */
class FarmMobsTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	private static List<BlockPos> spots(FarmMobs.Mob mob) {
		return FarmMobs.spots(FarmTemplates.get(mob.farmId()), mob);
	}

	@Test
	void theIronFarmHasItsEightBedPodsAndFourZombiePlaces() {
		assertEquals(8, spots(FarmMobs.Mob.VILLAGER).size());
		assertEquals(4, spots(FarmMobs.Mob.ZOMBIE).size());
	}

	@Test
	void everySoldMobHasAPlaceThatIsNotInsideABlock() {
		for (FarmMobs.Mob mob : FarmMobs.Mob.values()) {
			List<BlockPos> spots = spots(mob);
			assertTrue(!spots.isEmpty(), mob.name());
			if (mob == FarmMobs.Mob.BEE) {
				continue;
			}
			FarmTemplate farm = FarmTemplates.get(mob.farmId());
			for (BlockPos spot : spots) {
				assertTrue(farm.steps().stream().noneMatch(step -> !step.isEntity() && step.x() == spot.getX() && step.y() == spot.getY() && step.z() == spot.getZ()),
						mob + " at " + spot.toShortString());
			}
		}
	}

	@Test
	void farmsWithoutMobsSellNone() {
		assertTrue(FarmMobs.of("sugarcane").isEmpty());
		assertEquals(3, FarmMobs.of("animal").size());
	}
}
