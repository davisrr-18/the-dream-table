package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.farm.FarmListing;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.AlertText;
import com.davisr.thedreamtable.screen.page.FarmPage;
import com.davisr.thedreamtable.screen.page.LoadedFarmsPage;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Preview 6 (My Builds): the finished farms as picture tiles, with the search, the filters and the sort; the chosen one
 * has its actions in a panel at the right. A highlighted tile is kept loaded.
 */
public final class BuildsView extends DesignPage {
	static final int CHIP_HEIGHT = 26;
	static final int GRID_Y = BODY_Y + 52;
	static final int PANEL_WIDTH = 200;
	static final int PANEL_X = RIGHT - PANEL_WIDTH;
	static final int COLUMNS = 3;
	static final int GAP = 8;
	static final int TILE_WIDTH = (PANEL_X - 10 - LEFT - GAP * (COLUMNS - 1)) / COLUMNS;
	static final int TILE_HEIGHT = 154;
	private static final int CHIPS = 4;

	/** The list's filtering is the compact page's, the farm actions are the farm page's. */
	private final LoadedFarmsPage list;
	private final FarmPage rules;
	private int height = CHIP_HEIGHT;

	public BuildsView(PageContext ui, DesignPages pages) {
		super(ui);
		list = new LoadedFarmsPage(ui, pages.search);
		rules = new FarmPage(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.my_farms");
	}

	@Override
	public UiRect search() {
		return headerSearch();
	}

	static UiRect chip(int index) {
		int width = (WIDTH - GAP * (CHIPS - 1)) / CHIPS;
		return new UiRect(LEFT + index * (width + GAP), BODY_Y, width, CHIP_HEIGHT);
	}

	static UiRect tile(int place) {
		return new UiRect(LEFT + place % COLUMNS * (TILE_WIDTH + GAP), GRID_Y + place / COLUMNS * (TILE_HEIGHT + GAP), TILE_WIDTH, TILE_HEIGHT);
	}

	@Override
	protected void body(Canvas canvas) {
		LoadedFarmsView.ensure();
		boolean keepingOff = LoadedFarmsView.received() && LoadedFarmsView.limit() <= 0;
		Text note = Text.translatable(keepingOff ? "gui.the_dream_table.loaded_off" : "gui.the_dream_table.loaded_hint");
		if (!LoadedFarmsPage.listing()) {
			String key = !LoadedFarmsView.received() ? "gui.the_dream_table.loaded_waiting" : "gui.the_dream_table.loaded_empty";
			int y = BODY_Y + paragraph(canvas, Text.translatable(key), Face.STATUS, LEFT, BODY_Y, WIDTH, 15, HINT) + 12;
			height = y + paragraph(canvas, note, Face.STATE, LEFT, y, WIDTH, 13, HINT) - BODY_Y;
			return;
		}
		List<Integer> shown = list.shown();
		List<FarmLoader.Entry> farms = LoadedFarmsView.farms();
		chips(canvas);
		counts(canvas, shown.size(), farms.size());
		if (shown.isEmpty()) {
			paragraph(canvas, Text.translatable("gui.the_dream_table.farms_none_match"), Face.STATUS, LEFT, GRID_Y + 8, PANEL_X - LEFT - 12, 15, HINT);
		}
		int selected = LoadedFarmsView.selectedIndex();
		FarmListing.Viewer viewer = LoadedFarmsView.viewer();
		for (int place = 0; place < shown.size(); place++) {
			int index = shown.get(place);
			tile(canvas, farms.get(index), viewer, tile(place), index == selected);
		}
		// The panel only acts on a farm the grid shows, never on one the search or a filter hid.
		int panelBottom = panel(canvas, shown.contains(selected) ? farms.get(selected) : null);
		int y = Math.max(shown.isEmpty() ? GRID_Y + 40 : tile(shown.size() - 1).bottom(), panelBottom) + 10;
		height = y + paragraph(canvas, note, Face.STATE, LEFT, y, WIDTH, 13, HINT) - BODY_Y;
	}

	private void chips(Canvas canvas) {
		String show = "gui.the_dream_table.show." + LoadedFarmsView.show().name().toLowerCase(Locale.ROOT);
		String sort = "gui.the_dream_table.sort." + LoadedFarmsView.sort().name().toLowerCase(Locale.ROOT);
		Text where = LoadedFarmsView.dimension().isEmpty() ? Text.translatable("gui.the_dream_table.dimension_all")
				: LoadedFarmsPage.dimension(LoadedFarmsView.dimension());
		String favorites = LoadedFarmsView.favoritesOnly() ? "gui.the_dream_table.favorites_only" : "gui.the_dream_table.favorites_all";
		chip(canvas, 0, Text.translatable("gui.the_dream_table.show", Text.translatable(show)), LoadedFarmsView::nextShow);
		chip(canvas, 1, Text.translatable("gui.the_dream_table.sort", Text.translatable(sort)), LoadedFarmsView::nextSort);
		chip(canvas, 2, Text.translatable("gui.the_dream_table.dimension_filter", where), LoadedFarmsView::nextDimension);
		chip(canvas, 3, Text.translatable("gui.the_dream_table.favorites_filter", Text.translatable(favorites)), LoadedFarmsView::toggleFavorites);
	}

	private void chip(Canvas canvas, int index, Text label, Runnable next) {
		button(canvas, "filter_" + index, label, chip(index), Style.SECONDARY, true, () -> {
			next.run();
			ui.view().resetScroll();
			ui.actions().click();
		});
	}

	private void counts(Canvas canvas, int shown, int total) {
		Text count = shown == total ? Text.translatable(total == 1 ? "gui.the_dream_table.farm_count_one" : "gui.the_dream_table.farm_count", total)
				: Text.translatable("gui.the_dream_table.farms_shown", shown, total);
		int y = BODY_Y + CHIP_HEIGHT + 13;
		canvas.text(count, Face.STATE, LEFT, y, WIDTH / 2 - 8, HINT, Align.LEFT);
		canvas.text(Text.translatable("gui.the_dream_table.my_farms_title", LoadedFarmsView.loaded(), LoadedFarmsView.limit()), Face.STATE,
				RIGHT, y, WIDTH / 2, HINT, Align.RIGHT);
	}

	private void tile(Canvas canvas, FarmLoader.Entry farm, FarmListing.Viewer viewer, UiRect tile, boolean selected) {
		Text name = LoadedFarmsPage.name(farm);
		int away = FarmListing.blocksAway(farm, viewer);
		Text where = away >= 0 ? Text.translatable("gui.the_dream_table.blocks_away", away) : LoadedFarmsPage.dimension(farm.dimension());
		Text state = LoadedFarmsPage.state(farm);
		Text narrated = Text.empty().append(name).append(", ").append(state).append(", ").append(where);
		String key = "farm_" + farm.key();
		boolean hovered = region(key, narrated, tile, true, () -> {
			ui.actions().click();
			LoadedFarmsView.select(farm.key());
		});
		canvas.card(tile.x(), tile.y(), tile.width(), tile.height(), 6, farm.loaded() ? CARD_FILL_SELECTED : hovered ? CARD_FILL_HOVER : CARD_FILL,
				hovered ? BLUE : EDGE);
		if (selected) {
			outline(canvas, tile);
		}
		int middle = tile.x() + tile.width() / 2;
		canvas.farm(farm.farmId(), middle - 40, tile.y() + 8, 80);
		canvas.text(AlertText.listName(farm, name), Face.PANEL, middle, tile.y() + 101, tile.width() - 12, NAME, Align.CENTER);
		Text detail = farm.missing() > 0 ? Text.translatable("gui.the_dream_table.missing_short", farm.missing()) : state;
		canvas.text(detail, Face.STATE, middle, tile.y() + 120, tile.width() - 12, farm.missing() > 0 ? ERROR : HINT, Align.CENTER);
		canvas.text(where, Face.STATE, tile.x() + 8, tile.y() + 140, tile.width() - 34, HINT, Align.LEFT);
		if (farm.favorite()) {
			canvas.text(Text.literal("♥"), Face.NAME, tile.right() - 8, tile.y() + 140, 18, ERROR, Align.RIGHT);
		}
		ring(canvas, key, tile);
	}

	/** The chosen farm's actions; returns where the panel ends. */
	private int panel(Canvas canvas, FarmLoader.Entry farm) {
		int y = GRID_Y;
		if (farm == null) {
			return y + paragraph(canvas, Text.translatable("gui.the_dream_table.farm_pick"), Face.STATUS, PANEL_X, y + 8, PANEL_WIDTH, 15, HINT) + 8;
		}
		canvas.card(PANEL_X, y, PANEL_WIDTH, 52, 6, CARD_FILL, EDGE);
		canvas.text(LoadedFarmsPage.name(farm), Face.PANEL, PANEL_X + 10, y + 17, PANEL_WIDTH - 20, NAME, Align.LEFT);
		canvas.text(LoadedFarmsPage.state(farm), Face.STATE, PANEL_X + 10, y + 37, PANEL_WIDTH - 20, HINT, Align.LEFT);
		y += 60;
		dotRow(canvas, "details", Text.translatable("gui.the_dream_table.farm_details"), new UiRect(PANEL_X, y, PANEL_WIDTH, 34), null, true, () -> {
			LoadedFarmsView.select(farm.key());
			ui.go(DreamTableScreenHandler.PAGE_FARM, DreamTableScreenHandler.BUTTON_FARM_OPEN);
		});
		y += 40;
		if (FarmInfo.hasInfo(FarmPage.infoId(farm))) {
			dotRow(canvas, "info", Text.translatable("gui.the_dream_table.info_button"), new UiRect(PANEL_X, y, PANEL_WIDTH, 34), null, true, rules::help);
			y += 40;
		}
		dotRow(canvas, "track", Text.translatable("gui.the_dream_table.track"), new UiRect(PANEL_X, y, PANEL_WIDTH, 34), farm.tracked(), true, () -> {
			ui.actions().click();
			rules.track(farm);
		});
		y += 46;
		Text last = Text.translatable(!farm.available() ? "gui.the_dream_table.forget"
				: rules.confirming(farm) ? "gui.the_dream_table.confirm_take_down" : "gui.the_dream_table.take_down");
		button(canvas, "take_down", last, new UiRect(PANEL_X, y, PANEL_WIDTH, 40), Style.DANGER, true, () -> rules.takeDown(farm));
		y += 46;
		if (farm.available() && rules.confirming(farm)) {
			y += paragraph(canvas, FarmPage.takeDownWarning(farm), Face.STATE, PANEL_X, y, PANEL_WIDTH, 13, NAME);
			y += paragraph(canvas, Text.translatable("gui.the_dream_table.take_down_returns"), Face.STATE, PANEL_X, y, PANEL_WIDTH, 13, HINT);
		}
		return y;
	}

	@Override
	protected int bodyHeight() {
		return height;
	}
}
