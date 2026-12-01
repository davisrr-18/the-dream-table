package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.davisr.thedreamtable.screen.ui.Theme.BUTTON_GAP;
import static com.davisr.thedreamtable.screen.ui.Theme.BUTTON_HEIGHT;
import static com.davisr.thedreamtable.screen.ui.Theme.CARD_GAP;
import static com.davisr.thedreamtable.screen.ui.Theme.CARD_HEIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Build Queue and Clear Queue buttons are standard full-width buttons, stacked above the category cards. */
class SelectionPageLayoutTest {
	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	private static Viewport view(int width) {
		Viewport view = new Viewport();
		view.layout(ScreenGeometry.calculate(width, 240, 0, false), 0, 300);
		return view;
	}

	@Test
	void theQueueButtonsAreStandardButtonsStackedAboveTheCards() {
		for (int width : new int[] {416, 420}) {
			Viewport view = view(width);
			PageContext ui = new PageContext(null, view, null, null);
			int x = view.collectionX();
			int start = SelectionPage.startY(view);
			int clear = SelectionPage.clearY(view);

			// The hit area is the standard button's: the whole collection width, as the Back button has.
			assertTrue(ui.buttonHit(x + 1, start + 1, x, start));
			assertTrue(ui.buttonHit(x + view.flowWidth() - 1, clear + 1, x, clear));
			assertFalse(ui.buttonHit(x + view.flowWidth(), start + 1, x, start), "not wider than the collection");
			assertFalse(ui.buttonHit(x + 1, start + BUTTON_HEIGHT + 1, x, start), "the gap between the rows hits neither");
			assertEquals(start + BUTTON_HEIGHT + BUTTON_GAP, clear);
			assertTrue(SelectionPage.cardY(view, 0, true) >= clear + BUTTON_HEIGHT, "the cards start under the second button");
			assertTrue(SelectionPage.cardY(view, 0, true) > SelectionPage.cardY(view, 0, false));
		}
	}

	/** The current project's card takes the top of the page and pushes the rest down; without a project nothing moves. */
	@Test
	void theCurrentProjectsCardTakesTheTop() {
		assertEquals(0, SelectionPage.currentRoom(false));
		assertEquals(SelectionPage.HEADING + CARD_HEIGHT + CARD_GAP, SelectionPage.currentRoom(true), "its heading and its card");
	}

	/** Farms (plants, mobs, resources) and Utilities (smelters) are two groups, each under its own heading. */
	@Test
	void theCardsSitInTwoGroupsUnderTheirHeadings() {
		for (int width : new int[] {416, 420}) {
			Viewport view = view(width);
			int farms = SelectionPage.FARM_CARDS;
			assertEquals(view.gridCardY(0) + SelectionPage.HEADING, SelectionPage.cardY(view, 0, false));
			int lastFarm = SelectionPage.cardY(view, farms - 1, false);
			assertTrue(SelectionPage.cardY(view, farms, false) >= lastFarm + CARD_HEIGHT + SelectionPage.HEADING, "room for the Utilities heading");
			assertEquals(view.gridCardX(0), SelectionPage.cardX(view, farms), "the second group starts on the first column");
			assertTrue(SelectionPage.contentHeight(view, farms + 1, false) >= SelectionPage.cardY(view, farms, false) + CARD_HEIGHT - view.contentTop());
			assertEquals(SelectionPage.QUEUE_ROWS, SelectionPage.cardY(view, farms, true) - SelectionPage.cardY(view, farms, false));
			assertEquals(SelectionPage.QUEUE_ROWS, SelectionPage.contentHeight(view, farms + 1, true) - SelectionPage.contentHeight(view, farms + 1, false));
		}
	}
}
