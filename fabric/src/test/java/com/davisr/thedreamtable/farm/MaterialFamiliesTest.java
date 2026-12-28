package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaterialFamiliesTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void swapsWholeWoodFamilyIncludingLogsAndNetherStems() {
		FarmTemplate house = FarmTemplate.of("house", List.of(
				FarmStep.block(0, 0, 0, Blocks.OAK_PLANKS.getDefaultState(), Items.OAK_PLANKS),
				FarmStep.block(1, 0, 0, Blocks.OAK_STAIRS.getDefaultState(), Items.OAK_STAIRS),
				FarmStep.block(2, 0, 0, Blocks.OAK_SLAB.getDefaultState(), Items.OAK_SLAB),
				FarmStep.block(3, 0, 0, Blocks.OAK_LOG.getDefaultState(), Items.OAK_LOG),
				FarmStep.block(4, 0, 0, Blocks.OAK_FENCE.getDefaultState(), Items.OAK_FENCE)
		));
		List<MaterialFamilies.Detected> detected = MaterialFamilies.detect(house);
		assertFalse(detected.isEmpty());
		MaterialFamilies.Family oak = detected.get(0).family();
		assertEquals("oak", oak.id());
		assertEquals(5, detected.get(0).materialCount());

		MaterialFamilies.Family spruce = MaterialFamilies.targetsFor(MaterialFamilies.Kind.WOOD).stream()
				.filter(f -> f.id().equals("spruce")).findFirst().orElseThrow();
		Map<Item, Item> toSpruce = MaterialFamilies.swapsFor(house, oak, spruce);
		assertEquals(Items.SPRUCE_PLANKS, toSpruce.get(Items.OAK_PLANKS));
		assertEquals(Items.SPRUCE_STAIRS, toSpruce.get(Items.OAK_STAIRS));
		assertEquals(Items.SPRUCE_SLAB, toSpruce.get(Items.OAK_SLAB));
		assertEquals(Items.SPRUCE_LOG, toSpruce.get(Items.OAK_LOG));
		assertEquals(Items.SPRUCE_FENCE, toSpruce.get(Items.OAK_FENCE));

		MaterialFamilies.Family crimson = MaterialFamilies.targetsFor(MaterialFamilies.Kind.WOOD).stream()
				.filter(f -> f.id().equals("crimson")).findFirst().orElseThrow();
		Map<Item, Item> toCrimson = MaterialFamilies.swapsFor(house, oak, crimson);
		assertEquals(Items.CRIMSON_PLANKS, toCrimson.get(Items.OAK_PLANKS));
		assertEquals(Items.CRIMSON_STEM, toCrimson.get(Items.OAK_LOG));
	}

	@Test
	void swapsStoneFamilyAcrossBlocksStairsSlabsAndWalls() {
		FarmTemplate tower = FarmTemplate.of("tower", List.of(
				FarmStep.block(0, 0, 0, Blocks.COBBLESTONE.getDefaultState(), Items.COBBLESTONE),
				FarmStep.block(1, 0, 0, Blocks.COBBLESTONE_STAIRS.getDefaultState(), Items.COBBLESTONE_STAIRS),
				FarmStep.block(2, 0, 0, Blocks.COBBLESTONE_SLAB.getDefaultState(), Items.COBBLESTONE_SLAB),
				FarmStep.block(3, 0, 0, Blocks.COBBLESTONE_WALL.getDefaultState(), Items.COBBLESTONE_WALL)
		));
		MaterialFamilies.Family cobble = MaterialFamilies.familyOf(Items.COBBLESTONE);
		MaterialFamilies.Family deepslateBricks = MaterialFamilies.familyOf(Items.DEEPSLATE_BRICKS);
		Map<Item, Item> swaps = MaterialFamilies.swapsFor(tower, cobble, deepslateBricks);
		assertEquals(4, swaps.size());
		assertEquals(Items.DEEPSLATE_BRICKS, swaps.get(Items.COBBLESTONE));
		assertEquals(Items.DEEPSLATE_BRICK_STAIRS, swaps.get(Items.COBBLESTONE_STAIRS));
		assertEquals(Items.DEEPSLATE_BRICK_SLAB, swaps.get(Items.COBBLESTONE_SLAB));
		assertEquals(Items.DEEPSLATE_BRICK_WALL, swaps.get(Items.COBBLESTONE_WALL));
		assertTrue(MaterialFamilies.familyIds(tower).contains("cobblestone"));
	}
}
