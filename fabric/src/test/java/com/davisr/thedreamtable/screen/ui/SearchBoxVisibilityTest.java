package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.GameSetup;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchBoxVisibilityTest {
	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	/** My Builds learns that its list is empty only after the page opened. */
	@Test
	void hidesAndShowsAgainOnTheSamePage() {
		SearchBox box = new SearchBox(null, "", () -> { });
		box.sync(1, true, (from, to) -> false);
		assertFalse(box.sync(1, false, (from, to) -> false));
		assertFalse(box.visible());
		box.sync(1, true, (from, to) -> false);
		assertTrue(box.visible());
	}
}
