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

	/** Colors shared by both light and dark themes. */
	public static final int NAVY = 0xFF06274F;
	public static final int BLUE = 0xFF2C6CA9;
	public static final int BLUE_HOVER = 0xFF3F86C6;
	public static final int CYAN = 0xFF38BEFB;
	public static final int TITLE = 0xFFFFFFFF;
	public static final int PANEL_SHADOW = 0x30000000;
	public static final int DESTRUCTIVE_OUTER = 0xFF5B1714;
	public static final int DESTRUCTIVE_EDGE = 0xFFB53B35;
	public static final int DESTRUCTIVE_EDGE_HOVER = 0xFFD65A52;
	public static final int DESTRUCTIVE_FILL = 0xFFA8322D;
	public static final int DESTRUCTIVE_FILL_HOVER = 0xFFC64A43;
	public static final int DESTRUCTIVE_SHADE = 0xFF76221E;
	public static final int DESTRUCTIVE_HIGHLIGHT = 0xFFE97B74;
	public static final int BAR_TRACK = 0xFF163E66;
	public static final int ICON_BOX_EDGE = 0xFF6F95BA;
	/** Dark theme tab strip: the strip behind the tabs, an idle tab and a hovered one, all in the header's bronze family. */
	public static final int DARK_TAB_STRIP = 0xFF5E4412;
	public static final int DARK_TAB_FILL = 0xFF7A5518;
	public static final int DARK_TAB_HOVER = 0xFF8F6620;
	/** Table notice colors, on a dark bar: bright green for success and information, bright red for problems (also outlined). */
	public static final int NOTICE_INFO = 0x55FF55;
	public static final int NOTICE_PROBLEM = 0xFF5555;
	public static final int NOTICE_PROBLEM_EDGE = 0xFF5555;
	public static final int NOTICE_INFO_EDGE = 0x55FF55;

	/** Theme-dependent colors; non-final so switching themes takes effect immediately without reopening the menu. */
	public static int HEADER_COLOR;
	public static int PANEL;
	public static int PANEL_HIGHLIGHT;
	public static int PANEL_RIGHT_SHADE;
	public static int PANEL_RIGHT_EDGE;
	public static int PANEL_BOTTOM_SHADE;
	public static int PANEL_BOTTOM_EDGE;
	public static int PANEL_INNER_BORDER;
	public static int CARD_FILL;
	public static int CARD_FILL_HOVER;
	public static int CARD_FILL_SELECTED;
	public static int CARD_SHADE;
	public static int CARD_HIGHLIGHT;
	public static int SLOT_FILL;
	public static int SLIDER_KNOB_LIGHT;
	public static int DISABLED_OUTER;
	public static int DISABLED_MIDDLE;
	public static int DISABLED_FILL;
	public static int DISABLED_SHADE;
	public static int DISABLED_HIGHLIGHT;
	public static int ACCENT;
	public static int SUBTITLE;
	public static int NAME;
	public static int HINT;
	public static int MUTED;
	public static int SUCCESS;
	public static int ERROR;
	public static int TRACK_EDGE;
	public static int TRACK_FILL;
	public static int TRACK_HIGHLIGHT;
	/** The contrast color: blue in the light theme, the table's brass in the dark one. */
	public static int SELECTED_OUTER;
	public static int SELECTED_INNER;
	public static int BAR_FILL;
	public static int OUTLINE;
	public static int EDGE;
	public static int EDGE_HOVER;
	public static int SELECTED_EDGE;
	public static int HEADER_BORDER;
	public static int HEADER_TOP_GLINT;
	public static int HEADER_TOP_LIGHT;
	public static int HEADER_LEFT_LIGHT;
	public static int HEADER_LEFT_MID;
	public static int HEADER_RIGHT_MID;
	public static int HEADER_RIGHT_DARK;
	public static int HEADER_BOTTOM_MID;
	public static int HEADER_BOTTOM_DARK;
	public static int PRIMARY_EDGE;
	public static int PRIMARY_EDGE_HOVER;
	public static int THUMB_EDGE;
	public static int THUMB_FILL;
	public static int THUMB_HOVER;
	public static int THUMB_LIGHT;
	public static int THUMB_DARK;
	public static int ACCENT_FILL;
	public static int PRIMARY_FILL_HOVER;
	public static int PRIMARY_SHADE;
	public static int PRIMARY_HIGHLIGHT;

	public record Palette(
			int headerColor,
			int panel,
			int panelHighlight,
			int panelRightShade,
			int panelRightEdge,
			int panelBottomShade,
			int panelBottomEdge,
			int panelInnerBorder,
			int cardFill,
			int cardFillHover,
			int cardFillSelected,
			int cardShade,
			int cardHighlight,
			int slotFill,
			int sliderKnobLight,
			int disabledOuter,
			int disabledMiddle,
			int disabledFill,
			int disabledShade,
			int disabledHighlight,
			int accent,
			int subtitle,
			int name,
			int hint,
			int muted,
			int success,
			int error,
			int trackEdge,
			int trackFill,
			int trackHighlight,
			int selectedOuter,
			int selectedInner,
			int barFill,
			int outline,
			int edge,
			int edgeHover,
			int selectedEdge,
			int headerBorder,
			int headerTopGlint,
			int headerTopLight,
			int headerLeftLight,
			int headerLeftMid,
			int headerRightMid,
			int headerRightDark,
			int headerBottomMid,
			int headerBottomDark,
			int primaryEdge,
			int primaryEdgeHover,
			int thumbEdge,
			int thumbFill,
			int thumbHover,
			int thumbLight,
			int thumbDark,
			int primaryFill,
			int primaryFillHover,
			int primaryShade,
			int primaryHighlight) {
	}

	public static final Palette LIGHT = new Palette(
			0xFF2B6DA7,
			0xFFF4ECDF,
			0xFFFFFAF0,
			0xFFE6DCC9,
			0xFFC8BBA3,
			0xFFC9BDA8,
			0xFF948877,
			0xFFE3D8C6,
			0xFFF5EFE4,
			0xFFFBF8F1,
			0xFFEEE7DA,
			0xFFDDD3C0,
			0xFFFFFFFF,
			0xFFF3EEE4,
			0xFFFFFFFF,
			0xFF7C8794,
			0xFFA9B3BE,
			0xFFE4DDCF,
			0xFFD3CBBB,
			0xFFEFE9DD,
			0xFF2B6DA7,
			0xFFC9DDEE,
			0xFF14213D,
			0xFF5F6E7E,
			0xFF8A94A0,
			0xFF2E8B57,
			0xFFB53B35,
			0xFF04203F,
			0xFF0B3560,
			0xFF0F4478,
			0xFF1772B9,
			0xFF2A9AE0,
			0xFF3E86C4,
			0xFF06274F,
			0xFF2C6CA9,
			0xFF3F86C6,
			0xFF38BEFB,
			0xFF0A2A4E,
			0xFF7FEBFD,
			0xFF3FA6E0,
			0xFF4FB8F0,
			0xFF3A8ED0,
			0xFF2160A0,
			0xFF1D4F85,
			0xFF3C88C8,
			0xFF1B4E86,
			0xFF3FA6E0,
			0xFF5BB8F0,
			0xFF0A2A52,
			0xFF2F78C4,
			0xFF4A92DC,
			0xFF5AAEF0,
			0xFF1E5A9A,
			0xFF2B6DA7,
			0xFF3B82BE,
			0xFF1F5E98,
			0xFF63A8E0);

	public static final Palette DARK = new Palette(
			0xFF7A5518,
			0xFF1B2130,
			0xFF333F56,
			0xFF141925,
			0xFF0E121B,
			0xFF10141E,
			0xFF0A0D14,
			0xFF141925,
			0xFF2A3244,
			0xFF343E54,
			0xFF232B3B,
			0xFF141925,
			0xFF3D475E,
			0xFF232B3D,
			0xFF4A5670,
			0xFF3D475E,
			0xFF4A5570,
			0xFF1F2636,
			0xFF171C29,
			0xFF2A3244,
			0xFFF2CD70,
			0xFFFFEEB8,
			0xFFE8EEF6,
			0xFF9FB0C4,
			0xFF6F7F92,
			0xFF4CC38A,
			0xFFFF7A70,
			0xFF04101C,
			0xFF0B1520,
			0xFF142436,
			0xFFC99332,
			0xFFF2CD70,
			0xFFC99332,
			0xFF8A5F1C,
			0xFFC99332,
			0xFFF2CD70,
			0xFFF2CD70,
			0xFF8A5F1C,
			0xFFF2CD70,
			0xFFC99332,
			0xFFD9A93F,
			0xFFC99332,
			0xFFA87A24,
			0xFF8A5F1C,
			0xFFA87A24,
			0xFF8A5F1C,
			0xFFC99332,
			0xFFF2CD70,
			0xFF5E4412,
			0xFFC99332,
			0xFFD9A93F,
			0xFFF2CD70,
			0xFF8A5F1C,
			0xFF8F6620,
			0xFF9C7226,
			0xFF5E4412,
			0xFFD9A93F);

	private static boolean dark;

	static {
		apply(false);
	}

	private Theme() {
	}

	public static boolean isDark() {
		return dark;
	}

	public static void apply(boolean darkTheme) {
		dark = darkTheme;
		Palette palette = darkTheme ? DARK : LIGHT;
		HEADER_COLOR = palette.headerColor();
		PANEL = palette.panel();
		PANEL_HIGHLIGHT = palette.panelHighlight();
		PANEL_RIGHT_SHADE = palette.panelRightShade();
		PANEL_RIGHT_EDGE = palette.panelRightEdge();
		PANEL_BOTTOM_SHADE = palette.panelBottomShade();
		PANEL_BOTTOM_EDGE = palette.panelBottomEdge();
		PANEL_INNER_BORDER = palette.panelInnerBorder();
		CARD_FILL = palette.cardFill();
		CARD_FILL_HOVER = palette.cardFillHover();
		CARD_FILL_SELECTED = palette.cardFillSelected();
		CARD_SHADE = palette.cardShade();
		CARD_HIGHLIGHT = palette.cardHighlight();
		SLOT_FILL = palette.slotFill();
		SLIDER_KNOB_LIGHT = palette.sliderKnobLight();
		DISABLED_OUTER = palette.disabledOuter();
		DISABLED_MIDDLE = palette.disabledMiddle();
		DISABLED_FILL = palette.disabledFill();
		DISABLED_SHADE = palette.disabledShade();
		DISABLED_HIGHLIGHT = palette.disabledHighlight();
		ACCENT = palette.accent();
		SUBTITLE = palette.subtitle();
		NAME = palette.name();
		HINT = palette.hint();
		MUTED = palette.muted();
		SUCCESS = palette.success();
		ERROR = palette.error();
		TRACK_EDGE = palette.trackEdge();
		TRACK_FILL = palette.trackFill();
		TRACK_HIGHLIGHT = palette.trackHighlight();
		SELECTED_OUTER = palette.selectedOuter();
		SELECTED_INNER = palette.selectedInner();
		BAR_FILL = palette.barFill();
		OUTLINE = palette.outline();
		EDGE = palette.edge();
		EDGE_HOVER = palette.edgeHover();
		SELECTED_EDGE = palette.selectedEdge();
		HEADER_BORDER = palette.headerBorder();
		HEADER_TOP_GLINT = palette.headerTopGlint();
		HEADER_TOP_LIGHT = palette.headerTopLight();
		HEADER_LEFT_LIGHT = palette.headerLeftLight();
		HEADER_LEFT_MID = palette.headerLeftMid();
		HEADER_RIGHT_MID = palette.headerRightMid();
		HEADER_RIGHT_DARK = palette.headerRightDark();
		HEADER_BOTTOM_MID = palette.headerBottomMid();
		HEADER_BOTTOM_DARK = palette.headerBottomDark();
		PRIMARY_EDGE = palette.primaryEdge();
		PRIMARY_EDGE_HOVER = palette.primaryEdgeHover();
		THUMB_EDGE = palette.thumbEdge();
		THUMB_FILL = palette.thumbFill();
		THUMB_HOVER = palette.thumbHover();
		THUMB_LIGHT = palette.thumbLight();
		THUMB_DARK = palette.thumbDark();
		ACCENT_FILL = palette.primaryFill();
		PRIMARY_FILL_HOVER = palette.primaryFillHover();
		PRIMARY_SHADE = palette.primaryShade();
		PRIMARY_HIGHLIGHT = palette.primaryHighlight();
	}
}
