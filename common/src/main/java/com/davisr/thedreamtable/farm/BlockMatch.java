package com.davisr.thedreamtable.farm;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;

import java.util.Set;

/**
 * Compares two states by what defines the block: its direction, half, axis, bed part, door hinge,
 * sign rotation, mounting face, and slab type. State that changes on its own is ignored:
 * open doors, redstone power, stair shape, and fence or pane connections.
 */
final class BlockMatch {
	private static final Set<String> DEFINING = Set.of("facing", "axis", "half", "part", "hinge", "rotation", "face");

	private BlockMatch() {
	}

	/** True when the world already holds this block, so the build can skip the step. Waterlogging counts. */
	static boolean sameBlock(BlockState existing, BlockState expected) {
		return sameShape(existing, expected) && waterlogging(existing) == waterlogging(expected);
	}

	/** Like {@link #sameBlock} but ignores waterlogging, which the farm's own water can change after placement. */
	static boolean sameShape(BlockState existing, BlockState expected) {
		if (isWaterSource(expected) && existing.isOf(Blocks.BUBBLE_COLUMN)) {
			return true;
		}
		if (!existing.isOf(expected.getBlock())) {
			return false;
		}
		for (Property<?> property : expected.getProperties()) {
			if (defines(expected, property) && !existing.get(property).equals(expected.get(property))) {
				return false;
			}
		}
		return true;
	}

	static boolean isWaterSource(BlockState state) {
		return state.isOf(Blocks.WATER) && state.contains(Properties.LEVEL_15) && state.get(Properties.LEVEL_15) == 0;
	}

	/**
	 * Like {@link #sameShape}, but also accepts what the game turns the block into by itself: farmland that dried
	 * into dirt, grass or mycelium spreading over dirt, a bamboo shoot that grew into bamboo, or a cauldron that was filled.
	 * Used to tell whether a block is still the farm's, when taking it down, counting what a repair would place, or protecting it.
	 */
	static boolean stillFarm(BlockState existing, BlockState expected) {
		return sameShape(existing, expected) || sameFamily(existing, expected, SOIL)
				|| sameFamily(existing, expected, BAMBOO) || sameFamily(existing, expected, CAULDRON)
				|| sameFamily(existing, expected, KELP) || sameFamily(existing, expected, PUMPKIN_STEM)
				|| sameFamily(existing, expected, MELON_STEM);
	}

	private static final Set<Block> SOIL = Set.of(Blocks.FARMLAND, Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.MYCELIUM);
	private static final Set<Block> BAMBOO = Set.of(Blocks.BAMBOO_SAPLING, Blocks.BAMBOO);
	private static final Set<Block> CAULDRON = Set.of(Blocks.CAULDRON, Blocks.WATER_CAULDRON, Blocks.LAVA_CAULDRON, Blocks.POWDER_SNOW_CAULDRON);
	private static final Set<Block> KELP = Set.of(Blocks.KELP, Blocks.KELP_PLANT);
	private static final Set<Block> PUMPKIN_STEM = Set.of(Blocks.PUMPKIN_STEM, Blocks.ATTACHED_PUMPKIN_STEM);
	private static final Set<Block> MELON_STEM = Set.of(Blocks.MELON_STEM, Blocks.ATTACHED_MELON_STEM);

	private static boolean sameFamily(BlockState existing, BlockState expected, Set<Block> family) {
		return family.contains(expected.getBlock()) && family.contains(existing.getBlock());
	}

	/** Liquids are told apart by level, since a source and flowing water are different steps. Composters and cauldrons are not: players fill them. */
	private static boolean defines(BlockState state, Property<?> property) {
		return DEFINING.contains(property.getName())
				|| (property == Properties.SLAB_TYPE && state.getBlock() instanceof SlabBlock)
				|| (property == Properties.LEVEL_15 && state.getBlock() instanceof FluidBlock);
	}

	private static boolean waterlogging(BlockState state) {
		return state.contains(Properties.WATERLOGGED) && state.get(Properties.WATERLOGGED);
	}
}
