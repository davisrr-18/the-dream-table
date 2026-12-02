package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.HomeArt;
import com.davisr.thedreamtable.screen.ui.MenuArt;
import com.davisr.thedreamtable.screen.ui.MenuIcons;
import com.davisr.thedreamtable.screen.ui.Painter;
import com.davisr.thedreamtable.screen.ui.SearchBox;
import com.davisr.thedreamtable.screen.ui.layout.HomeLayout;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** The Farms page of the home window, beside its side menu: a back button, a search box, the category filters and six farm cards a page. */
final class HomeFarms {
	private static final String KEY = "gui.the_dream_table.";

	/** How the home page registers something clickable; true while the mouse is over it. */
	interface Parts {
		boolean add(String key, UiRect bounds, Text label, Text state, boolean selected, boolean enabled, Runnable action);
	}

	private final PageContext ui;
	private final SearchBox search;
	private final Parts parts;
	private int filter = FarmBrowser.ALL;
	private int page;
	private String query = "";

	HomeFarms(PageContext ui, SearchBox search, Parts parts) {
		this.ui = ui;
		this.search = search;
		this.parts = parts;
	}

	void draw(DrawContext context, HomeLayout home) {
		Painter painter = ui.painter();
		if (!query.equals(search.text())) {
			query = search.text();
			page = 0;
		}
		UiRect back = home.farmsBack();
		boolean overBack = parts.add("farms_back", back, Text.translatable(KEY + "back"), Text.empty(), false, true,
				() -> ui.go(DreamTableScreenHandler.PAGE_SELECT, DreamTableScreenHandler.BUTTON_MENU));
		painter.buttonFrame(context, back.x(), back.y(), back.width(), back.height(), overBack, true, false);
		painter.iconAtOwnSize(context, MenuIcons.BACK_LARGE, back.x() + (back.width() - MenuIcons.LARGE) / 2, back.y() + (back.height() - MenuIcons.LARGE) / 2, MenuIcons.LARGE);
		ui.regionRing(context, "farms_back", back);
		HomeArt.title(painter, context, Text.translatable(KEY + "group_farms"), back.right() + home.pad(), back.y() + (back.height() - 8) / 2,
				home.farmsSearch().x() - back.right() - home.pad() * 2);

		for (int index = 0; index < HomeLayout.FARM_FILTERS; index++) {
			int chosen = index;
			Text label = index == FarmBrowser.ALL ? Text.translatable(KEY + "home.farms_all") : Category.values()[index - 1].title();
			button(context, "farms_filter_" + index, home.farmsFilter(index), label, filter == index, true, () -> {
				filter = chosen;
				page = 0;
				ui.actions().click();
			});
		}

		List<FarmOption> farms = FarmBrowser.shown(filter, query, farm -> farm.title().getString());
		int pages = FarmBrowser.pages(farms.size(), HomeLayout.FARMS_PER_PAGE);
		page = Math.min(page, pages - 1);
		for (int slot = 0; slot < HomeLayout.FARMS_PER_PAGE && page * HomeLayout.FARMS_PER_PAGE + slot < farms.size(); slot++) {
			card(context, home.farmCard(slot), farms.get(page * HomeLayout.FARMS_PER_PAGE + slot));
		}
		if (farms.isEmpty()) {
			Text none = Text.translatable(KEY + "home.farms_none");
			UiRect first = home.farmCard(1);
			context.drawText(painter.text(), none, first.x() + (first.width() - painter.text().getWidth(none)) / 2, first.bottom(), HINT, false);
		}

		pager(context, home, 0, MenuIcons.BACK_LARGE, Text.translatable(KEY + "home.farms_previous"), page > 0, -1);
		pager(context, home, 1, MenuIcons.FORWARD_LARGE, Text.translatable(KEY + "home.farms_next"), page < pages - 1, 1);
		String number = (page + 1) + "/" + pages;
		UiRect previous = home.farmsPager(0);
		int middle = (previous.right() + home.farmsPager(1).x()) / 2;
		int numberX = middle - painter.text().getWidth(number);
		int numberY = previous.y() + (previous.height() - 16) / 2;
		var matrices = context.getMatrices();
		matrices.push();
		matrices.translate(numberX, numberY, 0);
		matrices.scale(2, 2, 1);
		context.drawText(painter.text(), number, 0, 0, NAME, false);
		matrices.pop();
	}

	private void pager(DrawContext context, HomeLayout home, int index, Identifier icon, Text spoken, boolean enabled, int step) {
		UiRect bounds = home.farmsPager(index);
		Painter painter = ui.painter();
		String key = "farms_pager_" + index;
		boolean hovered = parts.add(key, bounds, spoken, Text.empty(), false, enabled, () -> {
			page += step;
			ui.actions().click();
		});
		painter.buttonFrame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), hovered, enabled, false);
		painter.iconAtOwnSize(context, icon, bounds.x() + (bounds.width() - MenuIcons.LARGE) / 2, bounds.y() + (bounds.height() - MenuIcons.LARGE) / 2, MenuIcons.LARGE, enabled);
		ui.regionRing(context, key, bounds);
	}

	private void button(DrawContext context, String key, UiRect bounds, Text label, boolean selected, boolean enabled, Runnable action) {
		Painter painter = ui.painter();
		boolean hovered = parts.add(key, bounds, label, Text.empty(), selected, enabled, action);
		int color = painter.buttonFrame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), hovered, enabled, selected);
		painter.fitted(context, label, bounds.x() + 3, bounds.y() + (bounds.height() - 8) / 2, bounds.width() - 6, color, true);
		ui.regionRing(context, key, bounds);
	}

	private void card(DrawContext context, UiRect bounds, FarmOption option) {
		Painter painter = ui.painter();
		boolean selected = option.id().equals(ui.farm());
		boolean locked = ProjectState.locked(ui.handler()) && !selected;
		String key = "farms_" + option.id();
		boolean hovered = parts.add(key, bounds, option.title(), detail(option.id()), selected, true, () -> {
			if (locked) {
				ui.message(KEY + "farm_busy");
				return;
			}
			ui.go(option.id(), DreamTableScreenHandler.PAGE_WORK, FarmOptions.ALL.indexOf(option));
		});
		HomeArt.well(painter, context, bounds);
		if (selected || hovered) {
			painter.ring(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), selected ? BLUE : CYAN);
			painter.ring(context, bounds.x() + 1, bounds.y() + 1, bounds.width() - 2, bounds.height() - 2, selected ? BLUE : CYAN);
		}
		painter.fitted(context, option.title(), bounds.x() + 4, bounds.y() + 6, bounds.width() - 8, locked ? HINT : NAME, true);
		int top = bounds.y() + 18;
		int room = bounds.bottom() - 5 - top;
		EntityType<? extends LivingEntity> mob = MenuArt.mobFor(option.id());
		if (mob != null) {
			context.enableScissor(bounds.x() + 2, top, bounds.right() - 2, bounds.bottom() - 2);
			// Short of the bottom edge, so no mob stands on the border.
			MenuArt.mob(context, mob, bounds.x() + (bounds.width() - room) / 2, top + 2, room, room - 8);
			context.disableScissor();
		} else {
			HomeArt.item(context, option.icon().getDefaultStack(), bounds.x() + bounds.width() / 2 - 24, top + (room - 48) / 2, 3);
		}
		ui.regionRing(context, key, bounds);
	}

	/** The block count and build time the narrator reads with a card, empty for a farm without a template. */
	private Text detail(String id) {
		int steps = FarmTemplates.stepCount(id);
		if (steps < 0) {
			return Text.empty();
		}
		int seconds = BuildPace.secondsLeftAt(ui.handler().blocksPerSecondAt(ui.handler().getPace()), steps, 0);
		return Text.translatable(KEY + "with_eta", Text.translatable(KEY + "farm_size", steps), TimeText.of(seconds));
	}
}
