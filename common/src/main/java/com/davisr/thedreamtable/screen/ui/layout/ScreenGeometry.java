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
		UiPoint slotOrigin
) {
	public static final int SCREEN_MARGIN = 4;
	/** The panel's height in GUI pixels on small screens; shorter ones cap it. */
	public static final int PANEL_HEIGHT = 256;
	/** Taller screens give the panel four fifths of their height, up to this, so pages scroll less. */
	public static final int MAX_PANEL_HEIGHT = 340;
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
		int panelWidth = mode.panelWidth();
		int wanted = Math.max(PANEL_HEIGHT, Math.min(MAX_PANEL_HEIGHT, screenHeight * 4 / 5));
		int panelHeight = Math.max(0, Math.min(wanted, screenHeight - SCREEN_MARGIN * 2));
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
				: List.of(
						column(panelX + CONTENT_INSET, viewport),
						column(panelX + CONTENT_INSET + COLUMN_WIDTH + COLUMN_GAP, viewport)
				);
		UiRect slotRegion = new UiRect(panelX, viewport.y(), slotPage ? panelWidth : 0, viewport.height());
		UiPoint slotOrigin = new UiPoint(panelX, viewport.y() - DreamTableLayout.HEADER);
		return new ScreenGeometry(mode, panel, header, tabs, toolbar, viewport,
				new UiPoint(columns.getFirst().x(), viewport.y()), columns, slotRegion, slotOrigin);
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
