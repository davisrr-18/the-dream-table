package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.ui.Canvas;
import net.minecraft.text.Text;

/** Preview 9 (Materials). */
public final class MaterialsView extends DesignPage {
	public MaterialsView(PageContext ui, DesignPages pages) {
		super(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.materials");
	}

	@Override
	protected void body(Canvas canvas) {
	}

	@Override
	protected int bodyHeight() {
		return 0;
	}
}
