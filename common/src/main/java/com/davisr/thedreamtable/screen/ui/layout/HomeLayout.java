package com.davisr.thedreamtable.screen.ui.layout;

/**
 * Where everything sits on the Build home page: a side menu and four boxes under the header. Positions are in GUI pixels
 * from the panel's top-left corner, so the page and its tests share one source. The window is a fixed
 * {@link #WIDTH} by {@link #HEIGHT}, with room between its parts; a screen too small for it uses the plain first page.
 */
public record HomeLayout(int x, int y) {
	public static final int WIDTH = 576;
	public static final int HEIGHT = 312;
	public static final int HEADER = 46;
	/** Gap between the panel's edge and the side menu, and between the boxes and the right edge (the scrollbar gutter is 12). */
	public static final int MARGIN = 16;
	public static final int ITEMS = 6;
	public static final int SIDE_WIDTH = 124;
	public static final int ITEM_HEIGHT = 32;
	public static final int ITEM_GAP = 6;
	/** Gap between two boxes side by side, and between the two rows. */
	public static final int GAP = 10;
	public static final int ROW_GAP = 12;
	/** Room a box's name takes at its top. */
	public static final int HEADING = 22;
	public static final int QUEUE_ROWS = 3;
	/** Space inside a box, around what it holds. */
	public static final int PAD = 8;

	private static final int TOP = HEADER + 10;
	private static final int BOX_X = MARGIN + SIDE_WIDTH + 14;
	private static final int BOX_RIGHT = WIDTH - MARGIN;
	private static final int FIRST_ROW = 88;
	private static final int SECOND_ROW = 144;
	private static final int ACTIONS_WIDTH = 238;
	private static final int ACTION_WIDTH = 108;
	private static final int ACTION_HEIGHT = 26;
	private static final int ACTION_GAP = 6;
	private static final int CHOOSE_WIDTH = 214;
	private static final int QUEUE_ROW = 24;
	private static final int QUEUE_ROW_GAP = 3;
	private static final int BUTTON_HEIGHT = 22;
	private static final int LOGO = 32;

	/** Whether a screen this big has room for the window: all its width, and its height with a margin. */
	public static boolean fits(int screenWidth, int screenHeight) {
		return screenWidth >= WIDTH && screenHeight >= HEIGHT + ScreenGeometry.SCREEN_MARGIN * 2;
	}

	/** The window centered on the screen. */
	public static HomeLayout centered(int screenWidth, int screenHeight) {
		return new HomeLayout((screenWidth - WIDTH) / 2, (screenHeight - HEIGHT) / 2);
	}

	public UiRect panel() {
		return new UiRect(x, y, WIDTH, HEIGHT);
	}

	/** The picture of the table at the top left of the header, drawn at twice its size. */
	public UiRect logo() {
		return new UiRect(x + 8, y + 3, LOGO, LOGO);
	}

	/** The title's left edge, a little right of the picture. */
	public int titleX() {
		return logo().right() + 14;
	}

	/** The top of the title's line, so the line is centered on the picture. */
	public int titleY() {
		return logo().y() + (LOGO - 8) / 2;
	}

	public UiRect gear() {
		return new UiRect(x + WIDTH - MARGIN - 24, logo().y() + (LOGO - 24) / 2, 24, 24);
	}

	public UiRect item(int index) {
		return new UiRect(x + MARGIN, y + TOP + index * (ITEM_HEIGHT + ITEM_GAP), SIDE_WIDTH, ITEM_HEIGHT);
	}

	/** The version under the side menu. */
	public UiRect version() {
		return new UiRect(x + MARGIN + 4, y + HEIGHT - 28, SIDE_WIDTH, 10);
	}

	public UiRect project() {
		return new UiRect(x + BOX_X, y + TOP, projectWidth(), FIRST_ROW);
	}

	/** The project's picture box, left of its name. */
	public UiRect projectIcon() {
		UiRect box = project();
		return new UiRect(box.x() + PAD, box.y() + HEADING + 4, 50, 50);
	}

	public UiRect actions() {
		return new UiRect(x + BOX_X + projectWidth() + GAP, y + TOP, ACTIONS_WIDTH, FIRST_ROW);
	}

	/** The four quick actions, two by two. */
	public UiRect action(int index) {
		UiRect box = actions();
		return new UiRect(box.x() + PAD + index % 2 * (ACTION_WIDTH + ACTION_GAP), box.y() + HEADING + index / 2 * (ACTION_HEIGHT + ACTION_GAP),
				ACTION_WIDTH, ACTION_HEIGHT);
	}

	public UiRect choose() {
		return new UiRect(x + BOX_X, y + TOP + FIRST_ROW + ROW_GAP, CHOOSE_WIDTH, SECOND_ROW);
	}

	/** The two big choices: 0 is Farms, 1 is Utilities. */
	public UiRect hero(int index) {
		UiRect box = choose();
		int width = (box.width() - PAD * 3) / 2;
		return new UiRect(box.x() + PAD + index * (width + PAD), box.y() + HEADING + 2, width, box.height() - HEADING - 2 - PAD - 2);
	}

	public UiRect queue() {
		int left = x + BOX_X + CHOOSE_WIDTH + GAP;
		return new UiRect(left, y + TOP + FIRST_ROW + ROW_GAP, x + BOX_RIGHT - left, SECOND_ROW);
	}

	public UiRect queueRow(int index) {
		UiRect box = queue();
		return new UiRect(box.x() + PAD, box.y() + HEADING + 2 + index * (QUEUE_ROW + QUEUE_ROW_GAP), box.width() - PAD * 2, QUEUE_ROW);
	}

	/** The two buttons under the queue: 0 clears it, 1 opens its page. */
	public UiRect queueButton(int index) {
		UiRect box = queue();
		int width = (box.width() - PAD * 2 - 6) / 2;
		return new UiRect(box.x() + PAD + index * (width + 6), box.bottom() - PAD - BUTTON_HEIGHT, width, BUTTON_HEIGHT);
	}

	private static int projectWidth() {
		return BOX_RIGHT - BOX_X - ACTIONS_WIDTH - GAP;
	}
}
