package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.farm.schematic.BlockItems;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Direction;
import org.jetbrains.annotations.Nullable;

public record FarmStep(int x, int y, int z, BlockState state, Item item, EntityType<?> entity, boolean noAi, boolean minecart, NbtCompound blockNbt,
		@Nullable Direction entityFacing, @Nullable String entityVariant) {
	public FarmStep(int x, int y, int z, BlockState state, Item item, EntityType<?> entity, boolean noAi, boolean minecart, NbtCompound blockNbt) {
		this(x, y, z, state, item, entity, noAi, minecart, blockNbt, null, null);
	}

	public static FarmStep block(int x, int y, int z, BlockState state, Item item) {
		return new FarmStep(x, y, z, state, item, null, false, false, null, null, null);
	}

	public static FarmStep block(int x, int y, int z, BlockState state, Item item, NbtCompound blockNbt) {
		return new FarmStep(x, y, z, state, item, null, false, false, blockNbt, null, null);
	}

	public static FarmStep entity(int x, int y, int z, EntityType<?> entity, boolean noAi) {
		return new FarmStep(x, y, z, null, null, entity, noAi, false, null, null, null);
	}

	public static FarmStep minecart(int x, int y, int z, EntityType<?> passenger) {
		return new FarmStep(x, y, z, null, null, passenger, true, true, null, null, null);
	}

	public boolean isEntity() {
		return entity != null;
	}

	public int units() {
		return isEntity() || state == null ? 1 : BlockItems.units(state);
	}

	public FarmStep withItem(Item item) {
		return new FarmStep(x, y, z, state, item, entity, noAi, minecart, blockNbt, entityFacing, entityVariant);
	}

	public FarmStep withHanging(@Nullable Direction facing, @Nullable String variant) {
		return new FarmStep(x, y, z, state, item, entity, noAi, minecart, blockNbt, facing, variant);
	}
}
