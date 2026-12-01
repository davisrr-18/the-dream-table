package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.ui.Canvas;
import net.minecraft.text.Text;

/** Preview 4 (Build screen): the project page. */
public final class WorkView extends DesignPage {
	public WorkView(PageContext ui, DesignPages pages) {
		super(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.project");
	}

	@Override
	protected void body(Canvas canvas) {
	}

	@Override
	protected int bodyHeight() {
		return 0;
	}
}
