package com.davisr.thedreamtable.screen.page;

import java.util.Map;

import static com.davisr.thedreamtable.screen.DreamTableScreenHandler.*;
import static com.davisr.thedreamtable.screen.page.PrimaryTab.BUILD;
import static com.davisr.thedreamtable.screen.page.PrimaryTab.FARMS;
import static com.davisr.thedreamtable.screen.page.PrimaryTab.SCHEMATICS;
import static com.davisr.thedreamtable.screen.page.PrimaryTab.SETTINGS;

public final class PageRoutes {
	public static final int NO_PARENT = -1;
	public static final int CATEGORY_PAGE_COUNT = 6;

	/**
	 * A page's tab, its parent, the button the screen presses to go there (Escape or Back; unused for a root) and whether
	 * it shows the search box.
	 */
	private record Route(PrimaryTab tab, int parent, int back, boolean searches) {
	}

	private static final Route CATEGORY = new Route(BUILD, PAGE_SELECT, BUTTON_CATEGORY_BACK, false);
	private static final Map<Integer, Route> ROUTES = Map.ofEntries(
			route(PAGE_SELECT, BUILD, NO_PARENT, 0, false),
			route(PAGE_WORK, BUILD, PAGE_SELECT, BUTTON_MENU, false),
			route(PAGE_REQUIREMENTS, BUILD, PAGE_WORK, BUTTON_BACK, false),
			route(PAGE_MATERIALS, BUILD, PAGE_WORK, BUTTON_MATERIALS_BACK, false),
			route(PAGE_SWAP, BUILD, PAGE_MATERIALS, BUTTON_SWAP_BACK, true),
			route(PAGE_SWAP_PRESETS, BUILD, PAGE_MATERIALS, BUTTON_SWAP_PRESETS_BACK, false),
			route(PAGE_FARM_INFO, BUILD, PAGE_WORK, BUTTON_FARM_INFO_BACK, false),
			route(PAGE_SCHEMES, SCHEMATICS, NO_PARENT, 0, true),
			route(PAGE_SCHEMES_HELP, SCHEMATICS, PAGE_SCHEMES, BUTTON_SCHEMES_HELP_BACK, false),
			route(PAGE_OPTIONS, SETTINGS, NO_PARENT, 0, false),
			route(PAGE_SPEED, SETTINGS, PAGE_OPTIONS, BUTTON_SPEED_BACK, false),
			route(PAGE_COOP, SETTINGS, PAGE_OPTIONS, BUTTON_COOP_BACK, false),
			route(PAGE_LOADED, FARMS, NO_PARENT, 0, true),
			route(PAGE_FARM, FARMS, PAGE_LOADED, BUTTON_FARM_BACK, false),
			route(PAGE_MY_FARM_INFO, FARMS, PAGE_FARM, BUTTON_FARM_OPEN, false),
			route(PAGE_FARM_CONTROLS, FARMS, PAGE_FARM, BUTTON_FARM_OPEN, false));

	private PageRoutes() {
	}

	private static Map.Entry<Integer, Route> route(int page, PrimaryTab tab, int parent, int back, boolean searches) {
		return Map.entry(page, new Route(tab, parent, back, searches));
	}

	/** The route of a registered page; null for any other. */
	private static Route route(int page) {
		return category(page) ? CATEGORY : ROUTES.get(page);
	}

	public static PrimaryTab tabFor(int page) {
		Route route = route(page);
		if (route == null) {
			throw new IllegalArgumentException("Unregistered page: " + page);
		}
		return route.tab();
	}

	/** The page a tab opens. Build always opens the first page, whose top card goes back to the table's project. */
	public static int rootFor(PrimaryTab tab) {
		return switch (tab) {
			case BUILD -> PAGE_SELECT;
			case FARMS -> PAGE_LOADED;
			case SCHEMATICS -> PAGE_SCHEMES;
			case SETTINGS -> PAGE_OPTIONS;
		};
	}

	public static int parentOf(int page) {
		Route route = route(page);
		return route == null ? NO_PARENT : route.parent();
	}

	/** The button that goes from this page to its parent; only for a page that has one. */
	public static int backButton(int page) {
		Route route = route(page);
		if (route == null || route.parent() == NO_PARENT) {
			throw new IllegalStateException("No back button for page " + page);
		}
		return route.back();
	}

	public static boolean isRoot(int page) {
		Route route = route(page);
		return route != null && route.parent() == NO_PARENT;
	}

	/** Whether the page shows the search box. */
	public static boolean searches(int page) {
		Route route = route(page);
		return route != null && route.searches();
	}

	/**
	 * Whether the search text is kept when {@code to} opens after {@code from}: only on the way back from a farm's page
	 * to My Farms, so the list shows the same filtered farms. Every other searching page starts empty.
	 */
	public static boolean keepsSearch(int from, int to) {
		return searches(to) && parentOf(from) == to;
	}

	private static boolean category(int page) {
		return page >= PAGE_CATEGORY && page < PAGE_CATEGORY + CATEGORY_PAGE_COUNT;
	}
}
