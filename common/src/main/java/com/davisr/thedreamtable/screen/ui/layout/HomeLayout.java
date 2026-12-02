package com.davisr.thedreamtable.screen.ui.layout;

/**
 * Where everything sits on the Build home page: a side menu and four boxes under the header. Positions are in GUI pixels
 * from the panel's top-left corner, so the page and its tests share one source. The base window is {@link #WIDTH} by
 * {@link #HEIGHT}; where the screen has room, every distance grows by up to {@link #MAX_PERCENT} percent, which adds room
 * between the parts but keeps the text and the icons at their size. A screen too small for the base window uses the plain
 * first page.
 */
public record HomeLayout(int x, int y, int percent) {
	public static final int WIDTH = 576;
	public static final int HEIGHT = 332;
	public static final int MIN_PERCENT = 100;
	public static final int MAX_PERCENT = 120;
	private static final int STEP = 5;
	public static final int ITEMS = 6;
	public static final int QUEUE_ROWS = 3;

	private static final int FIRST_ROW = 104;
	private static final int SECOND_ROW = 148;
	private static final int ACTIONS_WIDTH = 246;
	private static final int CHOOSE_WIDTH = 214;

	/** The largest layout that fits a screen of this size with a 4 px margin below, or null when not even the base one does. */
	public static HomeLayout fitting(int screenWidth, int screenHeight) {
		for (int percent = MAX_PERCENT; percent >= MIN_PERCENT; percent -= STEP) {
			int width = scaled(WIDTH, percent);
			int height = scaled(HEIGHT, percent);
			if (screenWidth >= width && screenHeight >= height + ScreenGeometry.SCREEN_MARGIN * 2) {
				return new HomeLayout((screenWidth - width) / 2, (screenHeight - height) / 2, percent);
			}
		}
		return null;
	}

	public static boolean fits(int screenWidth, int screenHeight) {
		return fitting(screenWidth, screenHeight) != null;
	}

	private static int scaled(int value, int percent) {
		return (value * percent + 50) / 100;
	}

	/** A base distance grown by this layout's percentage. */
	private int s(int value) {
		return scaled(value, percent);
	}

	public UiRect panel() {
		return new UiRect(x, y, s(WIDTH), s(HEIGHT));
	}

	public int header() {
		return s(46);
	}

	/** Space inside a box, around what it holds. */
	public int pad() {
		return s(8);
	}

	/** Room a box's name takes at its top. */
	public int heading() {
		return s(22);
	}

	private int margin() {
		return s(16);
	}

	/** The title's left edge: the header holds only the name. */
	public int titleX() {
		return x + margin();
	}

	/** The top of the title's line, so the line is centered in the header. */
	public int titleY() {
		return y + (header() - 8) / 2;
	}

	public int itemGap() {
		return s(6);
	}

	public UiRect item(int index) {
		int height = s(36);
		return new UiRect(x + margin(), y + top() + index * (height + itemGap()), s(124), height);
	}

	/** The version, in the panel's bottom left corner next to its border, below the side menu. */
	public UiRect version() {
		return new UiRect(x + 7, panel().bottom() - 14, s(124), 8);
	}

	private int top() {
		return header() + s(10);
	}

	private int boxX() {
		return margin() + s(124) + s(14);
	}

	private int boxRight() {
		return s(WIDTH) - margin();
	}

	private int rowGap() {
		return s(12);
	}

	private int gap() {
		return s(10);
	}

	private int projectWidth() {
		return boxRight() - boxX() - s(ACTIONS_WIDTH) - gap();
	}

	public UiRect project() {
		return new UiRect(x + boxX(), y + top(), projectWidth(), s(FIRST_ROW));
	}

	/** The project's picture box: from one edge of the project box to the other, the mob on its left and the name beside it. */
	public UiRect projectPicture() {
		UiRect box = project();
		int top = box.y() + heading() + s(4);
		return new UiRect(box.x() + pad(), top, box.width() - pad() * 2, projectBar().y() - s(6) - top);
	}

	/** The progress bar, as wide as the picture and near the bottom of the box. */
	public UiRect projectBar() {
		UiRect box = project();
		return new UiRect(box.x() + pad(), box.bottom() - pad() - 8, box.width() - pad() * 2, 8);
	}

	public UiRect actions() {
		return new UiRect(x + boxX() + projectWidth() + gap(), y + top(), s(ACTIONS_WIDTH), s(FIRST_ROW));
	}

	/** The four quick actions, two by two. */
	public UiRect action(int index) {
		UiRect box = actions();
		int height = s(34);
		return new UiRect(box.x() + pad() + index % 2 * (s(112) + s(6)), box.y() + heading() + index / 2 * (height + s(6)), s(112), height);
	}

	public UiRect choose() {
		return new UiRect(x + boxX(), y + top() + s(FIRST_ROW) + rowGap(), s(CHOOSE_WIDTH), s(SECOND_ROW));
	}

	/** The two big choices: 0 is Farms, 1 is Utilities. */
	public UiRect hero(int index) {
		UiRect box = choose();
		int width = (box.width() - pad() * 3) / 2;
		return new UiRect(box.x() + pad() + index * (width + pad()), box.y() + heading() + 2, width, box.height() - heading() - 2 - pad() - 2);
	}

	public UiRect queue() {
		int left = x + boxX() + s(CHOOSE_WIDTH) + gap();
		return new UiRect(left, y + top() + s(FIRST_ROW) + rowGap(), x + boxRight() - left, s(SECOND_ROW));
	}

	public UiRect queueRow(int index) {
		UiRect box = queue();
		int height = s(24);
		return new UiRect(box.x() + pad(), box.y() + heading() + 2 + index * (height + s(3)), box.width() - pad() * 2, height);
	}

	/** The two buttons under the queue: 0 clears it, 1 opens its page. */
	public UiRect queueButton(int index) {
		UiRect box = queue();
		int height = s(24);
		int width = (box.width() - pad() * 2 - s(6)) / 2;
		return new UiRect(box.x() + pad() + index * (width + s(6)), box.bottom() - pad() - height, width, height);
	}

	// The Farms page, in the room the four boxes take on the home page

	public static final int FARM_FILTERS = 4;
	public static final int FARM_COLUMNS = 3;
	public static final int FARMS_PER_PAGE = 6;

	private int contentWidth() {
		return boxRight() - boxX();
	}

	public UiRect farmsBack() {
		return new UiRect(x + boxX(), y + top() + (s(28) - s(22)) / 2, s(40), s(22));
	}

	public UiRect farmsSearch() {
		return new UiRect(x + boxRight() - s(150), y + top() + (s(28) - 18) / 2, s(150), 18);
	}

	/** The filter buttons in one row: all farms, then one per category. */
	public UiRect farmsFilter(int index) {
		int width = (contentWidth() - s(6) * (FARM_FILTERS - 1)) / FARM_FILTERS;
		return new UiRect(x + boxX() + index * (width + s(6)), y + top() + s(28) + s(8), width, s(28));
	}

	public UiRect farmCard(int index) {
		int gap = s(8);
		int top = farmsFilter(0).bottom() + gap;
		int bottom = item(ITEMS - 1).bottom();
		int width = (contentWidth() - gap * (FARM_COLUMNS - 1)) / FARM_COLUMNS;
		int firstHeight = (bottom - top - gap) / 2;
		int row = index / FARM_COLUMNS;
		int cardY = row == 0 ? top : top + firstHeight + gap;
		int height = row == 0 ? firstHeight : bottom - cardY;
		return new UiRect(x + boxX() + index % FARM_COLUMNS * (width + gap), cardY, width, height);
	}

	/** The pager's arrows under the cards: 0 goes back a page, 1 goes forward; the page number stands between them. */
	public UiRect farmsPager(int index) {
		int width = s(36);
		int height = s(20);
		int middle = x + boxX() + contentWidth() / 2;
		int halfGap = s(24);
		int pagerTop = item(ITEMS - 1).bottom() + s(4);
		return new UiRect(index == 0 ? middle - halfGap - width : middle + halfGap, pagerTop, width, height);
	}

	// The work page, beside the side menu

	public static final int WORK_BUTTONS = 6;

	public UiRect workButton(int index) {
		int top = farmsFilter(0).y();
		int bottom = item(ITEMS - 1).bottom();
		int gap = s(6);
		int y0 = top + index * (bottom - top + gap) / WORK_BUTTONS;
		int y1 = top + (index + 1) * (bottom - top + gap) / WORK_BUTTONS - gap;
		return new UiRect(x + boxX(), y0, s(130), y1 - y0);
	}

	public UiRect workRight() {
		int left = x + boxX() + s(130) + s(10);
		int top = farmsFilter(0).y();
		return new UiRect(left, top, x + boxRight() - left, item(ITEMS - 1).bottom() - top);
	}

	public UiRect workBuild() {
		UiRect right = workRight();
		int height = s(28);
		int width = right.width() - s(24);
		return new UiRect(right.x() + (right.width() - width) / 2, item(ITEMS - 1).bottom() - height, width, height);
	}

	/** The 3D model box between the status text (or progress bar) and the build button. */
	public UiRect workPicture(int textBottom) {
		UiRect right = workRight();
		int top = textBottom + s(8);
		int bottom = workBuild().y() - s(8);
		return new UiRect(right.x(), top, right.width(), Math.max(0, bottom - top));
	}
}
