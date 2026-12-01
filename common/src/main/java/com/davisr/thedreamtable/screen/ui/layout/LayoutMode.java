package com.davisr.thedreamtable.screen.ui.layout;

public enum LayoutMode {
	COMPACT(196),
	WIDE(384),
	/** The side menu window, sized by {@link MenuLayout}; its pages are as wide as the wide layout. */
	MENU(384);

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
