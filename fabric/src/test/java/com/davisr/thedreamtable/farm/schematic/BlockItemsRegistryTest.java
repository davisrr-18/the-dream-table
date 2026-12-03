package com.davisr.thedreamtable.farm.schematic;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.capture.CaptureBox;
import com.davisr.thedreamtable.farm.capture.CaptureScan;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CandleBlock;
import net.minecraft.block.CandleCakeBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FlowerPotBlock;
import net.minecraft.block.SeaPickleBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.SnowBlock;
import net.minecraft.block.TurtleEggBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.block.enums.SlabType;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BlockItemsRegistryTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void everyNullItemBlockIsExpected() {
		// Blocks whose default state has no item of its own and is either skipped, technical, or normalized at import/capture.
		Set<Block> expectedNull = Set.of(
				Blocks.AIR, Blocks.VOID_AIR, Blocks.CAVE_AIR,
				Blocks.PISTON_HEAD, Blocks.MOVING_PISTON, Blocks.BUBBLE_COLUMN, Blocks.FROSTED_ICE,
				Blocks.FIRE, Blocks.SOUL_FIRE,
				Blocks.NETHER_PORTAL, Blocks.END_PORTAL, Blocks.END_GATEWAY);
		List<String> unexpected = new ArrayList<>();
		for (Block block : Registries.BLOCK) {
			if (BlockItems.itemFor(block.getDefaultState()) != null) {
				continue;
			}
			if (expectedNull.contains(block)) {
				continue;
			}
			if (block instanceof FlowerPotBlock && block != Blocks.FLOWER_POT) {
				continue;
			}
			if (block instanceof CandleCakeBlock) {
				continue;
			}
			unexpected.add(Registries.BLOCK.getId(block).toString());
		}
		assertEquals(List.of(), unexpected, "blocks whose default state returned null unexpectedly");
	}

	@Test
	void secondHalvesOfDoorsAndBedsAreFree() {
		assertNull(BlockItems.itemFor(Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.HALF, DoubleBlockHalf.UPPER)));
		assertNull(BlockItems.itemFor(Blocks.RED_BED.getDefaultState().with(BedBlock.PART, BedPart.HEAD)));
		assertEquals(Items.SEAGRASS, BlockItems.itemFor(Blocks.TALL_SEAGRASS.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)));
		assertNull(BlockItems.itemFor(Blocks.TALL_SEAGRASS.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)));
		assertNull(BlockItems.itemFor(Blocks.TALL_GRASS.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)));
		assertEquals(Items.TALL_GRASS, BlockItems.itemFor(Blocks.TALL_GRASS.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)));
		assertNull(BlockItems.itemFor(Blocks.SUNFLOWER.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)));
		assertEquals(Items.SUNFLOWER, BlockItems.itemFor(Blocks.SUNFLOWER.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)));
		assertNull(BlockItems.itemFor(Blocks.LARGE_FERN.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)));
		assertNull(BlockItems.itemFor(Blocks.PITCHER_PLANT.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)));
		assertNull(BlockItems.itemFor(Blocks.SMALL_DRIPLEAF.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)));
		assertEquals(Items.SMALL_DRIPLEAF, BlockItems.itemFor(Blocks.SMALL_DRIPLEAF.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)));
	}

	@Test
	void plantBodiesAndAttachedStemsChargeTheirItem() {
		assertEquals(Items.PUMPKIN_SEEDS, BlockItems.itemFor(Blocks.ATTACHED_PUMPKIN_STEM.getDefaultState()));
		assertEquals(Items.MELON_SEEDS, BlockItems.itemFor(Blocks.ATTACHED_MELON_STEM.getDefaultState()));
		assertEquals(Items.KELP, BlockItems.itemFor(Blocks.KELP_PLANT.getDefaultState()));
		assertEquals(Items.BIG_DRIPLEAF, BlockItems.itemFor(Blocks.BIG_DRIPLEAF_STEM.getDefaultState()));
		assertEquals(Items.GLOW_BERRIES, BlockItems.itemFor(Blocks.CAVE_VINES_PLANT.getDefaultState()));
		assertEquals(Items.WEEPING_VINES, BlockItems.itemFor(Blocks.WEEPING_VINES_PLANT.getDefaultState()));
		assertEquals(Items.TWISTING_VINES, BlockItems.itemFor(Blocks.TWISTING_VINES_PLANT.getDefaultState()));
		assertEquals(Items.SEAGRASS, BlockItems.itemFor(Blocks.TALL_SEAGRASS.getDefaultState()));
	}

	@Test
	void filledCauldronsPottedPlantsAndCandleCakesNormalizeAtImportAndCapture() {
		StepCollector collector = new StepCollector(true);
		collector.block(0, 0, 0, Blocks.WATER_CAULDRON.getDefaultState(), null);
		collector.block(1, 0, 0, Blocks.LAVA_CAULDRON.getDefaultState(), null);
		collector.block(2, 0, 0, Blocks.POWDER_SNOW_CAULDRON.getDefaultState(), null);
		collector.block(3, 0, 0, Blocks.POTTED_OAK_SAPLING.getDefaultState(), null);
		collector.block(4, 0, 0, Blocks.RED_CANDLE_CAKE.getDefaultState(), null);

		assertEquals(Blocks.CAULDRON.getDefaultState(), collector.steps().get(0).state());
		assertEquals(Items.CAULDRON, collector.steps().get(0).item());
		assertEquals(Blocks.CAULDRON.getDefaultState(), collector.steps().get(1).state());
		assertEquals(Blocks.CAULDRON.getDefaultState(), collector.steps().get(2).state());
		assertEquals(Blocks.FLOWER_POT.getDefaultState(), collector.steps().get(3).state());
		assertEquals(Items.FLOWER_POT, collector.steps().get(3).item());
		assertEquals(Blocks.CAKE.getDefaultState(), collector.steps().get(4).state());
		assertEquals(Items.CAKE, collector.steps().get(4).item());

		CaptureBox box = new CaptureBox(new BlockPos(0, 0, 0), new BlockPos(2, 0, 0));
		CaptureScan.Result scan = CaptureScan.read(box, (cx, cz) -> pos -> switch (pos.getX()) {
			case 0 -> Blocks.LAVA_CAULDRON.getDefaultState();
			case 1 -> Blocks.POTTED_POPPY.getDefaultState();
			default -> Blocks.CANDLE_CAKE.getDefaultState();
		});
		assertNull(scan.problem());
		assertEquals(Blocks.CAULDRON.getDefaultState(), scan.blocks().get(0).state());
		assertEquals(Blocks.FLOWER_POT.getDefaultState(), scan.blocks().get(1).state());
		assertEquals(Blocks.CAKE.getDefaultState(), scan.blocks().get(2).state());
	}

	@Test
	void entityCostsIncludeDecorationsAndBoatsPerVersion() {
		assertEquals(Items.ARMOR_STAND, BlockItems.cost(EntityType.ARMOR_STAND));
		assertEquals(Items.ITEM_FRAME, BlockItems.cost(EntityType.ITEM_FRAME));
		assertEquals(Items.GLOW_ITEM_FRAME, BlockItems.cost(EntityType.GLOW_ITEM_FRAME));
		assertEquals(Items.PAINTING, BlockItems.cost(EntityType.PAINTING));
		assertEquals(Items.END_CRYSTAL, BlockItems.cost(EntityType.END_CRYSTAL));
		//? if <1.21.11 {
		assertEquals(Items.OAK_BOAT, BlockItems.cost(EntityType.BOAT));
		assertEquals(Items.OAK_CHEST_BOAT, BlockItems.cost(EntityType.CHEST_BOAT));
		//?} else {
		/*assertEquals(Items.OAK_BOAT, BlockItems.cost(EntityType.OAK_BOAT));
		assertEquals(Items.BAMBOO_RAFT, BlockItems.cost(EntityType.BAMBOO_RAFT));
		assertEquals(Items.CHERRY_CHEST_BOAT, BlockItems.cost(EntityType.CHERRY_CHEST_BOAT));
		assertEquals(Items.BAMBOO_CHEST_RAFT, BlockItems.cost(EntityType.BAMBOO_CHEST_RAFT));
		*///?}
		assertNull(BlockItems.cost(EntityType.ARROW));
		assertNull(BlockItems.cost(EntityType.MARKER));
	}

	@Test
	void multiUnitStatesReturnTheirUnitCount() {
		assertEquals(1, BlockItems.units(Blocks.STONE.getDefaultState()));
		assertEquals(1, BlockItems.units(Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM)));
		assertEquals(2, BlockItems.units(Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.DOUBLE)));
		assertEquals(3, BlockItems.units(Blocks.CANDLE.getDefaultState().with(CandleBlock.CANDLES, 3)));
		assertEquals(4, BlockItems.units(Blocks.SEA_PICKLE.getDefaultState().with(SeaPickleBlock.PICKLES, 4)));
		assertEquals(5, BlockItems.units(Blocks.SNOW.getDefaultState().with(SnowBlock.LAYERS, 5)));
		assertEquals(4, BlockItems.units(Blocks.PINK_PETALS.getDefaultState().with(Properties.FLOWER_AMOUNT, 4)));
		assertEquals(3, BlockItems.units(Blocks.TURTLE_EGG.getDefaultState().with(TurtleEggBlock.EGGS, 3)));
		assertEquals(1, BlockItems.units(Blocks.VINE.getDefaultState().with(Properties.NORTH, true)));
		assertEquals(3, BlockItems.units(Blocks.VINE.getDefaultState().with(Properties.NORTH, true).with(Properties.EAST, true).with(Properties.UP, true)));
		assertEquals(2, BlockItems.units(Blocks.GLOW_LICHEN.getDefaultState().with(Properties.DOWN, true).with(Properties.SOUTH, true)));
		assertEquals(6, BlockItems.units(Blocks.GLOW_LICHEN.getDefaultState()
				.with(Properties.UP, true).with(Properties.DOWN, true)
				.with(Properties.NORTH, true).with(Properties.EAST, true)
				.with(Properties.SOUTH, true).with(Properties.WEST, true)));
		assertEquals(4, BlockItems.units(Blocks.SCULK_VEIN.getDefaultState()
				.with(Properties.DOWN, true).with(Properties.NORTH, true)
				.with(Properties.SOUTH, true).with(Properties.WEST, true)));
		//? if <1.21.11 {
		//?} else {
		/*assertEquals(2, BlockItems.units(Blocks.WILDFLOWERS.getDefaultState().with(Properties.FLOWER_AMOUNT, 2)));
		assertEquals(4, BlockItems.units(Blocks.LEAF_LITTER.getDefaultState().with(Properties.SEGMENT_AMOUNT, 4)));
		assertEquals(3, BlockItems.units(Blocks.RESIN_CLUMP.getDefaultState().with(Properties.DOWN, true).with(Properties.NORTH, true).with(Properties.EAST, true)));
		*///?}
	}

	@Test
	void freeContentNormalizesAndKeepsGrowthAges() {
		assertEquals(0, BlockItems.normalize(Blocks.WHEAT.getDefaultState().with(Properties.AGE_7, 7)).get(Properties.AGE_7));
		assertEquals(0, BlockItems.normalize(Blocks.CARROTS.getDefaultState().with(Properties.AGE_7, 5)).get(Properties.AGE_7));
		assertEquals(0, BlockItems.normalize(Blocks.POTATOES.getDefaultState().with(Properties.AGE_7, 3)).get(Properties.AGE_7));
		assertEquals(0, BlockItems.normalize(Blocks.BEETROOTS.getDefaultState().with(Properties.AGE_3, 3)).get(Properties.AGE_3));
		assertEquals(0, BlockItems.normalize(Blocks.TORCHFLOWER_CROP.getDefaultState().with(Properties.AGE_1, 1)).get(Properties.AGE_1));
		assertEquals(0, BlockItems.normalize(Blocks.PITCHER_CROP.getDefaultState().with(Properties.AGE_4, 4)).get(Properties.AGE_4));
		assertNull(BlockItems.normalize(Blocks.PITCHER_CROP.getDefaultState()
				.with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)
				.with(Properties.AGE_4, 4)));
		assertEquals(0, BlockItems.normalize(Blocks.NETHER_WART.getDefaultState().with(Properties.AGE_3, 3)).get(Properties.AGE_3));
		assertEquals(0, BlockItems.normalize(Blocks.COCOA.getDefaultState().with(Properties.AGE_2, 2)).get(Properties.AGE_2));
		assertEquals(0, BlockItems.normalize(Blocks.SWEET_BERRY_BUSH.getDefaultState().with(Properties.AGE_3, 3)).get(Properties.AGE_3));

		assertEquals(false, BlockItems.normalize(Blocks.CAVE_VINES.getDefaultState().with(Properties.BERRIES, true).with(Properties.AGE_25, 12)).get(Properties.BERRIES));
		assertEquals(12, BlockItems.normalize(Blocks.CAVE_VINES.getDefaultState().with(Properties.BERRIES, true).with(Properties.AGE_25, 12)).get(Properties.AGE_25));
		assertEquals(false, BlockItems.normalize(Blocks.CAVE_VINES_PLANT.getDefaultState().with(Properties.BERRIES, true)).get(Properties.BERRIES));

		assertEquals(0, BlockItems.normalize(Blocks.BEEHIVE.getDefaultState().with(Properties.HONEY_LEVEL, 5)).get(Properties.HONEY_LEVEL));
		assertEquals(0, BlockItems.normalize(Blocks.BEE_NEST.getDefaultState().with(Properties.HONEY_LEVEL, 5)).get(Properties.HONEY_LEVEL));
		assertEquals(0, BlockItems.normalize(Blocks.RESPAWN_ANCHOR.getDefaultState().with(Properties.CHARGES, 4)).get(Properties.CHARGES));

		assertEquals(6, BlockItems.normalize(Blocks.COMPOSTER.getDefaultState().with(Properties.LEVEL_8, 8)).get(Properties.LEVEL_8));
		assertEquals(6, BlockItems.normalize(Blocks.COMPOSTER.getDefaultState().with(Properties.LEVEL_8, 7)).get(Properties.LEVEL_8));
		assertEquals(4, BlockItems.normalize(Blocks.COMPOSTER.getDefaultState().with(Properties.LEVEL_8, 4)).get(Properties.LEVEL_8));

		assertEquals(5, BlockItems.normalize(Blocks.SUGAR_CANE.getDefaultState().with(Properties.AGE_15, 5)).get(Properties.AGE_15));
		assertEquals(7, BlockItems.normalize(Blocks.CACTUS.getDefaultState().with(Properties.AGE_15, 7)).get(Properties.AGE_15));
		assertEquals(1, BlockItems.normalize(Blocks.BAMBOO.getDefaultState().with(Properties.AGE_1, 1)).get(Properties.AGE_1));
		assertEquals(10, BlockItems.normalize(Blocks.KELP.getDefaultState().with(Properties.AGE_25, 10)).get(Properties.AGE_25));
		assertEquals(8, BlockItems.normalize(Blocks.WEEPING_VINES.getDefaultState().with(Properties.AGE_25, 8)).get(Properties.AGE_25));
		assertEquals(9, BlockItems.normalize(Blocks.TWISTING_VINES.getDefaultState().with(Properties.AGE_25, 9)).get(Properties.AGE_25));

		StepCollector collector = new StepCollector(true);
		collector.block(0, 0, 0, Blocks.PITCHER_CROP.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER).with(Properties.AGE_4, 4), null);
		collector.block(0, 1, 0, Blocks.PITCHER_CROP.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER).with(Properties.AGE_4, 4), null);
		assertEquals(1, collector.steps().size());
		assertEquals(0, collector.steps().get(0).state().get(Properties.AGE_4));

		CaptureBox box = new CaptureBox(new BlockPos(0, 0, 0), new BlockPos(0, 1, 0));
		CaptureScan.Result scan = CaptureScan.read(box, (cx, cz) -> pos -> pos.getY() == 0
				? Blocks.PITCHER_CROP.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER).with(Properties.AGE_4, 3)
				: Blocks.PITCHER_CROP.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER).with(Properties.AGE_4, 3));
		assertNull(scan.problem());
		assertEquals(1, scan.blocks().size());
		assertEquals(0, scan.blocks().get(0).state().get(Properties.AGE_4));
	}

	@Test
	void bubbleColumnNormalizesToWaterSourceAtImportAndCapture() {
		StepCollector collector = new StepCollector(true);
		collector.block(0, 0, 0, Blocks.BUBBLE_COLUMN.getDefaultState(), null);
		assertEquals(1, collector.steps().size());
		assertEquals(Blocks.WATER.getDefaultState(), collector.steps().get(0).state());
		assertEquals(Items.WATER_BUCKET, collector.steps().get(0).item());

		CaptureBox box = new CaptureBox(new BlockPos(0, 0, 0), new BlockPos(0, 0, 0));
		CaptureScan.Result scan = CaptureScan.read(box, (cx, cz) -> pos -> Blocks.BUBBLE_COLUMN.getDefaultState());
		assertNull(scan.problem());
		assertEquals(1, scan.blocks().size());
		assertEquals(Blocks.WATER.getDefaultState(), scan.blocks().get(0).state());
	}
}
