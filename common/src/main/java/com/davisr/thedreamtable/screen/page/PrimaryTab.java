package com.davisr.thedreamtable.screen.page;

/** The menu's entries, in the side menu's order. */
public enum PrimaryTab {
	BUILD,
	FARMS,
	SCHEMATICS,
	/** An action, not a page: it closes the menu and starts a capture. The side menu only. */
	CAPTURE,
	/** The side menu only. */
	QUEUE,
	SETTINGS;

	/** Whether the layouts with tabs on top have it too. */
	public boolean onTop() {
		return this != CAPTURE && this != QUEUE;
	}
}
