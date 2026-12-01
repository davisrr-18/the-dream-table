package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.ui.Canvas;
import net.minecraft.text.Text;

/** Preview 7 (My Schematics). */
public final class SchematicsView extends DesignPage {
	public SchematicsView(PageContext ui, DesignPages pages) {
		super(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.tab.schematics");
	}

	@Override
	protected void body(Canvas canvas) {
	}

	@Override
	protected int bodyHeight() {
		return 0;
	}
}
