package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.block.entity.MaterialLedger;
import net.minecraft.block.Blocks;
import net.minecraft.block.CandleBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.SnowBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MultiUnitAndEntityCostTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void templateTotalsSumMultiUnitSteps() {
		FarmTemplate farm = FarmTemplate.of("multi", List.of(
				FarmStep.block(0, 0, 0, Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.DOUBLE), Items.OAK_SLAB),
				FarmStep.block(1, 0, 0, Blocks.CANDLE.getDefaultState().with(CandleBlock.CANDLES, 4), Items.CANDLE),
				FarmStep.block(2, 0, 0, Blocks.SNOW.getDefaultState().with(SnowBlock.LAYERS, 3), Items.SNOW)));
		assertEquals(List.of(
				new MaterialSpec(Items.OAK_SLAB, 2),
				new MaterialSpec(Items.CANDLE, 4),
				new MaterialSpec(Items.SNOW, 3)), farm.materials());
	}

	@Test
	void ledgerSpendingIsAllOrNothingAndTracksFreeVsPaidUnits() {
		FarmTemplate farm = FarmTemplate.of("slabs", List.of(
				FarmStep.block(0, 0, 0, Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.DOUBLE), Items.OAK_SLAB),
				FarmStep.block(1, 0, 0, Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.DOUBLE), Items.OAK_SLAB),
				FarmStep.block(2, 0, 0, Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.DOUBLE), Items.OAK_SLAB),
				FarmStep.block(3, 0, 0, Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.DOUBLE), Items.OAK_SLAB)));

		// Not enough units for one double slab: nothing is spent.
		MaterialLedger shortLedger = new MaterialLedger();
		shortLedger.accept(farm, new ItemStack(Items.OAK_SLAB, 1), false);
		assertFalse(shortLedger.has(farm, Items.OAK_SLAB, 2));
		assertFalse(shortLedger.consume(farm, Items.OAK_SLAB, 2));
		assertEquals(1, shortLedger.deposited(0));

		// 3 free + 3 paid:
		// 1st consume(2): uses 2 free (covers whole step) -> not paid (false), 1 free + 3 paid left.
		// 2nd consume(2): uses 2 paid (covers whole step) -> paid (true), 1 free + 1 paid left.
		// 3rd consume(2): mix of 1 free + 1 paid -> not paid (false), 0 left.
		MaterialLedger mixed = new MaterialLedger();
		mixed.accept(farm, new ItemStack(Items.OAK_SLAB, 3), true);
		mixed.accept(farm, new ItemStack(Items.OAK_SLAB, 3), false);
		assertFalse(mixed.consume(farm, Items.OAK_SLAB, 2));
		assertTrue(mixed.consume(farm, Items.OAK_SLAB, 2));
		assertFalse(mixed.consume(farm, Items.OAK_SLAB, 2));
		assertEquals(0, mixed.deposited(0));
	}

	@Test
	void unpaidEntitiesAreSkippedInSurvivalButSpawnedInCreativeOrMinecartPairings() {
		FarmStep freeEntity = FarmStep.entity(0, 0, 0, EntityType.ARROW, false);
		FarmStep minecartPairing = FarmStep.minecart(0, 0, 0, EntityType.ZOMBIE);
		FarmStep paidEntity = FarmStep.entity(0, 0, 0, EntityType.ARMOR_STAND, false).withItem(Items.ARMOR_STAND);
		FarmStep block = FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE);

		assertTrue(FarmBuilder.skipUnpaidEntity(freeEntity, false));
		assertFalse(FarmBuilder.skipUnpaidEntity(freeEntity, true));
		assertFalse(FarmBuilder.skipUnpaidEntity(minecartPairing, false));
		assertFalse(FarmBuilder.skipUnpaidEntity(paidEntity, false));
		assertFalse(FarmBuilder.skipUnpaidEntity(block, false));
	}

	@Test
	void refundNeverExceedsStandingWorldUnitsOrPaidStepUnits() {
		FarmStep threeCandles = FarmStep.block(0, 0, 0, Blocks.CANDLE.getDefaultState().with(CandleBlock.CANDLES, 3), Items.CANDLE);
		assertEquals(3, FarmDismantler.refundUnits(threeCandles, Blocks.CANDLE.getDefaultState().with(CandleBlock.CANDLES, 3)));
		assertEquals(1, FarmDismantler.refundUnits(threeCandles, Blocks.CANDLE.getDefaultState().with(CandleBlock.CANDLES, 1)));
		assertEquals(3, FarmDismantler.refundUnits(threeCandles, Blocks.CANDLE.getDefaultState().with(CandleBlock.CANDLES, 4)));

		FarmStep doubleSlab = FarmStep.block(0, 0, 0, Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.DOUBLE), Items.OAK_SLAB);
		assertEquals(1, FarmDismantler.refundUnits(doubleSlab, Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM)));
	}
}
