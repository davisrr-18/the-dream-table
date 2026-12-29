package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Farm Info shares id 21 with the removed Alerts page, so it is saved as My Farms' work page. How It Works on My
 * Schematics is saved as My Schematics, and How It Works on a finished farm as that farm's page. Every other page saves
 * as it is.
 */
class SavedPageTest {
	@Test
	void farmInfoIsSavedAsTheWorkPage() {
		assertEquals(DreamTableScreenHandler.PAGE_WORK, TableSession.savedPage(DreamTableScreenHandler.PAGE_FARM_INFO));
	}

	@Test
	void schemesHelpIsSavedAsMySchematics() {
		assertEquals(DreamTableScreenHandler.PAGE_SCHEMES, TableSession.savedPage(DreamTableScreenHandler.PAGE_SCHEMES_HELP));
	}

	@Test
	void aFinishedFarmsHelpIsSavedAsTheFarmPage() {
		assertEquals(DreamTableScreenHandler.PAGE_FARM, TableSession.savedPage(DreamTableScreenHandler.PAGE_MY_FARM_INFO));
		assertEquals(DreamTableScreenHandler.PAGE_FARM, TableSession.savedPage(DreamTableScreenHandler.PAGE_FARM_CONTROLS));
	}

	@Test
	void swapPresetsIsSavedAsMaterials() {
		assertEquals(DreamTableScreenHandler.PAGE_MATERIALS, TableSession.savedPage(DreamTableScreenHandler.PAGE_SWAP_PRESETS));
	}

	@Test
	void coopIsSavedAsOptions() {
		assertEquals(DreamTableScreenHandler.PAGE_OPTIONS, TableSession.savedPage(DreamTableScreenHandler.PAGE_COOP));
	}

	@Test
	void everyOtherPageIsSavedAsItIs() {
		IntStream.rangeClosed(0, 40)
				.filter(page -> page != DreamTableScreenHandler.PAGE_FARM_INFO && page != DreamTableScreenHandler.PAGE_SCHEMES_HELP
						&& page != DreamTableScreenHandler.PAGE_MY_FARM_INFO && page != DreamTableScreenHandler.PAGE_FARM_CONTROLS
						&& page != DreamTableScreenHandler.PAGE_SWAP_PRESETS && page != DreamTableScreenHandler.PAGE_COOP)
				.forEach(page -> assertEquals(page, TableSession.savedPage(page), "page " + page));
	}
}
