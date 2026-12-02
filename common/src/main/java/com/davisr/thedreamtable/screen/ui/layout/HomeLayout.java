package com.davisr.thedreamtable.screen.ui.layout;

/**
 * Where everything sits on the Build home page: a side menu and four boxes under the header. Positions are in GUI pixels
 * from the panel's top-left corner, so the page and its tests share one source. The window is a fixed
 * {@link #WIDTH} by {@link ScreenGeometry#PANEL_HEIGHT}; a screen too small for it uses the plain first page.
 */
public record HomeLayout(int x, int y) {
	public static final int WIDTH = 480;
	/** Gap between the panel's edge and the side menu, and between the boxes and the right edge (the scrollbar gutter). */
	public static final int MARGIN = 12;
	public static final int ITEMS = 6;
	public static final int SIDE_WIDTH = 110;
	public static final int ITEM_HEIGHT = 26;
	public static final int ITEM_GAP = 3;
	public static final int GAP = 6;
	public static final int HEADING = 16;
	public static final int QUEUE_ROWS = 3;

	private static final int TOP = ScreenGeometry.HEADER_HEIGHT + 8;
	private static final int BOX_X = MARGIN + SIDE_WIDTH + 8;
	private static final int PROJECT_WIDTH = 132;
	private static final int FIRST_ROW = 70;
	private static final int SECOND_ROW = 124;
	private static final int CHOOSE_WIDTH = 176;
	private static final int ACTION_WIDTH = 93;
	private static final int ACTION_HEIGHT = 22;
	private static final int HERO_WIDTH = 79;
	private static final int QUEUE_ROW = 24;
	private static final int BUTTON_HEIGHT = 20;

	/** Whether a screen this big has room for the window: all its width (a 1080p screen at GUI scale 4 is exactly that wide) and its height with a margin. */
	public static boolean fits(int screenWidth, int screenHeight) {
		return screenWidth >= WIDTH
				&& screenHeight >= ScreenGeometry.PANEL_HEIGHT + ScreenGeometry.SCREEN_MARGIN * 2;
	}

	/** The window centered on the screen. */
	public static HomeLayout centered(int screenWidth, int screenHeight) {
		return new HomeLayout((screenWidth - WIDTH) / 2, (screenHeight - ScreenGeometry.PANEL_HEIGHT) / 2);
	}

	public UiRect panel() {
		return new UiRect(x, y, WIDTH, ScreenGeometry.PANEL_HEIGHT);
	}

	/** The picture of the table at the left of the header, drawn at twice its size. */
	public UiRect logo() {
		return new UiRect(x + MARGIN, y + 3, 32, 32);
	}

	/** The title's left edge. */
	public int titleX() {
		return x + MARGIN + 40;
	}

	public UiRect gear() {
		return new UiRect(x + WIDTH - MARGIN - 22, y + 8, 22, 22);
	}

	public UiRect item(int index) {
		return new UiRect(x + MARGIN, y + TOP + index * (ITEM_HEIGHT + ITEM_GAP), SIDE_WIDTH, ITEM_HEIGHT);
	}

	/** The left edge and baseline of the version under the side menu. */
	public UiRect version() {
		return new UiRect(x + MARGIN + 2, y + ScreenGeometry.PANEL_HEIGHT - 26, SIDE_WIDTH, 10);
	}

	public UiRect project() {
		return new UiRect(x + BOX_X, y + TOP, PROJECT_WIDTH, FIRST_ROW);
	}

	/** The project's picture box, left of its name. */
	public UiRect projectIcon() {
		UiRect box = project();
		return new UiRect(box.x() + 5, box.y() + HEADING + 4, 40, 40);
	}

	public UiRect actions() {
		int left = x + BOX_X + PROJECT_WIDTH + GAP;
		return new UiRect(left, y + TOP, x + WIDTH - MARGIN - left, FIRST_ROW);
	}

	/** The four quick actions, two by two. */
	public UiRect action(int index) {
		UiRect box = actions();
		return new UiRect(box.x() + 5 + index % 2 * (ACTION_WIDTH + 4), box.y() + HEADING + index / 2 * (ACTION_HEIGHT + 4), ACTION_WIDTH, ACTION_HEIGHT);
	}

	public UiRect choose() {
		return new UiRect(x + BOX_X, y + TOP + FIRST_ROW + GAP, CHOOSE_WIDTH, SECOND_ROW);
	}

	/** The two big choices: 0 is Farms, 1 is Utilities. */
	public UiRect hero(int index) {
		UiRect box = choose();
		return new UiRect(box.x() + 6 + index * (HERO_WIDTH + GAP), box.y() + HEADING + 2, HERO_WIDTH, SECOND_ROW - HEADING - 8);
	}

	public UiRect queue() {
		int left = x + BOX_X + CHOOSE_WIDTH + GAP;
		return new UiRect(left, y + TOP + FIRST_ROW + GAP, x + WIDTH - MARGIN - left, SECOND_ROW);
	}

	public UiRect queueRow(int index) {
		UiRect box = queue();
		return new UiRect(box.x() + 6, box.y() + HEADING + 2 + index * (QUEUE_ROW + 2), box.width() - 12, QUEUE_ROW);
	}

	/** The two buttons under the queue: 0 clears it, 1 opens its page. */
	public UiRect queueButton(int index) {
		UiRect box = queue();
		int width = (box.width() - 12 - 4) / 2;
		return new UiRect(box.x() + 6 + index * (width + 4), box.bottom() - 6 - BUTTON_HEIGHT, width, BUTTON_HEIGHT);
	}
}
