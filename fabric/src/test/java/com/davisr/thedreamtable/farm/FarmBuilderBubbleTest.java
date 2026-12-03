package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.property.Properties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmBuilderBubbleTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void waterSourceAboveSoulSandOrMagmaSchedulesVanillaDelayTick() {
		BlockState water = Blocks.WATER.getDefaultState();
		BlockState flowing = water.with(Properties.LEVEL_15, 3);
		assertEquals(20, FarmBuilder.BUBBLE_TICK_DELAY);
		assertTrue(FarmBuilder.needsBubbleTick(water, Blocks.SOUL_SAND.getDefaultState()));
		assertTrue(FarmBuilder.needsBubbleTick(water, Blocks.MAGMA_BLOCK.getDefaultState()));
		assertFalse(FarmBuilder.needsBubbleTick(water, Blocks.STONE.getDefaultState()));
		assertFalse(FarmBuilder.needsBubbleTick(flowing, Blocks.SOUL_SAND.getDefaultState()));
		assertFalse(FarmBuilder.needsBubbleTick(Blocks.STONE.getDefaultState(), Blocks.SOUL_SAND.getDefaultState()));
	}
}
