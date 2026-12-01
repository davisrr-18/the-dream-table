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

/** The first menu page: the current queue with its buttons, then the category cards. */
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
	void theQueueListsItsFarmsThenItsStandardButtonsThenTheCategories() {
		for (int width : new int[] {416, 420}) {
			Viewport view = view(width);
			PageContext ui = new PageContext(null, view, null, null);
			int x = view.collectionX();
			assertEquals(view.cardY(0) + SelectionPage.HEADING, SelectionPage.queueCardY(view, 0));
			assertEquals(SelectionPage.queueCardY(view, 0) + CARD_HEIGHT + CARD_GAP, SelectionPage.queueCardY(view, 1), "one farm under the other");
			int start = SelectionPage.startY(view, 3);
			int clear = SelectionPage.clearY(view, 3);
			assertTrue(start >= SelectionPage.queueCardY(view, 2) + CARD_HEIGHT, "the buttons come after the last farm");

			// The hit area is the standard button's: the whole collection width, as the Back button has. A one-farm queue keeps
			// both buttons inside this small view, since a click outside what is shown hits nothing.
			start = SelectionPage.startY(view, 1);
			clear = SelectionPage.clearY(view, 1);
			assertTrue(ui.buttonHit(x + 1, start + 1, x, start));
			assertTrue(ui.buttonHit(x + view.flowWidth() - 1, clear + 1, x, clear));
			assertFalse(ui.buttonHit(x + view.flowWidth(), start + 1, x, start), "not wider than the collection");
			assertFalse(ui.buttonHit(x + 1, start + BUTTON_HEIGHT + 1, x, start), "the gap between the rows hits neither");
			assertEquals(start + BUTTON_HEIGHT + BUTTON_GAP, clear);
			assertTrue(view.cardY(0) + SelectionPage.queueRoom(1) >= clear + BUTTON_HEIGHT, "the categories start under the second button");
			assertEquals(0, SelectionPage.queueRoom(0), "no queue, no room");
			assertEquals(SelectionPage.queueRoom(3), SelectionPage.cardY(view, 0, 3) - SelectionPage.cardY(view, 0, 0));
		}
	}

	/** The current project's card takes the top of the page and pushes the rest down; without a project nothing moves. */
	@Test
	void theCurrentProjectsCardTakesTheTop() {
		assertEquals(0, SelectionPage.currentRoom(false));
		assertEquals(SelectionPage.HEADING + CARD_HEIGHT + CARD_GAP, SelectionPage.currentRoom(true), "its heading and its card");
	}

	/** The categories fill a grid: 2x2 tall cards on wide screens, one standard card per row on compact ones. */
	@Test
	void theCategoryCardsFillAGrid() {
		Viewport wide = view(420);
		assertEquals(SelectionPage.cardY(wide, 0, 0), SelectionPage.cardY(wide, 1, 0));
		assertEquals(SelectionPage.TILE_HEIGHT + CARD_GAP, SelectionPage.cardY(wide, 2, 0) - SelectionPage.cardY(wide, 0, 0));
		Viewport compact = view(416);
		assertEquals(CARD_HEIGHT + CARD_GAP, SelectionPage.cardY(compact, 1, 0) - SelectionPage.cardY(compact, 0, 0));
		for (Viewport view : new Viewport[] {wide, compact}) {
			int bottom = SelectionPage.cardY(view, 3, 0) + SelectionPage.cardHeight(view) - view.contentTop();
			assertTrue(SelectionPage.contentHeight(view, 4, 0) >= bottom);
			assertEquals(SelectionPage.queueRoom(2), SelectionPage.cardY(view, 3, 2) - SelectionPage.cardY(view, 3, 0));
			assertEquals(SelectionPage.queueRoom(2), SelectionPage.contentHeight(view, 4, 2) - SelectionPage.contentHeight(view, 4, 0));
		}
	}
}
