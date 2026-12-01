package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.FarmOptions;

import static com.davisr.thedreamtable.screen.DreamTableScreenHandler.*;

public final class PageRoutes {
	public static final int NO_PARENT = -1;
	public static final int CATEGORY_PAGE_COUNT = 4;

	private PageRoutes() {
	}

	public static PrimaryTab tabFor(int page) {
		if (category(page)) {
			return PrimaryTab.BUILD;
		}
		return switch (page) {
			case PAGE_SELECT, PAGE_WORK, PAGE_REQUIREMENTS, PAGE_MATERIALS, PAGE_SWAP, PAGE_FARM_INFO, PAGE_FARMS_HUB -> PrimaryTab.BUILD;
			case PAGE_QUEUE -> PrimaryTab.QUEUE;
			case PAGE_SCHEMES, PAGE_SCHEMES_HELP -> PrimaryTab.SCHEMATICS;
			case PAGE_OPTIONS, PAGE_SPEED -> PrimaryTab.SETTINGS;
			case PAGE_LOADED, PAGE_FARM, PAGE_MY_FARM_INFO -> PrimaryTab.FARMS;
			default -> throw new IllegalArgumentException("Unregistered page: " + page);
		};
	}

	/** The page a tab opens. Build always opens the first page, whose top card goes back to the table's project. */
	public static int rootFor(PrimaryTab tab) {
		return switch (tab) {
			case BUILD -> PAGE_SELECT;
			case FARMS -> PAGE_LOADED;
			case SCHEMATICS -> PAGE_SCHEMES;
			case SETTINGS -> PAGE_OPTIONS;
			case QUEUE -> PAGE_QUEUE;
			case CAPTURE -> throw new IllegalArgumentException("Capture opens no page");
		};
	}

	/** The parent in the layout shown: the side menu window has a Farms page between home and the farm categories. */
	public static int parentOf(int page, boolean sideMenu) {
		boolean farms = category(page) && page - PAGE_CATEGORY != FarmOptions.Category.SMELTERS.ordinal();
		return sideMenu && farms ? PAGE_FARMS_HUB : parentOf(page);
	}

	public static int parentOf(int page) {
		if (category(page)) {
			return PAGE_SELECT;
		}
		return switch (page) {
			case PAGE_WORK -> PAGE_SELECT;
			case PAGE_REQUIREMENTS, PAGE_MATERIALS, PAGE_FARM_INFO -> PAGE_WORK;
			case PAGE_SWAP -> PAGE_MATERIALS;
			case PAGE_SPEED -> PAGE_OPTIONS;
			case PAGE_FARM -> PAGE_LOADED;
			case PAGE_MY_FARM_INFO -> PAGE_FARM;
			case PAGE_SCHEMES_HELP -> PAGE_SCHEMES;
			case PAGE_FARMS_HUB, PAGE_QUEUE -> PAGE_SELECT;
			default -> NO_PARENT;
		};
	}

	public static boolean isRoot(int page) {
		return page == PAGE_SELECT || page == PAGE_QUEUE || page == PAGE_LOADED || page == PAGE_SCHEMES || page == PAGE_OPTIONS;
	}

	private static boolean category(int page) {
		return page >= PAGE_CATEGORY && page < PAGE_CATEGORY + CATEGORY_PAGE_COUNT;
	}
}
