package com.davisr.thedreamtable.screen.ui.layout;

/**
 * The side menu window, in the coordinates of the approved design (841 by 446). The whole window is drawn in those units
 * and scaled to the screen; {@link #rect} turns a design rectangle into GUI pixels for hit testing.
 */
public record MenuLayout(int x, int y, float scale) {
	public static final int WIDTH = 841;
	public static final int HEIGHT = 446;
	/** Below this the old pages, which keep their own GUI size, no longer fit inside the window. */
	public static final float MIN_SCALE = 0.565F;

	public static boolean fits(int screenWidth, int screenHeight) {
		return screenWidth >= LayoutMode.MENU_BREAKPOINT && screenHeight - 4 >= HEIGHT * MIN_SCALE;
	}

	public static MenuLayout of(int screenWidth, int screenHeight) {
		// The share of the screen the design gives the window.
		float wanted = Math.min(0.876F * screenWidth / WIDTH, 0.9F * screenHeight / HEIGHT);
		float room = Math.min((screenWidth - 4.0F) / WIDTH, (screenHeight - 4.0F) / HEIGHT);
		float scale = Math.max(wanted, Math.min(MIN_SCALE, room));
		return new MenuLayout((screenWidth - Math.round(WIDTH * scale)) / 2, (screenHeight - Math.round(HEIGHT * scale)) / 2, scale);
	}

	public int size(int design) {
		return Math.round(design * scale);
	}

	/** A design rectangle on the screen. */
	public UiRect rect(int designX, int designY, int width, int height) {
		int left = size(designX);
		int top = size(designY);
		return new UiRect(x + left, y + top, size(designX + width) - left, size(designY + height) - top);
	}
}
