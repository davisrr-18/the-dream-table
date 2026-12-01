package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.FarmOptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.davisr.thedreamtable.screen.DreamTableScreenHandler.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageRoutesTest {
	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	@Test
	void categoryRouteCountTracksTheFarmCategoryEnum() {
		assertEquals(FarmOptions.Category.values().length, PageRoutes.CATEGORY_PAGE_COUNT);
	}

	@Test
	void classifiesEveryExistingPage() {
		assertEquals(PrimaryTab.BUILD, PageRoutes.tabFor(PAGE_SELECT));
		assertEquals(PrimaryTab.BUILD, PageRoutes.tabFor(PAGE_WORK));
		assertEquals(PrimaryTab.BUILD, PageRoutes.tabFor(PAGE_REQUIREMENTS));
		assertEquals(PrimaryTab.SCHEMATICS, PageRoutes.tabFor(PAGE_SCHEMES));
		assertEquals(PrimaryTab.SETTINGS, PageRoutes.tabFor(PAGE_OPTIONS));
		assertEquals(PrimaryTab.BUILD, PageRoutes.tabFor(PAGE_MATERIALS));
		assertEquals(PrimaryTab.BUILD, PageRoutes.tabFor(PAGE_SWAP));
		assertEquals(PrimaryTab.SETTINGS, PageRoutes.tabFor(PAGE_SPEED));
		assertEquals(PrimaryTab.FARMS, PageRoutes.tabFor(PAGE_LOADED));
		assertEquals(PrimaryTab.FARMS, PageRoutes.tabFor(PAGE_FARM));
		assertEquals(PrimaryTab.BUILD, PageRoutes.tabFor(PAGE_FARM_INFO));
		assertEquals(PrimaryTab.FARMS, PageRoutes.tabFor(PAGE_MY_FARM_INFO));
		assertEquals(PrimaryTab.SCHEMATICS, PageRoutes.tabFor(PAGE_SCHEMES_HELP));
		assertEquals(PrimaryTab.BUILD, PageRoutes.tabFor(PAGE_FARMS_HUB));
		assertEquals(PrimaryTab.QUEUE, PageRoutes.tabFor(PAGE_QUEUE));
		assertEquals(PAGE_QUEUE, PageRoutes.rootFor(PrimaryTab.QUEUE));
		assertEquals(PAGE_SELECT, PageRoutes.parentOf(PAGE_FARMS_HUB));
		assertEquals(PAGE_SELECT, PageRoutes.parentOf(PAGE_QUEUE));
		for (int index = 0; index < PageRoutes.CATEGORY_PAGE_COUNT; index++) {
			assertEquals(PrimaryTab.BUILD, PageRoutes.tabFor(PAGE_CATEGORY + index));
		}
	}

	@Test
	void resolvesPrimaryRoots() {
		assertEquals(PAGE_SELECT, PageRoutes.rootFor(PrimaryTab.BUILD));
		assertEquals(PAGE_SELECT, PageRoutes.rootFor(PrimaryTab.BUILD), "with a project open too: its card on that page opens it");
		assertEquals(PAGE_LOADED, PageRoutes.rootFor(PrimaryTab.FARMS));
		assertEquals(PAGE_SCHEMES, PageRoutes.rootFor(PrimaryTab.SCHEMATICS));
		assertEquals(PAGE_OPTIONS, PageRoutes.rootFor(PrimaryTab.SETTINGS));
	}

	@Test
	void resolvesOneDeterministicParentLevel() {
		assertEquals(PAGE_SELECT, PageRoutes.parentOf(PAGE_WORK));
		assertEquals(PAGE_WORK, PageRoutes.parentOf(PAGE_REQUIREMENTS));
		assertEquals(PAGE_WORK, PageRoutes.parentOf(PAGE_MATERIALS));
		assertEquals(PAGE_WORK, PageRoutes.parentOf(PAGE_FARM_INFO));
		assertEquals(PAGE_FARM, PageRoutes.parentOf(PAGE_MY_FARM_INFO));
		assertEquals(PAGE_SCHEMES, PageRoutes.parentOf(PAGE_SCHEMES_HELP));
		assertEquals(PAGE_MATERIALS, PageRoutes.parentOf(PAGE_SWAP));
		assertEquals(PAGE_OPTIONS, PageRoutes.parentOf(PAGE_SPEED));
		assertEquals(PAGE_LOADED, PageRoutes.parentOf(PAGE_FARM));
		for (int index = 0; index < PageRoutes.CATEGORY_PAGE_COUNT; index++) {
			assertEquals(PAGE_SELECT, PageRoutes.parentOf(PAGE_CATEGORY + index));
		}
	}

	@Test
	void theSideMenusFarmCategoriesGoBackToTheFarmsPage() {
		int smelters = PAGE_CATEGORY + FarmOptions.Category.SMELTERS.ordinal();
		assertEquals(PAGE_FARMS_HUB, PageRoutes.parentOf(PAGE_CATEGORY, true));
		assertEquals(PAGE_SELECT, PageRoutes.parentOf(PAGE_CATEGORY, false), "the top layouts have no Farms page");
		assertEquals(PAGE_SELECT, PageRoutes.parentOf(smelters, true), "Utilities opens Smelters from home");
		assertEquals(BUTTON_FARMS_HUB, CategoryPage.backButton(PAGE_FARMS_HUB));
		assertEquals(BUTTON_CATEGORY_BACK, CategoryPage.backButton(PAGE_SELECT));
	}

	@Test
	void identifiesOnlyPrimaryRootsAsRoots() {
		assertTrue(PageRoutes.isRoot(PAGE_SELECT));
		assertTrue(PageRoutes.isRoot(PAGE_SCHEMES));
		assertTrue(PageRoutes.isRoot(PAGE_OPTIONS));
		assertTrue(PageRoutes.isRoot(PAGE_LOADED));
		assertFalse(PageRoutes.isRoot(PAGE_WORK));
		assertFalse(PageRoutes.isRoot(PAGE_FARM));
		assertFalse(PageRoutes.isRoot(PAGE_FARM_INFO));
		assertFalse(PageRoutes.isRoot(PAGE_SCHEMES_HELP));
	}

	@Test
	void rejectsUnregisteredPagesInsteadOfSilentlyChoosingATab() {
		assertThrows(IllegalArgumentException.class, () -> PageRoutes.tabFor(999));
	}
}
