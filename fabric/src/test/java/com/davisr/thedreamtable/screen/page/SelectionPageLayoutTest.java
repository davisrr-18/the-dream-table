package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import net.minecraft.text.TranslatableTextContent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.davisr.thedreamtable.screen.ui.Theme.BUTTON_GAP;
import static com.davisr.thedreamtable.screen.ui.Theme.BUTTON_HEIGHT;
import static com.davisr.thedreamtable.screen.ui.Theme.CARD_GAP;
import static com.davisr.thedreamtable.screen.ui.Theme.CARD_HEIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The first menu page: the current queue with its buttons, then the category cards in their groups. */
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
		assertFalse(SelectionPage.hasCurrent(""));
		assertFalse(SelectionPage.hasCurrent(null));
		assertTrue(SelectionPage.hasCurrent("iron_golem"));
		assertTrue(SelectionPage.hasCurrent("imported:medieval_house"), "imported schematics also show the Current Project card");
	}

	@Test
	void currentProjectDetailShowsStateAndProgress() {
		TranslatableTextContent building = (TranslatableTextContent) SelectionPage.currentDetail(ProjectState.BUILDING, 142, 380).getContent();
		assertEquals("gui.the_dream_table.current_building", building.getKey());
		assertEquals(142, building.getArgs()[0]);
		assertEquals(380, building.getArgs()[1]);
		assertEquals(37, building.getArgs()[2]);

		assertEquals("gui.the_dream_table.current_paused", ((TranslatableTextContent) SelectionPage.currentDetail(ProjectState.PAUSED, 85, 240).getContent()).getKey());
		assertEquals("gui.the_dream_table.current_waiting", ((TranslatableTextContent) SelectionPage.currentDetail(ProjectState.WAITING, 10, 100).getContent()).getKey());
		assertEquals("gui.the_dream_table.current_blocked", ((TranslatableTextContent) SelectionPage.currentDetail(ProjectState.BLOCKED, 10, 100).getContent()).getKey());
		assertEquals("gui.the_dream_table.done_short", ((TranslatableTextContent) SelectionPage.currentDetail(ProjectState.DONE, 100, 100).getContent()).getKey());
		assertEquals("gui.the_dream_table.current_open", ((TranslatableTextContent) SelectionPage.currentDetail(ProjectState.IDLE, 0, 100).getContent()).getKey());
		assertEquals("gui.the_dream_table.current_open", ((TranslatableTextContent) SelectionPage.currentDetail(ProjectState.BUILDING, 0, 0).getContent()).getKey());
	}

	/** Farms, Utilities and Buildings sit in three groups, each under its own heading and starting on the first column. */
	@Test
	void theCardsSitInThreeGroupsUnderTheirHeadings() {
		int utilities = SelectionPage.firstIndex(com.davisr.thedreamtable.farm.FarmOptions.Group.UTILITIES);
		int buildings = SelectionPage.firstIndex(com.davisr.thedreamtable.farm.FarmOptions.Group.BUILDINGS);
		int total = com.davisr.thedreamtable.farm.FarmOptions.Category.values().length;
		assertTrue(utilities > 0 && buildings > utilities && total > buildings);
		for (int width : new int[] {416, 420}) {
			Viewport view = view(width);
			assertEquals(view.gridCardY(0) + SelectionPage.HEADING, SelectionPage.cardY(view, 0, 0));
			int lastFarm = SelectionPage.cardY(view, utilities - 1, 0);
			assertTrue(SelectionPage.cardY(view, utilities, 0) >= lastFarm + CARD_HEIGHT + SelectionPage.HEADING, "room for the Utilities heading");
			assertEquals(view.gridCardX(0), SelectionPage.cardX(view, utilities), "the second group starts on the first column");
			int lastUtility = SelectionPage.cardY(view, buildings - 1, 0);
			assertTrue(SelectionPage.cardY(view, buildings, 0) >= lastUtility + CARD_HEIGHT + SelectionPage.HEADING, "room for the Buildings heading");
			assertEquals(view.gridCardX(0), SelectionPage.cardX(view, buildings), "the third group starts on the first column");
			assertTrue(SelectionPage.contentHeight(view, total, 0) >= SelectionPage.cardY(view, total - 1, 0) + CARD_HEIGHT - view.contentTop());
			assertEquals(SelectionPage.queueRoom(2), SelectionPage.cardY(view, utilities, 2) - SelectionPage.cardY(view, utilities, 0));
			assertEquals(SelectionPage.queueRoom(2), SelectionPage.cardY(view, buildings, 2) - SelectionPage.cardY(view, buildings, 0));
			assertEquals(SelectionPage.queueRoom(2), SelectionPage.contentHeight(view, total, 2) - SelectionPage.contentHeight(view, total, 0));
		}
		// Wide mode: odd lone trailing card (Buildings, Resources) spans flowWidth, paired cards (Smelters, Stations) stay CARD_WIDTH.
		Viewport wide = view(420);
		assertEquals(wide.flowWidth(), SelectionPage.cardWidth(wide, buildings), "single Buildings card spans both columns");
		assertEquals(com.davisr.thedreamtable.screen.ui.Theme.CARD_WIDTH, SelectionPage.cardWidth(wide, utilities), "paired Smelters card takes one column");
		assertEquals(com.davisr.thedreamtable.screen.ui.Theme.CARD_WIDTH, SelectionPage.cardWidth(wide, utilities + 1), "paired Stations card takes one column");
	}
}
