package com.davisr.thedreamtable.screen.ui.layout;

public enum LayoutMode {
	COMPACT(196),
	WIDE(384),
	/** The menu stands at the left of the wide content. */
	MENU(ScreenGeometry.SIDEBAR_WIDTH + 384);

	public static final int WIDE_BREAKPOINT = 420;
	public static final int MENU_BREAKPOINT = 480;

	private final int panelWidth;

	LayoutMode(int panelWidth) {
		this.panelWidth = panelWidth;
	}

	public int panelWidth() {
		return panelWidth;
	}

	public static LayoutMode forWidth(int screenWidth) {
		return screenWidth < WIDE_BREAKPOINT ? COMPACT : screenWidth < MENU_BREAKPOINT ? WIDE : MENU;
	}
}
