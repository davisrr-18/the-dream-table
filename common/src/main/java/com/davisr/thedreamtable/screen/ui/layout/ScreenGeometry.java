package com.davisr.thedreamtable.screen.ui.layout;

import com.davisr.thedreamtable.screen.DreamTableLayout;

import java.util.Arrays;
import java.util.List;

public record ScreenGeometry(
		LayoutMode mode,
		UiRect panel,
		UiRect header,
		UiRect tabs,
		UiRect toolbar,
		UiRect viewport,
		UiPoint contentOrigin,
		List<UiRect> columns,
		UiRect slotRegion,
		UiPoint slotOrigin,
		/* The side menu window's scale and place; null in the layouts with tabs on top. */
		MenuLayout menu
) {
	public static final int SCREEN_MARGIN = 4;
	/** Fixed panel height in GUI pixels, so the panel only scales with the GUI scale; shorter screens cap it. */
	public static final int PANEL_HEIGHT = 256;
	public static final int HEADER_HEIGHT = 38;
	public static final int TABS_HEIGHT = 30;
	public static final int CONTENT_INSET = 14;
	public static final int COLUMN_WIDTH = 168;
	public static final int COLUMN_GAP = 20;

	public ScreenGeometry {
		columns = List.copyOf(columns);
	}

	public static ScreenGeometry calculate(int screenWidth, int screenHeight, int toolbarHeight, boolean slotPage) {
		LayoutMode mode = LayoutMode.forWidth(screenWidth);
		if (mode == LayoutMode.MENU) {
			if (MenuLayout.fits(screenWidth, screenHeight)) {
				return menu(MenuLayout.of(screenWidth, screenHeight), toolbarHeight, slotPage);
			}
			mode = LayoutMode.WIDE;
		}
		int panelWidth = mode.panelWidth();
		int panelHeight = Math.max(0, Math.min(PANEL_HEIGHT, screenHeight - SCREEN_MARGIN * 2));
		int panelX = (screenWidth - panelWidth) / 2;
		int panelY = (screenHeight - panelHeight) / 2;
		UiRect panel = new UiRect(panelX, panelY, panelWidth, panelHeight);

		int headerHeight = Math.min(HEADER_HEIGHT, panelHeight);
		UiRect header = new UiRect(panelX, panelY, panelWidth, headerHeight);
		int tabsHeight = Math.min(TABS_HEIGHT, panelHeight - headerHeight);
		UiRect tabs = new UiRect(panelX, header.bottom(), panelWidth, tabsHeight);
		int boundedToolbarHeight = Math.min(Math.max(0, toolbarHeight), panelHeight - headerHeight - tabsHeight);
		UiRect toolbar = new UiRect(panelX, tabs.bottom(), panelWidth, boundedToolbarHeight);
		UiRect viewport = new UiRect(panelX, toolbar.bottom(), panelWidth, panel.bottom() - toolbar.bottom());

		List<UiRect> columns = mode == LayoutMode.COMPACT
				? List.of(column(panelX + CONTENT_INSET, viewport))
				: twoColumns(panelX, viewport);
		UiRect slotRegion = new UiRect(panelX, viewport.y(), slotPage ? panelWidth : 0, viewport.height());
		UiPoint slotOrigin = new UiPoint(panelX, viewport.y() - DreamTableLayout.HEADER);
		return new ScreenGeometry(mode, panel, header, tabs, toolbar, viewport,
				new UiPoint(columns.getFirst().x(), viewport.y()), columns, slotRegion, slotOrigin, null);
	}

	/**
	 * The side menu window. Its frame and home page follow the design's scale; the other pages keep their own size, the
	 * same 384 pixels as the wide layout, centred on the design's content area.
	 */
	private static ScreenGeometry menu(MenuLayout layout, int toolbarHeight, boolean slotPage) {
		UiRect panel = layout.rect(0, 0, MenuLayout.WIDTH, MenuLayout.HEIGHT);
		int width = LayoutMode.WIDE.panelWidth();
		int x = panel.x() + layout.size(486) - width / 2;
		int top = panel.y() + layout.size(76);
		int bottom = panel.y() + layout.size(440) + 6;
		UiRect header = new UiRect(panel.x(), panel.y(), panel.width(), top - panel.y());
		UiRect tabs = layout.rect(9, 84, 154, 285);
		UiRect toolbar = new UiRect(x, top, width, Math.min(Math.max(0, toolbarHeight), bottom - top));
		UiRect viewport = new UiRect(x, toolbar.bottom(), width, bottom - toolbar.bottom());
		UiRect slotRegion = new UiRect(x, viewport.y(), slotPage ? width : 0, viewport.height());
		return new ScreenGeometry(LayoutMode.MENU, panel, header, tabs, toolbar, viewport, new UiPoint(x + CONTENT_INSET, viewport.y()),
				twoColumns(x, viewport), slotRegion, new UiPoint(x, viewport.y() - DreamTableLayout.HEADER), layout);
	}

	/**
	 * The side menu window's pages drawn in its design units: the area under their header scrolls, slots are placed from
	 * the window's corner, and the whole area may hold slots.
	 */
	public ScreenGeometry designPage() {
		UiRect body = menu.rect(170, 118, 670, 440 - 118);
		return new ScreenGeometry(mode, panel, header, tabs, new UiRect(body.x(), body.y(), body.width(), 0), body,
				new UiPoint(body.x(), body.y()), columns, body, new UiPoint(panel.x(), panel.y()), menu);
	}

	/** The side menu window's home page, which fills the design's whole content area. */
	public ScreenGeometry home() {
		UiRect area = menu.rect(170, 76, 670, 364);
		UiRect wide = new UiRect(area.x(), viewport.y(), area.width(), viewport.height());
		return new ScreenGeometry(mode, panel, header, tabs, toolbar, wide, contentOrigin, columns, slotRegion, slotOrigin, menu);
	}

	private static List<UiRect> twoColumns(int x, UiRect viewport) {
		return List.of(column(x + CONTENT_INSET, viewport), column(x + CONTENT_INSET + COLUMN_WIDTH + COLUMN_GAP, viewport));
	}

	/**
	 * The width of each tab: what its label needs plus an equal share of the room left, so no label is cut while the
	 * others have room. When the needs do not fit, the tabs are equal.
	 */
	public static int[] tabWidths(int total, int[] needed) {
		int spare = total - Arrays.stream(needed).sum();
		int[] widths = spare < 0 ? new int[needed.length] : needed.clone();
		int share = spare < 0 ? total : spare;
		for (int index = 0; index < widths.length; index++) {
			widths[index] += share / widths.length + (index < share % widths.length ? 1 : 0);
		}
		return widths;
	}

	private static UiRect column(int x, UiRect viewport) {
		return new UiRect(x, viewport.y(), COLUMN_WIDTH, viewport.height());
	}
}
