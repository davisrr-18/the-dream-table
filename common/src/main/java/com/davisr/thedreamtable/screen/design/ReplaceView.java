package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.ui.Canvas;
import net.minecraft.text.Text;

/** Preview 10 (Choose a replacement). */
public final class ReplaceView extends DesignPage {
	public ReplaceView(PageContext ui, DesignPages pages) {
		super(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.swap");
	}

	@Override
	protected void body(Canvas canvas) {
	}

	@Override
	protected int bodyHeight() {
		return 0;
	}
}
