package com.davisr.thedreamtable.screen.page;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HomePageTextTest {
	@Test
	void aProjectIsAnyNonEmptyFarmId() {
		assertTrue(HomePageText.hasProject("chicken"));
		assertFalse(HomePageText.hasProject(""));
		assertFalse(HomePageText.hasProject(null));
	}

	@Test
	void everyBuildPhaseHasAShortState() {
		assertEquals("home.state_building", HomePageText.stateKey(ProjectState.BUILDING));
		assertEquals("home.state_paused", HomePageText.stateKey(ProjectState.PAUSED));
		assertEquals("home.state_waiting", HomePageText.stateKey(ProjectState.WAITING));
		assertEquals("home.state_blocked", HomePageText.stateKey(ProjectState.BLOCKED));
		assertEquals("done_short", HomePageText.stateKey(ProjectState.DONE));
		assertEquals("home.state_open", HomePageText.stateKey(ProjectState.IDLE));
	}

	@Test
	void thePercentStaysBetweenZeroAndAHundred() {
		assertEquals(0, HomePageText.percent(5, 0));
		assertEquals(64, HomePageText.percent(64, 100));
		assertEquals(33, HomePageText.percent(1, 3));
		assertEquals(100, HomePageText.percent(120, 100));
		assertEquals(0, HomePageText.percent(-4, 100));
	}
}
