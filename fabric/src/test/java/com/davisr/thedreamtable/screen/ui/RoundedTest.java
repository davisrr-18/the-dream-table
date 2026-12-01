package com.davisr.thedreamtable.screen.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rounded corners' curve, and the font files the menu ships. */
class RoundedTest {
	@Test
	void aCornerCurvesFromTheFlatEdgeToTheStraightSide() {
		float previous = Float.MAX_VALUE;
		for (int row = 0; row < 24; row++) {
			float inset = Rounded.inset(24, row);
			assertTrue(inset >= 0 && inset < 24 && inset < previous, "row " + row);
			previous = inset;
		}
		assertTrue(Rounded.inset(24, 0) > 18);
		assertTrue(Rounded.inset(24, 23) < 0.1F);
		assertEquals(0x80FFFFFF, Rounded.faded(0xFFFFFFFF, 0.5F));
		assertEquals(0x00123456, Rounded.faded(0x30123456, -1));
	}

	@Test
	void everyFontWeightShipsItsFileAndTheLicense() {
		for (ScreenFont.Weight weight : ScreenFont.Weight.values()) {
			assertNotNull(RoundedTest.class.getResource("/assets/the_dream_table/" + weight.path()), weight.name());
		}
		assertNotNull(RoundedTest.class.getResource("/assets/the_dream_table/font/inter_license.txt"));
	}
}
