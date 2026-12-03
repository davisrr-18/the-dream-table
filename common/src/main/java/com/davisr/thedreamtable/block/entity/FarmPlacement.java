package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.Nbts;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** The anchor block and facing the player picked for the farm. No anchor means the farm sits beside the table. */
final class FarmPlacement {
	private BlockPos anchor;
	private Direction facing = Direction.SOUTH;
	private boolean mirrored;

	BlockPos anchor() {
		return anchor;
	}

	Direction facing() {
		return facing;
	}

	boolean mirrored() {
		return mirrored;
	}

	boolean placed() {
		return anchor != null;
	}

	void set(BlockPos anchor, Direction facing, boolean mirrored) {
		this.anchor = anchor;
		this.facing = horizontal(facing);
		this.mirrored = mirrored;
	}

	void clear() {
		anchor = null;
		facing = Direction.SOUTH;
		mirrored = false;
	}

	void write(NbtCompound nbt) {
		nbt.putString("FarmFacing", facing.asString());
		if (mirrored) {
			nbt.putBoolean("FarmMirror", true);
		}
		if (anchor != null) {
			nbt.putInt("AnchorX", anchor.getX());
			nbt.putInt("AnchorY", anchor.getY());
			nbt.putInt("AnchorZ", anchor.getZ());
		}
	}

	void read(NbtCompound nbt) {
		//? if <1.21.11 {
		facing = horizontal(Direction.byName(Nbts.getString(nbt, "FarmFacing")));
		//?} else {
		/*facing = horizontal(Direction.byId(Nbts.getString(nbt, "FarmFacing")));
		*///?}
		mirrored = Nbts.getBoolean(nbt, "FarmMirror");
		anchor = Nbts.hasInt(nbt, "AnchorX") ? new BlockPos(Nbts.getInt(nbt, "AnchorX"), Nbts.getInt(nbt, "AnchorY"), Nbts.getInt(nbt, "AnchorZ")) : null;
	}

	private static Direction horizontal(Direction facing) {
		return facing != null && facing.getAxis().isHorizontal() ? facing : Direction.SOUTH;
	}
}
