package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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
	void feedingIsEvenAndStopsAtTheRoomLeft() {
		assertEquals(4, FarmMobs.feedable(8, 5, 100));
		assertEquals(2, FarmMobs.feedable(8, 8, 1));
		assertEquals(0, FarmMobs.feedable(8, 8, 0));
		assertEquals(8, FarmMobs.feedable(8, 8, Integer.MAX_VALUE));
	}

	@Test
	void farmsWithoutMobsSellNone() {
		assertTrue(FarmMobs.of("sugarcane").isEmpty());
		assertEquals(3, FarmMobs.of("animal").size());
	}

	@Test
	void onlyAnimalAndChickenFarmMobsCanBeFedWithTheirFood() {
		assertEquals(2, FarmMobs.FOOD_PER_ANIMAL);
		assertEquals(Items.WHEAT, FarmMobs.Mob.COW.food());
		assertEquals(Items.WHEAT, FarmMobs.Mob.SHEEP.food());
		assertEquals(Items.CARROT, FarmMobs.Mob.PIG.food());
		assertEquals(Items.WHEAT_SEEDS, FarmMobs.Mob.CHICKEN.food());
		assertTrue(FarmMobs.Mob.COW.canFeed());
		assertTrue(FarmMobs.Mob.SHEEP.canFeed());
		assertTrue(FarmMobs.Mob.PIG.canFeed());
		assertTrue(FarmMobs.Mob.CHICKEN.canFeed());
		assertNull(FarmMobs.Mob.VILLAGER.food());
		assertNull(FarmMobs.Mob.ZOMBIE.food());
		assertNull(FarmMobs.Mob.BEE.food());
		assertFalse(FarmMobs.Mob.VILLAGER.canFeed());
		assertFalse(FarmMobs.Mob.ZOMBIE.canFeed());
		assertFalse(FarmMobs.Mob.BEE.canFeed());
	}
}
