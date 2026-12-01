package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.CategoryPage;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.ProjectState;
import com.davisr.thedreamtable.screen.page.TimeText;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Preview 1 (Farms): the categories at the left and their farms as picture tiles, filtered by the search field. The
 * Utilities category shows only its machines, across the whole width. Serves the Farms page and every category page.
 */
public final class FarmsView extends DesignPage {
	static final int LIST_WIDTH = 150;
	static final int ROW_HEIGHT = 40;
	static final int GAP = 8;
	static final int TILE_HEIGHT = 146;
	static final int COLUMNS = 3;
	private static final List<Category> LISTED = List.of(Category.PLANTS, Category.MOBS, Category.RESOURCES);

	private final DesignPages pages;

	public FarmsView(PageContext ui, DesignPages pages) {
		super(ui);
		this.pages = pages;
	}

	/** The category shown; null on the page with all farms. */
	private Category category() {
		return Category.byIndex(ui.handler().getPage() - DreamTableScreenHandler.PAGE_CATEGORY).orElse(null);
	}

	@Override
	protected Text title() {
		return Text.translatable(category() == Category.SMELTERS ? "gui.the_dream_table.group_utilities" : "gui.the_dream_table.group_farms");
	}

	@Override
	public UiRect search() {
		return headerSearch();
	}

	static UiRect listRow(int index) {
		return new UiRect(LEFT, BODY_Y + index * (ROW_HEIGHT + 6), LIST_WIDTH, ROW_HEIGHT);
	}

	static UiRect tile(int index, boolean listed) {
		int left = listed ? LEFT + LIST_WIDTH + 12 : LEFT;
		int width = (RIGHT - left - GAP * (COLUMNS - 1)) / COLUMNS;
		return new UiRect(left + index % COLUMNS * (width + GAP), BODY_Y + index / COLUMNS * (TILE_HEIGHT + GAP), width, TILE_HEIGHT);
	}

	private List<FarmOption> shown() {
		Category category = category();
		List<FarmOption> farms = new ArrayList<>();
		if (category == null) {
			LISTED.forEach(listed -> farms.addAll(listed.farms()));
		} else {
			farms.addAll(category.farms());
		}
		String query = pages.search.text().trim().toLowerCase(Locale.ROOT);
		farms.removeIf(option -> !option.title().getString().toLowerCase(Locale.ROOT).contains(query));
		return farms;
	}

	@Override
	protected void body(Canvas canvas) {
		boolean listed = category() != Category.SMELTERS;
		if (listed) {
			listRow(canvas, 0, Text.translatable("gui.the_dream_table.all_farms"), null);
			for (int index = 0; index < LISTED.size(); index++) {
				listRow(canvas, index + 1, LISTED.get(index).title(), LISTED.get(index));
			}
		}
		List<FarmOption> farms = shown();
		if (farms.isEmpty()) {
			int left = tile(0, listed).x();
			paragraph(canvas, Text.translatable("gui.the_dream_table.farms_none_match"), Face.STATUS, left, BODY_Y + 8, RIGHT - left, 15, HINT);
		}
		for (int index = 0; index < farms.size(); index++) {
			drawTile(canvas, farms.get(index), tile(index, listed));
		}
	}

	private void listRow(Canvas canvas, int index, Text label, Category category) {
		UiRect row = listRow(index);
		boolean selected = category() == category;
		String key = "category_" + index;
		boolean hovered = region(key, label, row, true, () -> {
			if (category == null) {
				ui.go(DreamTableScreenHandler.PAGE_FARMS_HUB, DreamTableScreenHandler.BUTTON_FARMS_HUB);
			} else {
				ui.go(DreamTableScreenHandler.PAGE_CATEGORY + category.ordinal(), DreamTableScreenHandler.BUTTON_CATEGORY + category.ordinal());
			}
		});
		int fill = selected ? BLUE : hovered ? CARD_FILL_HOVER : CARD_FILL;
		canvas.card(row.x(), row.y(), row.width(), row.height(), 6, fill, selected || hovered ? BLUE : EDGE);
		canvas.text(label, Face.PANEL, row.x() + 12, row.y() + row.height() / 2, row.width() - 20, selected ? TITLE : NAME, Align.LEFT);
		ring(canvas, key, row);
	}

	private void drawTile(Canvas canvas, FarmOption option, UiRect tile) {
		boolean selected = option.id().equals(ui.farm());
		// A started project keeps its farm: the other tiles stay readable but say why they can't be picked.
		boolean usable = selected || !ProjectState.locked(ui.handler());
		boolean hovered = region(option.id(), option.title(), tile, true, () -> {
			if (CategoryPage.pick(ui, option)) {
				ui.go(option.id(), DreamTableScreenHandler.PAGE_WORK, FarmOptions.ALL.indexOf(option));
			}
		});
		canvas.card(tile.x(), tile.y(), tile.width(), tile.height(), 6, usable ? hovered ? CARD_FILL_HOVER : CARD_FILL : DISABLED_FILL, selected || hovered ? BLUE : EDGE);
		if (selected) {
			outline(canvas, tile);
		}
		int middle = tile.x() + tile.width() / 2;
		canvas.text(option.title(), Face.PANEL, middle, tile.y() + 17, tile.width() - 12, usable ? NAME : MUTED, Align.CENTER);
		canvas.farm(option.id(), middle - 35, tile.y() + 32, 70);
		int steps = FarmTemplates.stepCount(option.id());
		if (steps >= 0) {
			int seconds = BuildPace.secondsLeftAt(ui.handler().blocksPerSecondAt(ui.handler().getPace()), steps, 0);
			canvas.text(Text.translatable("gui.the_dream_table.with_eta", Text.translatable("gui.the_dream_table.farm_size", steps), TimeText.of(seconds)),
					Face.STATE, middle, tile.bottom() - 22, tile.width() - 10, HINT, Align.CENTER);
		}
		int warnings = FarmTemplates.notes(option.id()).size();
		if (warnings > 0) {
			canvas.text(Text.translatable(warnings == 1 ? "gui.the_dream_table.warning_one" : "gui.the_dream_table.warnings", warnings),
					Face.STATE, middle, tile.bottom() - 9, tile.width() - 10, WARNING, Align.CENTER);
		}
		ring(canvas, option.id(), tile);
	}

	@Override
	protected int bodyHeight() {
		boolean listed = category() != Category.SMELTERS;
		int tiles = tile(Math.max(0, shown().size() - 1), listed).bottom();
		int list = listed ? listRow(LISTED.size()).bottom() : 0;
		return Math.max(tiles, list) - BODY_Y;
	}
}
