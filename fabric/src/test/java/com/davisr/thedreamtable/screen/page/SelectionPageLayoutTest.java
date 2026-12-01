package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.davisr.thedreamtable.screen.ui.Theme.BUTTON_GAP;
import static com.davisr.thedreamtable.screen.ui.Theme.BUTTON_HEIGHT;
import static com.davisr.thedreamtable.screen.ui.Theme.CARD_HEIGHT;
import static com.davisr.thedreamtable.screen.ui.Theme.CARD_WIDTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The home page: project and quick actions, then the categories and the queue, side by side or in one column. */
class SelectionPageLayoutTest {
	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	private static Viewport view(int width, int height) {
		Viewport view = new Viewport();
		view.layout(ScreenGeometry.calculate(width, height, 0, false), 0, 600);
		return view;
	}

	@Test
	void onTwoColumnsTheQueueAndTheActionsStandBesideTheProjectAndCategories() {
		for (int width : new int[] {420, 480}) {
			Viewport view = view(width, 270);
			assertTrue(SelectionPage.actionsX(view) >= view.collectionX() + CARD_WIDTH);
			assertEquals(SelectionPage.top(view), SelectionPage.actionsY(view));
			assertEquals(SelectionPage.queueY(view, true) + SelectionPage.HEADING, SelectionPage.categoryY(view, 0, true, 3));
			assertTrue(SelectionPage.queueY(view, true) >= SelectionPage.actionY(view, 2) + SelectionPage.ACTION_HEIGHT);
			for (int row = 0; row < 4; row++) {
				assertEquals(SelectionPage.categoryY(view, row, true, 4), SelectionPage.queueCardY(view, row, true), "rows line up");
			}
		}
	}

	@Test
	void onOneColumnNothingOverlaps() {
		Viewport view = view(416, 270);
		assertTrue(SelectionPage.actionsY(view) >= SelectionPage.top(view) + SelectionPage.PROJECT_HEIGHT);
		assertTrue(SelectionPage.queueY(view, true) >= SelectionPage.actionY(view, 2) + SelectionPage.ACTION_HEIGHT);
		int clear = SelectionPage.clearY(view, 3, true);
		assertEquals(SelectionPage.startY(view, 3, true) + BUTTON_HEIGHT + BUTTON_GAP, clear);
		assertTrue(SelectionPage.categoryY(view, 0, true, 3) >= clear + BUTTON_HEIGHT, "the categories start under the queue");
		assertEquals(0, SelectionPage.queueRoom(0), "no queue, no room");
		assertEquals(0, SelectionPage.projectRoom(false, 1));
	}

	@Test
	void aProjectFitsTheSideMenuLayoutWithoutScrolling() {
		Viewport view = view(480, 270);
		assertTrue(SelectionPage.contentHeight(view, true, 0) <= view.contentBottom() - view.contentTop());
		int last = SelectionPage.categoryY(view, 3, true, 0) + CARD_HEIGHT;
		assertTrue(last <= view.contentBottom());
	}

	@Test
	void theQueuesButtonsAreOneCardWide() {
		for (int width : new int[] {416, 480}) {
			Viewport view = view(width, 270);
			PageContext ui = new PageContext(null, view, null, null);
			int x = SelectionPage.queueX(view);
			int y = SelectionPage.startY(view, 1, false);
			assertTrue(ui.buttonHit(x + 1, y + 1, x, y));
			assertTrue(ui.buttonHit(x + CARD_WIDTH - 1, y + 1, x, y));
			assertFalse(ui.buttonHit(x + CARD_WIDTH, y + 1, x, y));
		}
	}
}
