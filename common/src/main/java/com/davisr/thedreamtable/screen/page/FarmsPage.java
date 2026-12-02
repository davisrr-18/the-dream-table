package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** The farm categories (plants, mobs, resources), opened from the home page's Farms card. Utilities open their category directly. */
public final class FarmsPage implements TablePage {
	private final PageContext ui;

	public FarmsPage(PageContext ui) {
		this.ui = ui;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		context.drawText(ui.painter().text(), Text.translatable("gui.the_dream_table.group_farms"), ui.view().collectionX(), ui.view().cardY(0) + 3, ACCENT, false);
		for (int index = 0; index < SelectionPage.FARM_CARDS; index++) {
			Category category = Category.values()[index];
			ui.cardAt("category." + category.name().toLowerCase(Locale.ROOT), context, category.icon().getDefaultStack(), category.title(), SelectionPage.count(category),
					SelectionPage.cardX(ui.view(), index), cardY(index), SelectionPage.cardWidth(ui.view(), index), mouseX, mouseY, false, true);
		}
		ui.backButton(context, backY(), mouseX, mouseY);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		for (int index = 0; index < SelectionPage.FARM_CARDS; index++) {
			if (ui.cardHit(mouseX, mouseY, SelectionPage.cardX(ui.view(), index), cardY(index), SelectionPage.cardWidth(ui.view(), index))) {
				ui.go(DreamTableScreenHandler.PAGE_CATEGORY + index, DreamTableScreenHandler.BUTTON_CATEGORY + index);
				return true;
			}
		}
		if (ui.backHit(mouseX, mouseY, backY())) {
			ui.go(DreamTableScreenHandler.PAGE_SELECT, DreamTableScreenHandler.BUTTON_MENU);
			return true;
		}
		return false;
	}

	private int cardY(int index) {
		return ui.view().gridCardY(index) + SelectionPage.HEADING;
	}

	private int backY() {
		return CategoryPage.backY(ui.view(), SelectionPage.FARM_CARDS);
	}

	@Override
	public int contentHeight() {
		return CategoryPage.contentHeight(ui.view(), SelectionPage.FARM_CARDS);
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.group_farms");
	}
}
