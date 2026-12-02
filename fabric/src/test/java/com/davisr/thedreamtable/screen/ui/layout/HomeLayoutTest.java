package com.davisr.thedreamtable.screen.ui.layout;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The home window's parts stay inside the area the viewport draws and clicks in, and none covers another, at every size. */
class HomeLayoutTest {
	/** A screen for each size the window takes: the base one, a middle one and the largest. */
	private static final int[][] SCREENS = {{576, 340}, {640, 360}, {960, 540}};
	private static final int[] PERCENTS = {100, 105, 120};

	private static HomeLayout at(int screen) {
		return HomeLayout.fitting(SCREENS[screen][0], SCREENS[screen][1]);
	}

	/** The viewport's content area: it stops 12 px short of the right edge (the scrollbar gutter) and 6 px above the bottom. */
	private static UiRect content(HomeLayout home) {
		UiRect view = ScreenGeometry.home(home).viewport();
		return new UiRect(view.x(), view.y(), view.width() - 12, view.height() - 6);
	}

	private static List<UiRect> boxes(HomeLayout home) {
		return List.of(home.project(), home.actions(), home.choose(), home.queue());
	}

	private interface Check {
		void run(HomeLayout home);
	}

	private static void atEverySize(Check check) {
		for (int screen = 0; screen < SCREENS.length; screen++) {
			check.run(at(screen));
		}
	}

	@Test
	void growsToTheLargestSizeTheScreenAllows() {
		for (int screen = 0; screen < SCREENS.length; screen++) {
			assertEquals(PERCENTS[screen], at(screen).percent(), "screen " + SCREENS[screen][0] + "x" + SCREENS[screen][1]);
		}
		assertEquals(120, HomeLayout.fitting(1920, 1080).percent(), "never past 120 percent");
	}

	@Test
	void fitsOnlyWhereTheBaseWindowAndItsMarginFit() {
		assertTrue(HomeLayout.fits(576, 340));
		assertTrue(HomeLayout.fits(640, 360), "a 1080p screen at GUI scale 3");
		assertFalse(HomeLayout.fits(575, 360));
		assertFalse(HomeLayout.fits(640, 339));
		assertNull(HomeLayout.fitting(480, 270), "a 1080p screen at GUI scale 4 keeps the plain first page");
		assertNotNull(HomeLayout.fitting(576, 340));
	}

	@Test
	void theWindowIsCenteredAndNeverLargerThanTheScreen() {
		for (int screen = 0; screen < SCREENS.length; screen++) {
			UiRect panel = at(screen).panel();
			assertTrue(panel.width() <= SCREENS[screen][0] && panel.height() + 8 <= SCREENS[screen][1]);
			assertEquals((SCREENS[screen][0] - panel.width()) / 2, panel.x());
			assertEquals((SCREENS[screen][1] - panel.height()) / 2, panel.y());
		}
		assertEquals(576, at(0).panel().width());
		assertEquals(332, at(0).panel().height());
	}

	@Test
	void everyPartIsInsideTheContentArea() {
		atEverySize(home -> {
			UiRect content = content(home);
			List<UiRect> parts = new ArrayList<>(boxes(home));
			for (int index = 0; index < HomeLayout.ITEMS; index++) {
				parts.add(home.item(index));
			}
			parts.add(home.version());
			for (UiRect part : parts) {
				assertTrue(content.contains(part), home.percent() + "%: " + part + " is outside " + content);
			}
		});
	}

	@Test
	void theTitleIsInsideTheHeaderAtTheLeftAndCenteredInIt() {
		atEverySize(home -> {
			UiRect header = ScreenGeometry.home(home).header();
			assertTrue(home.titleX() - home.panel().x() <= 20, "the title starts at the left");
			assertTrue(home.titleX() < header.right() / 2);
			assertEquals(header.y() + header.height() / 2, home.titleY() + 4, 1, "the title's line is centered in the header");
		});
	}

	@Test
	void boxesAndTheSideMenuDoNotOverlap() {
		atEverySize(home -> {
			List<UiRect> all = new ArrayList<>(boxes(home));
			UiRect side = home.item(0);
			side = new UiRect(side.x(), side.y(), side.width(), home.item(HomeLayout.ITEMS - 1).bottom() - side.y());
			all.add(side);
			all.add(home.version());
			for (int first = 0; first < all.size(); first++) {
				for (int second = first + 1; second < all.size(); second++) {
					assertFalse(overlap(all.get(first), all.get(second)), all.get(first) + " covers " + all.get(second));
				}
			}
		});
	}

	@Test
	void thePartsKeepRoomBetweenThemAndMoreOfItAsTheWindowGrows() {
		atEverySize(home -> {
			assertTrue(home.item(1).y() - home.item(0).bottom() >= 6, "side menu entries");
			assertTrue(home.choose().y() - home.project().bottom() >= 12, "rows");
			assertTrue(home.actions().x() - home.project().right() >= 10, "project and actions");
			assertTrue(home.queue().x() - home.choose().right() >= 10, "choices and queue");
			assertTrue(home.project().x() - home.item(0).right() >= 14, "side menu and boxes");
			assertTrue(home.action(2).y() - home.action(0).bottom() >= 6 && home.action(1).x() - home.action(0).right() >= 6, "quick actions");
		});
		assertTrue(at(2).item(1).y() - at(2).item(0).bottom() > at(0).item(1).y() - at(0).item(0).bottom());
		assertTrue(at(2).choose().y() - at(2).project().bottom() > at(0).choose().y() - at(0).project().bottom());
	}

	@Test
	void theVersionSitsInTheBottomLeftCornerBelowTheSideMenu() {
		atEverySize(home -> {
			UiRect version = home.version();
			assertTrue(version.x() - home.panel().x() <= 8, "next to the left border");
			assertTrue(home.panel().bottom() - version.bottom() <= 8, "next to the bottom border");
			assertTrue(version.y() >= home.item(HomeLayout.ITEMS - 1).bottom(), "below the last entry");
		});
	}

	@Test
	void sideItemsAreStackedWithoutOverlap() {
		atEverySize(home -> {
			for (int index = 1; index < HomeLayout.ITEMS; index++) {
				assertEquals(home.item(index - 1).bottom() + home.itemGap(), home.item(index).y());
			}
		});
	}

	@Test
	void quickActionsAreInsideTheirBoxAndApart() {
		atEverySize(home -> {
			for (int index = 0; index < 4; index++) {
				assertTrue(home.actions().contains(home.action(index)), "action " + index);
				for (int other = index + 1; other < 4; other++) {
					assertFalse(overlap(home.action(index), home.action(other)));
				}
			}
		});
	}

	@Test
	void aQuickActionIsWideEnoughForTheLongestLabel() {
		// "Requirements" is 66 px at the game's font; the page puts a 24 px icon 7 px from the edge, a 6 px gap and 4 px after the label.
		atEverySize(home -> assertTrue(home.action(0).width() >= 7 + 24 + 6 + 66 + 4, home.percent() + "%"));
	}

	@Test
	void aSideEntryIsWideEnoughForTheLongestLabel() {
		// "My Schematics" is 77 px; the icon is 24 px at 7 px, then a 7 px gap and 5 px after the label.
		atEverySize(home -> assertTrue(home.item(0).width() >= 7 + 24 + 7 + 77 + 5, home.percent() + "%"));
	}

	@Test
	void theButtonsAreBigEnoughForTheLargeIcons() {
		atEverySize(home -> {
			assertTrue(home.item(0).height() >= 24 + 8, "side entries");
			assertTrue(home.action(0).height() >= 24 + 8, "quick actions");
		});
	}

	@Test
	void theBigChoicesAreInsideTheirBoxAndApart() {
		atEverySize(home -> {
			assertTrue(home.choose().contains(home.hero(0)));
			assertTrue(home.choose().contains(home.hero(1)));
			assertFalse(overlap(home.hero(0), home.hero(1)));
		});
	}

	@Test
	void queueRowsAndButtonsAreInsideTheirBoxAndRowsEndAboveTheButtons() {
		atEverySize(home -> {
			UiRect last = home.queueRow(HomeLayout.QUEUE_ROWS - 1);
			for (int index = 0; index < HomeLayout.QUEUE_ROWS; index++) {
				assertTrue(home.queue().contains(home.queueRow(index)), "row " + index);
			}
			for (int index = 0; index < 2; index++) {
				assertTrue(home.queue().contains(home.queueButton(index)), "button " + index);
				assertTrue(last.bottom() <= home.queueButton(index).y());
			}
			assertFalse(overlap(home.queueButton(0), home.queueButton(1)));
		});
	}

	@Test
	void theProjectPictureAndBarRunToTheEndOfTheBoxAndStayInsideIt() {
		atEverySize(home -> {
			UiRect box = home.project();
			UiRect picture = home.projectPicture();
			UiRect bar = home.projectBar();
			assertTrue(box.contains(picture) && box.contains(bar));
			assertEquals(box.x() + home.pad(), picture.x(), "the picture starts one padding in");
			assertEquals(box.right() - home.pad(), picture.right(), "and ends one padding from the edge");
			assertEquals(picture.x(), bar.x());
			assertEquals(picture.right(), bar.right(), "the bar is as wide as the picture");
			assertTrue(bar.y() >= picture.bottom() + 6, "the bar is below the picture");
			assertEquals(box.bottom() - home.pad(), bar.bottom(), "the bar sits near the bottom of the box");
			assertTrue(picture.height() >= 52, "the picture box is tall enough for the mob with room round it");
			assertTrue(picture.width() - picture.height() >= 70, "room for the name beside the mob");
		});
	}

	@Test
	void theHomeGeometryHasNoTabsOrToolbarAndTheBodyIsTheViewport() {
		atEverySize(home -> {
			ScreenGeometry geometry = ScreenGeometry.home(home);
			assertEquals(0, geometry.tabs().height());
			assertEquals(0, geometry.toolbar().height());
			assertEquals(geometry.header().bottom(), geometry.viewport().y());
			assertEquals(home.panel().bottom(), geometry.viewport().bottom());
			assertEquals(0, geometry.slotRegion().width());
		});
	}

	@Test
	void theFarmsPagePartsAreInsideTheContentAreaBesideTheSideMenuAndApart() {
		assertEquals(40, at(0).farmsBack().width());
		assertEquals(22, at(0).farmsBack().height());
		assertEquals(28, at(0).farmsFilter(0).height());
		assertEquals(36, at(0).farmsPager(0).width());
		assertEquals(20, at(0).farmsPager(0).height());
		assertEquals(36, at(0).farmsPager(1).width());
		assertEquals(20, at(0).farmsPager(1).height());
		atEverySize(home -> {
			assertTrue(home.farmsPager(1).x() - home.farmsPager(0).right() >= 36, "room for page number");
			assertEquals(home.item(HomeLayout.ITEMS - 1).bottom(), home.farmCard(HomeLayout.FARMS_PER_PAGE - 1).bottom(), home.percent() + "%: last card bottom");
			assertTrue(home.farmsPager(0).y() > home.farmCard(HomeLayout.FARMS_PER_PAGE - 1).bottom(), home.percent() + "%: pager below cards");
			List<UiRect> parts = new ArrayList<>(List.of(home.farmsBack(), home.farmsSearch(), home.farmsPager(0), home.farmsPager(1)));
			for (int index = 0; index < HomeLayout.FARM_FILTERS; index++) {
				parts.add(home.farmsFilter(index));
			}
			for (int index = 0; index < HomeLayout.FARMS_PER_PAGE; index++) {
				parts.add(home.farmCard(index));
				// The name line and a 48 px item picture.
				assertTrue(home.farmCard(index).height() >= 18 + 48 + 5, home.percent() + "%: " + home.farmCard(index));
			}
			// "Resource Farms" is 80 px at the game's font.
			assertTrue(home.farmsFilter(0).width() >= 80 + 6);
			for (int first = 0; first < parts.size(); first++) {
				assertTrue(content(home).contains(parts.get(first)), home.percent() + "%: " + parts.get(first));
				assertTrue(parts.get(first).x() >= home.item(0).right(), "beside the side menu");
				for (int second = first + 1; second < parts.size(); second++) {
					assertFalse(overlap(parts.get(first), parts.get(second)), parts.get(first) + " covers " + parts.get(second));
				}
			}
		});
	}

	@Test
	void theWorkPagePartsAreInsideTheContentAreaBesideTheSideMenuAndApart() {
		assertEquals(5, HomeLayout.WORK_BUTTONS);
		atEverySize(home -> {
			int settingsBottom = home.item(HomeLayout.ITEMS - 1).bottom();
			assertEquals(settingsBottom, home.workButton(HomeLayout.WORK_BUTTONS - 1).bottom(), home.percent() + "%: last slot bottom");
			assertEquals(settingsBottom, home.workBuild().bottom(), home.percent() + "%: build button bottom");

			int textBottom = home.workRight().y() + (50 * home.percent() + 50) / 100;
			UiRect picture = home.workPicture(textBottom);
			int minPicture = (80 * home.percent() + 50) / 100;
			assertTrue(picture.height() >= minPicture, home.percent() + "%: picture height " + picture.height() + " < " + minPicture);

			List<UiRect> parts = new ArrayList<>(List.of(home.farmsBack(), picture, home.workBuild()));
			for (int index = 0; index < HomeLayout.WORK_BUTTONS; index++) {
				parts.add(home.workButton(index));
			}
			for (int first = 0; first < parts.size(); first++) {
				assertTrue(content(home).contains(parts.get(first)), home.percent() + "%: " + parts.get(first));
				assertTrue(parts.get(first).x() >= home.item(0).right(), "beside the side menu");
				for (int second = first + 1; second < parts.size(); second++) {
					assertFalse(overlap(parts.get(first), parts.get(second)), parts.get(first) + " covers " + parts.get(second));
				}
			}
		});
	}

	private static boolean overlap(UiRect first, UiRect second) {
		return first.x() < second.right() && second.x() < first.right() && first.y() < second.bottom() && second.y() < first.bottom();
	}
}
