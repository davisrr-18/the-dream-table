package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.Locale;

/** The farm categories, opened by the home page's Farms card. Smelters are not farms: Utilities opens them. */
public final class FarmsPage implements TablePage {
	private static final Category[] CATEGORIES = {Category.PLANTS, Category.MOBS, Category.RESOURCES};

	private final PageContext ui;

	public FarmsPage(PageContext ui) {
		this.ui = ui;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		for (int index = 0; index < CATEGORIES.length; index++) {
			Category category = CATEGORIES[index];
			ui.cardAt("category." + category.name().toLowerCase(Locale.ROOT), context, category.icon().getDefaultStack(), category.title(),
					Text.translatable("gui.the_dream_table.farm_count", category.farms().size()), ui.view().flowX(), ui.view().cardY(index),
					ui.view().flowWidth(), mouseX, mouseY, false, true);
		}
		ui.backButton(context, backY(), mouseX, mouseY);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		for (int index = 0; index < CATEGORIES.length; index++) {
			if (ui.cardHit(mouseX, mouseY, ui.view().flowX(), ui.view().cardY(index), ui.view().flowWidth())) {
				int category = CATEGORIES[index].ordinal();
				ui.go(DreamTableScreenHandler.PAGE_CATEGORY + category, DreamTableScreenHandler.BUTTON_CATEGORY + category);
				return true;
			}
		}
		if (ui.backHit(mouseX, mouseY, backY())) {
			ui.go(DreamTableScreenHandler.PAGE_SELECT, DreamTableScreenHandler.BUTTON_MENU);
			return true;
		}
		return false;
	}

	private int backY() {
		return ui.view().cardY(CATEGORIES.length);
	}

	@Override
	public int contentHeight() {
		return com.davisr.thedreamtable.screen.ui.Viewport.listContentHeight(CATEGORIES.length);
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.group_farms");
	}
}
