package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.Viewport;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** The builds of one category under its name, each drawn as a card with its block count and how long it would take. */
public final class CategoryPage implements TablePage {
	private final PageContext ui;

	public CategoryPage(PageContext ui) {
		this.ui = ui;
	}

	public static boolean isCategoryPage(int page) {
		return Category.byIndex(page - DreamTableScreenHandler.PAGE_CATEGORY).isPresent();
	}

	private Category category() {
		return Category.byIndex(ui.handler().getPage() - DreamTableScreenHandler.PAGE_CATEGORY).orElse(Category.PLANTS);
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		List<FarmOption> farms = category().farms();
		boolean locked = ProjectState.locked(ui.handler());
		context.drawText(ui.painter().text(), category().title(), ui.view().collectionX(), cardY(ui.view(), 0) - SelectionPage.HEADING + 3, ACCENT, false);
		for (int index = 0; index < farms.size(); index++) {
			FarmOption option = farms.get(index);
			boolean selected = option.id().equals(ui.farm());
			FarmCards.pick(ui, context, option, cardX(ui.view(), index), cardY(ui.view(), index), cardWidth(ui.view(), index, farms.size()), mouseX, mouseY, selected, !locked || selected);
		}
		ui.backButton(context, backY(), mouseX, mouseY);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		List<FarmOption> farms = category().farms();
		for (int index = 0; index < farms.size(); index++) {
			if (ui.cardHit(mouseX, mouseY, cardX(ui.view(), index), cardY(ui.view(), index), cardWidth(ui.view(), index, farms.size()))) {
				FarmOption option = farms.get(index);
				if (!option.id().equals(ui.farm()) && ProjectState.locked(ui.handler())) {
					ui.message("gui.the_dream_table.farm_busy");
					return true;
				}
				ui.go(option.id(), DreamTableScreenHandler.PAGE_WORK, FarmOptions.ALL.indexOf(option));
				return true;
			}
		}
		if (ui.backHit(mouseX, mouseY, backY())) {
			ui.go(DreamTableScreenHandler.PAGE_SELECT, DreamTableScreenHandler.BUTTON_CATEGORY_BACK);
			return true;
		}
		return false;
	}

	@Override
	public int contentHeight() {
		int count = category().farms().size();
		return contentHeight(ui.view(), count);
	}

	@Override
	public Text subtitle() {
		return category().title();
	}

	private int backY() {
		return backY(ui.view(), category().farms().size());
	}

	static int cardX(Viewport view, int index) {
		return view.gridCardX(index);
	}

	/** A card left alone on the last row spans both columns, matching the category screen. */
	static int cardWidth(Viewport view, int index, int count) {
		return index == count - 1 && index % view.columnCount() == 0 ? view.flowWidth() : CARD_WIDTH;
	}

	static int cardY(Viewport view, int index) {
		return view.gridCardY(index) + SelectionPage.HEADING;
	}

	static int backY(Viewport view, int count) {
		return cardY(view, Math.max(0, count - 1)) + CARD_HEIGHT + 6;
	}

	static int contentHeight(Viewport view, int count) {
		return view.gridContentHeight(count) + SelectionPage.HEADING + BUTTON_HEIGHT + 8;
	}
}
