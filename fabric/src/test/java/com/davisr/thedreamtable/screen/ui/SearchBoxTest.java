package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.screen.page.PageRoutes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.davisr.thedreamtable.screen.DreamTableScreenHandler.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SearchBoxTest {
	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	@Test
	void theMyFarmsSearchSurvivesAVisitToAFarmsPage() {
		SearchBox search = new SearchBox(null, "", () -> {
		});
		search.sync(PAGE_LOADED, true, PageRoutes::keepsSearch);
		search.widget().setText("iron");

		search.sync(PAGE_FARM, false, PageRoutes::keepsSearch);
		search.sync(PAGE_MY_FARM_INFO, false, PageRoutes::keepsSearch);
		search.sync(PAGE_FARM, false, PageRoutes::keepsSearch);
		search.sync(PAGE_FARM_CONTROLS, false, PageRoutes::keepsSearch);
		search.sync(PAGE_FARM, false, PageRoutes::keepsSearch);
		search.sync(PAGE_LOADED, true, PageRoutes::keepsSearch);

		assertEquals("iron", search.text());
	}

	@Test
	void anotherSearchingPageStillStartsEmpty() {
		SearchBox search = new SearchBox(null, "", () -> {
		});
		search.sync(PAGE_LOADED, true, PageRoutes::keepsSearch);
		search.widget().setText("iron");

		search.sync(PAGE_SWAP, true, PageRoutes::keepsSearch);
		assertEquals("", search.text());

		search.widget().setText("oak");
		search.sync(PAGE_OPTIONS, false, PageRoutes::keepsSearch);
		search.sync(PAGE_LOADED, true, PageRoutes::keepsSearch);
		assertEquals("", search.text());
	}
}
