package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.ui.Canvas;
import net.minecraft.text.Text;

/** Preview 1 (Categories, farms): category list at the left, farm tiles with their art, search; also the category pages and Utilities (smelters). */
public final class FarmsView extends DesignPage {
	public FarmsView(PageContext ui, DesignPages pages) {
		super(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.group_farms");
	}

	@Override
	protected void body(Canvas canvas) {
	}

	@Override
	protected int bodyHeight() {
		return 0;
	}
}
