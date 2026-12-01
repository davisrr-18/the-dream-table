package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.screen.DreamTableLayout;

public final class Theme {
	public static final int PANEL_WIDTH = DreamTableLayout.PANEL_WIDTH;
	public static final int HEADER = DreamTableLayout.HEADER;
	public static final int PAD = 10;
	public static final int CARD_HEIGHT = 32;
	public static final int CARD_GAP = 5;
	public static final int BUTTON_HEIGHT = DreamTableLayout.BUTTON;
	public static final int BUTTON_GAP = 6;
	public static final int CARD_X = 10;
	public static final int CARD_WIDTH = 168;
	/** Room for a card's name and detail, right of its icon. */
	public static final int CARD_TEXT_WIDTH = CARD_WIDTH - 46;
	public static final int TRACK_WIDTH = 8;
	public static final int SEARCH_SPACE = 26;
	public static final int TAB_HEIGHT = 30;

	public static final int PANEL = 0xFFF4EFE5;
	public static final int PANEL_EDGE = 0xFFB9CBDD;
	public static final int EDGE = 0xFFE0D7C5;
	public static final int SHADOW = 0x18301E08;
	public static final int CARD_FILL = 0xFFFBF9F4;
	public static final int CARD_FILL_HOVER = 0xFFFFFFFF;
	public static final int CARD_FILL_SELECTED = 0xFFEAF2FA;
	public static final int ICON_FILL = 0xFFF2ECE0;
	public static final int DISABLED_FILL = 0xFFEAE4D8;
	public static final int TRACK = 0xFFDCD3C1;
	public static final int NAVY = 0xFF14213D;
	public static final int BLUE = 0xFF2B6DA7;
	public static final int BLUE_DEEP = 0xFF1D4F82;
	/** The sheet behind the side menu window. */
	public static final int SHEET = 0xFFC9DAEB;
	public static final int BLUE_HOVER = 0xFF3A86C4;
	public static final int CYAN = 0xFF38BEFB;
	public static final int ACCENT = 0xFF2B6DA7;
	public static final int TITLE = 0xFFFFFFFF;
	public static final int NAME = 0xFF14213D;
	public static final int HINT = 0xFF5F6E7E;
	public static final int MUTED = 0xFF8A94A0;
	public static final int SUCCESS = 0xFF2E8B57;
	public static final int WARNING = 0xFFD08A18;
	public static final int ERROR = 0xFFB53B35;
	/** Table notice colors, on a dark bar: bright green for success and information, bright red for problems (also outlined). */
	public static final int NOTICE_INFO = 0x55FF55;
	public static final int NOTICE_PROBLEM = 0xFF5555;
	public static final int NOTICE_PROBLEM_EDGE = 0xFF5555;
	public static final int NOTICE_INFO_EDGE = 0x55FF55;

	private Theme() {
	}
}
