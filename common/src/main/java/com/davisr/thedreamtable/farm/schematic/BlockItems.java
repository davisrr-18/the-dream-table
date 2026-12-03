package com.davisr.thedreamtable.farm.schematic;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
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
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.state.property.Properties;

import java.util.Map;

/** Which item the player hands over for a block or an entity, and how many units a block state takes. Null means the step is free. */
public final class BlockItems {
	private static final Map<Block, Item> PLACED_BY = Map.ofEntries(
			Map.entry(Blocks.BAMBOO_SAPLING, Items.BAMBOO),
			Map.entry(Blocks.WATER, Items.WATER_BUCKET),
			Map.entry(Blocks.LAVA, Items.LAVA_BUCKET),
			Map.entry(Blocks.FARMLAND, Items.DIRT),
			Map.entry(Blocks.DIRT_PATH, Items.DIRT),
			Map.entry(Blocks.REDSTONE_WIRE, Items.REDSTONE),
			Map.entry(Blocks.WHEAT, Items.WHEAT_SEEDS),
			Map.entry(Blocks.CARROTS, Items.CARROT),
			Map.entry(Blocks.POTATOES, Items.POTATO),
			Map.entry(Blocks.BEETROOTS, Items.BEETROOT_SEEDS),
			Map.entry(Blocks.ATTACHED_PUMPKIN_STEM, Items.PUMPKIN_SEEDS),
			Map.entry(Blocks.ATTACHED_MELON_STEM, Items.MELON_SEEDS),
			Map.entry(Blocks.KELP_PLANT, Items.KELP),
			Map.entry(Blocks.BIG_DRIPLEAF_STEM, Items.BIG_DRIPLEAF),
			Map.entry(Blocks.CAVE_VINES_PLANT, Items.GLOW_BERRIES),
			Map.entry(Blocks.WEEPING_VINES_PLANT, Items.WEEPING_VINES),
			Map.entry(Blocks.TWISTING_VINES_PLANT, Items.TWISTING_VINES),
			Map.entry(Blocks.TALL_SEAGRASS, Items.SEAGRASS),
			Map.entry(Blocks.REDSTONE_WALL_TORCH, Items.REDSTONE_TORCH),
			Map.entry(Blocks.WALL_TORCH, Items.TORCH));

	private static final Map<EntityType<?>, Item> ENTITY_ITEMS = Map.ofEntries(
			Map.entry(EntityType.HOPPER_MINECART, Items.HOPPER_MINECART),
			Map.entry(EntityType.CHEST_MINECART, Items.CHEST_MINECART),
			Map.entry(EntityType.FURNACE_MINECART, Items.FURNACE_MINECART),
			Map.entry(EntityType.TNT_MINECART, Items.TNT_MINECART),
			Map.entry(EntityType.MINECART, Items.MINECART),
			Map.entry(EntityType.ARMOR_STAND, Items.ARMOR_STAND),
			Map.entry(EntityType.ITEM_FRAME, Items.ITEM_FRAME),
			Map.entry(EntityType.GLOW_ITEM_FRAME, Items.GLOW_ITEM_FRAME),
			Map.entry(EntityType.PAINTING, Items.PAINTING),
			//? if <1.21.11 {
			Map.entry(EntityType.END_CRYSTAL, Items.END_CRYSTAL),
			Map.entry(EntityType.BOAT, Items.OAK_BOAT),
			Map.entry(EntityType.CHEST_BOAT, Items.OAK_CHEST_BOAT));
			//?} else {
			/*Map.entry(EntityType.END_CRYSTAL, Items.END_CRYSTAL),
			Map.entry(EntityType.OAK_BOAT, Items.OAK_BOAT),
			Map.entry(EntityType.SPRUCE_BOAT, Items.SPRUCE_BOAT),
			Map.entry(EntityType.BIRCH_BOAT, Items.BIRCH_BOAT),
			Map.entry(EntityType.JUNGLE_BOAT, Items.JUNGLE_BOAT),
			Map.entry(EntityType.ACACIA_BOAT, Items.ACACIA_BOAT),
			Map.entry(EntityType.DARK_OAK_BOAT, Items.DARK_OAK_BOAT),
			Map.entry(EntityType.MANGROVE_BOAT, Items.MANGROVE_BOAT),
			Map.entry(EntityType.CHERRY_BOAT, Items.CHERRY_BOAT),
			Map.entry(EntityType.PALE_OAK_BOAT, Items.PALE_OAK_BOAT),
			Map.entry(EntityType.BAMBOO_RAFT, Items.BAMBOO_RAFT),
			Map.entry(EntityType.OAK_CHEST_BOAT, Items.OAK_CHEST_BOAT),
			Map.entry(EntityType.SPRUCE_CHEST_BOAT, Items.SPRUCE_CHEST_BOAT),
			Map.entry(EntityType.BIRCH_CHEST_BOAT, Items.BIRCH_CHEST_BOAT),
			Map.entry(EntityType.JUNGLE_CHEST_BOAT, Items.JUNGLE_CHEST_BOAT),
			Map.entry(EntityType.ACACIA_CHEST_BOAT, Items.ACACIA_CHEST_BOAT),
			Map.entry(EntityType.DARK_OAK_CHEST_BOAT, Items.DARK_OAK_CHEST_BOAT),
			Map.entry(EntityType.MANGROVE_CHEST_BOAT, Items.MANGROVE_CHEST_BOAT),
			Map.entry(EntityType.CHERRY_CHEST_BOAT, Items.CHERRY_CHEST_BOAT),
			Map.entry(EntityType.PALE_OAK_CHEST_BOAT, Items.PALE_OAK_CHEST_BOAT),
			Map.entry(EntityType.BAMBOO_CHEST_RAFT, Items.BAMBOO_CHEST_RAFT));
			*///?}

	private BlockItems() {
	}

	/** Replaces states that carry extra contents or attachments with their base empty block, and bubble columns with a water source. */
	public static BlockState normalize(BlockState state) {
		if (state.isOf(Blocks.BUBBLE_COLUMN)) {
			return Blocks.WATER.getDefaultState();
		}
		if (state.isOf(Blocks.WATER_CAULDRON) || state.isOf(Blocks.LAVA_CAULDRON) || state.isOf(Blocks.POWDER_SNOW_CAULDRON)) {
			return Blocks.CAULDRON.getDefaultState();
		}
		if (state.getBlock() instanceof FlowerPotBlock && !state.isOf(Blocks.FLOWER_POT)) {
			return Blocks.FLOWER_POT.getDefaultState();
		}
		if (state.getBlock() instanceof CandleCakeBlock) {
			return Blocks.CAKE.getDefaultState();
		}
		return state;
	}

	/** How many items a single block state is worth (e.g. 2 for a double slab, count for candles, pickles, snow, petals, eggs). */
	public static int units(BlockState state) {
		if (state == null) {
			return 1;
		}
		Block block = state.getBlock();
		if (block instanceof SlabBlock && state.contains(Properties.SLAB_TYPE) && state.get(Properties.SLAB_TYPE) == SlabType.DOUBLE) {
			return 2;
		}
		if (block instanceof CandleBlock && state.contains(Properties.CANDLES)) {
			return state.get(Properties.CANDLES);
		}
		if (block instanceof SeaPickleBlock && state.contains(Properties.PICKLES)) {
			return state.get(Properties.PICKLES);
		}
		if (block instanceof SnowBlock && state.contains(Properties.LAYERS)) {
			return state.get(Properties.LAYERS);
		}
		if (block instanceof TurtleEggBlock && state.contains(Properties.EGGS)) {
			return state.get(Properties.EGGS);
		}
		//? if <1.21.11 {
		if (state.contains(Properties.FLOWER_AMOUNT)) {
			return state.get(Properties.FLOWER_AMOUNT);
		}
		//?} else {
		/*if (state.contains(Properties.FLOWER_AMOUNT)) {
			return state.get(Properties.FLOWER_AMOUNT);
		}
		if (state.contains(Properties.SEGMENT_AMOUNT)) {
			return state.get(Properties.SEGMENT_AMOUNT);
		}
		*///?}
		return 1;
	}

	/** The upper half of a door, the head of a bed, and the upper half of tall seagrass come with the item placed for the other half. */
	static Item itemFor(BlockState state) {
		Block block = state.getBlock();
		if (block instanceof DoorBlock && state.contains(DoorBlock.HALF) && state.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
			return null;
		}
		if (state.isOf(Blocks.TALL_SEAGRASS) && state.contains(Properties.DOUBLE_BLOCK_HALF) && state.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
			return null;
		}
		if (state.contains(Properties.BED_PART) && state.get(Properties.BED_PART) == BedPart.HEAD) {
			return null;
		}
		Item mapped = PLACED_BY.get(block);
		if (mapped != null) {
			return mapped;
		}
		Item item = block.asItem();
		return item == Items.AIR ? null : item;
	}

	static Item cost(EntityType<?> type) {
		SpawnEggItem egg = SpawnEggItem.forEntity(type);
		return egg != null ? egg : ENTITY_ITEMS.get(type);
	}
}
