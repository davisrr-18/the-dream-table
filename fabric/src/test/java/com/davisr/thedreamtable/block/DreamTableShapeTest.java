package com.davisr.thedreamtable.block;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.block.Block;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DreamTableShapeTest {
	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	/** Worlds from before 1.6.2 can have levers and buttons under a table; they break without a full underside. */
	@Test
	void undersideStaysAFullSquare() {
		assertTrue(Block.isFaceFullSquare(DreamTableBlock.SIDES_SHAPE, Direction.DOWN));
	}
}
