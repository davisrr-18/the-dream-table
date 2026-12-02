package com.davisr.thedreamtable.screen.page;

/** The words and numbers the home page's project box shows, apart from the drawing so tests can read them. */
final class HomePageText {
	private HomePageText() {
	}

	static boolean hasProject(String farm) {
		return farm != null && !farm.isEmpty();
	}

	/** The language key, under {@code gui.the_dream_table.}, of the short state a build phase shows. */
	static String stateKey(int phase) {
		return switch (phase) {
			case ProjectState.BUILDING -> "home.state_building";
			case ProjectState.PAUSED -> "home.state_paused";
			case ProjectState.WAITING -> "home.state_waiting";
			case ProjectState.BLOCKED -> "home.state_blocked";
			case ProjectState.DONE -> "done_short";
			default -> "home.state_open";
		};
	}

	/** Whole percent of blocks placed, kept between 0 and 100; 0 when the build has no blocks. */
	static int percent(int built, int total) {
		return total <= 0 ? 0 : Math.min(100, Math.max(0, built * 100 / total));
	}
}
