package com.davisr.thedreamtable.screen.ui.layout;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The home window's parts stay inside the area the viewport draws and clicks in, and none covers another. */
class HomeLayoutTest {
	private static final HomeLayout HOME = HomeLayout.centered(640, 360);

	/** The viewport's content area: it stops 12 px short of the right edge (the scrollbar gutter) and 6 px above the bottom. */
	private static UiRect content() {
		ScreenGeometry geometry = ScreenGeometry.home(HOME);
		UiRect view = geometry.viewport();
		return new UiRect(view.x(), view.y(), view.width() - 12, view.height() - 6);
	}

	private static List<UiRect> boxes() {
		return List.of(HOME.project(), HOME.actions(), HOME.choose(), HOME.queue());
	}

	@Test
	void fitsOnlyWhereTheWholeWindowAndItsMarginFit() {
		assertTrue(HomeLayout.fits(576, 320));
		assertTrue(HomeLayout.fits(640, 360), "a 1080p screen at GUI scale 3");
		assertFalse(HomeLayout.fits(575, 360));
		assertFalse(HomeLayout.fits(640, 319));
		assertFalse(HomeLayout.fits(480, 270), "a 1080p screen at GUI scale 4 keeps the plain first page");
	}

	@Test
	void theWindowIsCenteredAtItsFixedSize() {
		UiRect panel = HOME.panel();
		assertEquals(576, panel.width());
		assertEquals(312, panel.height());
		assertEquals((640 - 576) / 2, panel.x());
		assertEquals((360 - 312) / 2, panel.y());
	}

	@Test
	void everyPartIsInsideTheContentArea() {
		UiRect content = content();
		List<UiRect> parts = new ArrayList<>(boxes());
		for (int index = 0; index < HomeLayout.ITEMS; index++) {
			parts.add(HOME.item(index));
		}
		parts.add(HOME.version());
		for (UiRect part : parts) {
			assertTrue(content.contains(part), part + " is outside " + content);
		}
	}

	@Test
	void theHeaderButtonIsInsideTheHeader() {
		UiRect header = ScreenGeometry.home(HOME).header();
		assertTrue(header.contains(HOME.gear()));
		assertTrue(header.contains(HOME.logo()));
		assertTrue(HOME.titleX() >= HOME.logo().right() + 12, "the title stands clear of the picture");
		assertEquals(HOME.logo().y() + HOME.logo().height() / 2, HOME.titleY() + 4, "the title's line is centered on the picture");
		assertTrue(HOME.logo().x() - HOME.panel().x() <= 8 && HOME.logo().y() - HOME.panel().y() <= 3, "the picture sits at the top left");
		assertTrue(HOME.titleX() < HOME.gear().x());
	}

	@Test
	void boxesAndTheSideMenuDoNotOverlap() {
		List<UiRect> all = new ArrayList<>(boxes());
		UiRect side = HOME.item(0);
		for (int index = 1; index < HomeLayout.ITEMS; index++) {
			side = new UiRect(side.x(), side.y(), side.width(), HOME.item(index).bottom() - side.y());
		}
		all.add(side);
		all.add(HOME.version());
		for (int first = 0; first < all.size(); first++) {
			for (int second = first + 1; second < all.size(); second++) {
				assertFalse(overlap(all.get(first), all.get(second)), all.get(first) + " covers " + all.get(second));
			}
		}
	}

	@Test
	void thePartsKeepRoomBetweenThem() {
		assertTrue(HOME.item(1).y() - HOME.item(0).bottom() >= 6, "side menu entries");
		assertTrue(HOME.choose().y() - HOME.project().bottom() >= 12, "rows");
		assertTrue(HOME.actions().x() - HOME.project().right() >= 10, "project and actions");
		assertTrue(HOME.queue().x() - HOME.choose().right() >= 10, "choices and queue");
		assertTrue(HOME.project().x() - HOME.item(0).right() >= 14, "side menu and boxes");
		assertTrue(HOME.action(2).y() - HOME.action(0).bottom() >= 6 && HOME.action(1).x() - HOME.action(0).right() >= 6, "quick actions");
	}

	@Test
	void sideItemsAreStackedWithoutOverlap() {
		for (int index = 1; index < HomeLayout.ITEMS; index++) {
			assertEquals(HOME.item(index - 1).bottom() + HomeLayout.ITEM_GAP, HOME.item(index).y());
		}
	}

	@Test
	void quickActionsAreInsideTheirBoxAndApart() {
		for (int index = 0; index < 4; index++) {
			assertTrue(HOME.actions().contains(HOME.action(index)), "action " + index);
			for (int other = index + 1; other < 4; other++) {
				assertFalse(overlap(HOME.action(index), HOME.action(other)));
			}
		}
	}

	@Test
	void theBigChoicesAreInsideTheirBoxAndApart() {
		assertTrue(HOME.choose().contains(HOME.hero(0)));
		assertTrue(HOME.choose().contains(HOME.hero(1)));
		assertFalse(overlap(HOME.hero(0), HOME.hero(1)));
	}

	@Test
	void queueRowsAndButtonsAreInsideTheirBoxAndRowsEndAboveTheButtons() {
		UiRect last = HOME.queueRow(HomeLayout.QUEUE_ROWS - 1);
		for (int index = 0; index < HomeLayout.QUEUE_ROWS; index++) {
			assertTrue(HOME.queue().contains(HOME.queueRow(index)), "row " + index);
		}
		for (int index = 0; index < 2; index++) {
			assertTrue(HOME.queue().contains(HOME.queueButton(index)), "button " + index);
			assertTrue(last.bottom() <= HOME.queueButton(index).y());
		}
		assertFalse(overlap(HOME.queueButton(0), HOME.queueButton(1)));
	}

	@Test
	void theProjectPictureIsInsideItsBoxAndLeavesRoomForTheName() {
		assertTrue(HOME.project().contains(HOME.projectIcon()));
		assertTrue(HOME.project().right() - HOME.projectIcon().right() >= 60);
	}

	@Test
	void theHomeGeometryHasNoTabsOrToolbarAndTheBodyIsTheViewport() {
		ScreenGeometry geometry = ScreenGeometry.home(HOME);
		assertEquals(0, geometry.tabs().height());
		assertEquals(0, geometry.toolbar().height());
		assertEquals(geometry.header().bottom(), geometry.viewport().y());
		assertEquals(HOME.panel().bottom(), geometry.viewport().bottom());
		assertEquals(0, geometry.slotRegion().width());
	}

	private static boolean overlap(UiRect first, UiRect second) {
		return first.x() < second.right() && second.x() < first.right() && first.y() < second.bottom() && second.y() < first.bottom();
	}
}
