package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.Category;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FarmBrowserTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	private static List<String> ids(int filter, String query) {
		return FarmBrowser.shown(filter, query, FarmOptions.FarmOption::id).stream().map(FarmOptions.FarmOption::id).toList();
	}

	@Test
	void allFarmsLeaveTheSmeltersOut() {
		assertEquals(FarmOptions.ALL.size() - Category.SMELTERS.farms().size(), ids(FarmBrowser.ALL, "").size());
	}

	@Test
	void aFilterShowsItsCategoryAndTheSearchNarrowsIt() {
		assertEquals(Category.MOBS.farms().size(), ids(1 + Category.MOBS.ordinal(), "").size());
		assertEquals(List.of("chicken"), ids(FarmBrowser.ALL, " CHICK "));
		assertEquals(List.of(), ids(1 + Category.PLANTS.ordinal(), "chicken"));
	}

	@Test
	void thereIsAlwaysAPageAndAPartPageCounts() {
		assertEquals(1, FarmBrowser.pages(0, 6));
		assertEquals(1, FarmBrowser.pages(6, 6));
		assertEquals(3, FarmBrowser.pages(13, 6));
	}
}
