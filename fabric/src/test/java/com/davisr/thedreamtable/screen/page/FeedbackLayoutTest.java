package com.davisr.thedreamtable.screen.page;

import org.junit.jupiter.api.Test;

import static com.davisr.thedreamtable.screen.ui.Theme.BUTTON_HEIGHT;
import static com.davisr.thedreamtable.screen.ui.Theme.CARD_GAP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The feedback section's rows are the single source for both its drawing and the content height it adds to Options. */
class FeedbackLayoutTest {
	@Test
	void theRowStartsAtTheTopAndTheFormFollowsIt() {
		FeedbackLayout rows = FeedbackLayout.of(100, 53, false);
		assertEquals(100, rows.card());
		assertEquals(100 + 53 + CARD_GAP, rows.field());
	}

	@Test
	void aSwitchedOffSectionEndsAfterItsRow() {
		FeedbackLayout rows = FeedbackLayout.of(0, 43, false);
		assertEquals(43 + CARD_GAP, rows.bottom());
		assertEquals(rows.bottom(), rows.send());
	}

	@Test
	void theFormRowsStackWithoutOverlap() {
		FeedbackLayout rows = FeedbackLayout.of(0, 53, true);
		assertTrue(rows.counter() >= rows.field() + FeedbackLayout.FIELD_HEIGHT);
		assertTrue(rows.categories() >= rows.counter() + FeedbackLayout.LINE);
		assertTrue(rows.send() >= rows.categories() + BUTTON_HEIGHT);
		assertEquals(rows.send() + BUTTON_HEIGHT, rows.bottom());
	}

	@Test
	void aTallerRowPushesTheFormDown() {
		assertTrue(FeedbackLayout.of(0, 63, true).field() > FeedbackLayout.of(0, 43, true).field());
	}

	@Test
	void theFormAddsRowsBelowTheSwitchedOffSection() {
		assertTrue(FeedbackLayout.of(0, 43, true).bottom() > FeedbackLayout.of(0, 43, false).bottom());
	}
}
