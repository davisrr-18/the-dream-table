package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.BitSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FarmDismantlerBedTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void findsNonConsecutiveBedPartnerInSameTemplate() {
		BlockState foot = Blocks.RED_BED.getDefaultState()
				.with(BedBlock.FACING, Direction.EAST)
				.with(BedBlock.PART, BedPart.FOOT);
		BlockState head = Blocks.RED_BED.getDefaultState()
				.with(BedBlock.FACING, Direction.EAST)
				.with(BedBlock.PART, BedPart.HEAD);
		FarmTemplate template = FarmTemplate.of("test:bed", List.of(
				FarmStep.block(0, 0, 0, foot, Items.RED_BED),
				FarmStep.block(0, 0, 1, Blocks.STONE.getDefaultState(), Items.STONE),
				FarmStep.block(1, 0, 0, head, null)
		));
		FarmSite site = new FarmSite(new BlockPos(0, 64, 0), new BlockPos(10, 64, 10), Direction.NORTH);
		BitSet placed = new BitSet();
		placed.set(0, 3);

		BlockPos headPos = site.target(template, template.steps().get(2));
		BlockState headExpected = site.orient(head);
		assertEquals(0, FarmDismantler.findBedPartner(template, site, placed, 2, headPos, headExpected));

		BlockPos footPos = site.target(template, template.steps().get(0));
		BlockState footExpected = site.orient(foot);
		assertEquals(2, FarmDismantler.findBedPartner(template, site, placed, 0, footPos, footExpected));

		BitSet onlyHead = new BitSet();
		onlyHead.set(2);
		assertEquals(-1, FarmDismantler.findBedPartner(template, site, onlyHead, 2, headPos, headExpected));

		BlockPos stonePos = site.target(template, template.steps().get(1));
		assertEquals(-1, FarmDismantler.findBedPartner(template, site, placed, 1, stonePos, Blocks.STONE.getDefaultState()));
	}
}
