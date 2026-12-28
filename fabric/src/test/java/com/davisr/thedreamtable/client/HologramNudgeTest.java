package com.davisr.thedreamtable.client;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HologramNudgeTest {
	@Test
	void yawMapsToMinecraftHorizontalFacings() {
		assertEquals(Direction.SOUTH, HologramNudge.facingOf(0));
		assertEquals(Direction.SOUTH, HologramNudge.facingOf(44));
		assertEquals(Direction.WEST, HologramNudge.facingOf(90));
		assertEquals(Direction.NORTH, HologramNudge.facingOf(180));
		assertEquals(Direction.NORTH, HologramNudge.facingOf(-180));
		assertEquals(Direction.EAST, HologramNudge.facingOf(-90));
		assertEquals(Direction.EAST, HologramNudge.facingOf(270));
	}

	@Test
	void offsetsFollowTheViewDirectionAndVerticalAxis() {
		assertEquals(new BlockPos(0, 0, -1), HologramNudge.offset(Direction.NORTH, 1, 0, 0));
		assertEquals(new BlockPos(1, 0, 0), HologramNudge.offset(Direction.NORTH, 0, 1, 0));
		assertEquals(new BlockPos(-1, 0, 0), HologramNudge.offset(Direction.NORTH, 0, -1, 0));
		assertEquals(new BlockPos(0, 0, 1), HologramNudge.offset(Direction.SOUTH, 1, 0, 0));
		assertEquals(new BlockPos(-1, 0, 0), HologramNudge.offset(Direction.SOUTH, 0, 1, 0));
		assertEquals(new BlockPos(1, 0, 0), HologramNudge.offset(Direction.EAST, 1, 0, 0));
		assertEquals(new BlockPos(0, 1, 0), HologramNudge.offset(Direction.WEST, 0, 0, 1));
		assertEquals(new BlockPos(0, -1, 0), HologramNudge.offset(Direction.WEST, 0, 0, -1));
	}
}
