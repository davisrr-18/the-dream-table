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
		assertEquals(PrimaryTab.BUILD, PageRoutes.tabFor(PAGE_SWAP_PRESETS));
		assertEquals(PrimaryTab.SETTINGS, PageRoutes.tabFor(PAGE_SPEED));
		assertEquals(PrimaryTab.SETTINGS, PageRoutes.tabFor(PAGE_COOP));
		assertEquals(PrimaryTab.FARMS, PageRoutes.tabFor(PAGE_LOADED));
		assertEquals(PrimaryTab.FARMS, PageRoutes.tabFor(PAGE_FARM));
		assertEquals(PrimaryTab.BUILD, PageRoutes.tabFor(PAGE_FARM_INFO));
		assertEquals(PrimaryTab.FARMS, PageRoutes.tabFor(PAGE_MY_FARM_INFO));
		assertEquals(PrimaryTab.FARMS, PageRoutes.tabFor(PAGE_FARM_CONTROLS));
		assertEquals(PrimaryTab.SCHEMATICS, PageRoutes.tabFor(PAGE_SCHEMES_HELP));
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
		assertEquals(PAGE_FARM, PageRoutes.parentOf(PAGE_FARM_CONTROLS));
		assertEquals(BUTTON_FARM_OPEN, PageRoutes.backButton(PAGE_FARM_CONTROLS));
		assertEquals(PAGE_SCHEMES, PageRoutes.parentOf(PAGE_SCHEMES_HELP));
		assertEquals(PAGE_MATERIALS, PageRoutes.parentOf(PAGE_SWAP));
		assertEquals(PAGE_MATERIALS, PageRoutes.parentOf(PAGE_SWAP_PRESETS));
		assertEquals(BUTTON_SWAP_PRESETS_BACK, PageRoutes.backButton(PAGE_SWAP_PRESETS));
		assertTrue(PageRoutes.searches(PAGE_SCHEMES));
		assertTrue(PageRoutes.keepsSearch(PAGE_SCHEMES_HELP, PAGE_SCHEMES));
		assertEquals(PAGE_OPTIONS, PageRoutes.parentOf(PAGE_SPEED));
		assertEquals(PAGE_OPTIONS, PageRoutes.parentOf(PAGE_COOP));
		assertEquals(BUTTON_COOP_BACK, PageRoutes.backButton(PAGE_COOP));
		assertEquals(PAGE_LOADED, PageRoutes.parentOf(PAGE_FARM));
		for (int index = 0; index < PageRoutes.CATEGORY_PAGE_COUNT; index++) {
			assertEquals(PAGE_SELECT, PageRoutes.parentOf(PAGE_CATEGORY + index));
		}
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
		assertFalse(PageRoutes.isRoot(PAGE_FARM_CONTROLS));
		assertFalse(PageRoutes.isRoot(PAGE_SCHEMES_HELP));
	}

	@Test
	void rejectsUnregisteredPagesInsteadOfSilentlyChoosingATab() {
		assertThrows(IllegalArgumentException.class, () -> PageRoutes.tabFor(999));
	}
}
