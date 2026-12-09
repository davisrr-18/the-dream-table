package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.screen.ui.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * What a help page draws under its top card: the wrapped sections ({@link FarmInfoText}) and a Back button below them.
 * The page owns the card, the title and where Back goes.
 */
final class HelpBody {
	private static final int TEXT_GAP = 8;
	private static final String BULLET = "•";

	private final PageContext ui;
	private final Supplier<String> key;
	private final Function<String, List<FarmInfoText.Heading>> sections;
	private String laidOutKey;
	private int laidOutWidth;
	private boolean laidOutDark;
	private FarmInfoText.Layout layout = FarmInfoText.Layout.EMPTY;

	/** {@code key} names what the text is about (a farm id); the sections are made again when it or the width changes. */
	HelpBody(PageContext ui, Supplier<String> key, Function<String, List<FarmInfoText.Heading>> sections) {
		this.ui = ui;
		this.key = key;
		this.sections = sections;
	}

	void draw(DrawContext context, int mouseX, int mouseY) {
		int textY = textY();
		for (FarmInfoText.Row row : layout().rows()) {
			int y = textY + row.top();
			if (row.bullet()) {
				context.drawText(ui.painter().text(), BULLET, flowX(), y, HINT, false);
			}
			context.drawText(ui.painter().text(), row.text(), flowX() + row.indent(), y, row.color(), false);
		}
		ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"), flowX(), backY(), mouseX, mouseY, true, false);
	}

	boolean backHit(double mouseX, double mouseY) {
		return ui.buttonHit(mouseX, mouseY, flowX(), backY());
	}

	int contentHeight() {
		return backY() - ui.view().cardY(0) + BUTTON_HEIGHT + PAD + 8;
	}

	/** Wrapped once per key, width and theme: the lines are asked for several times per frame. */
	private FarmInfoText.Layout layout() {
		String current = key.get();
		int width = ui.view().flowWidth();
		boolean dark = Theme.isDark();
		if (!current.equals(laidOutKey) || width != laidOutWidth || dark != laidOutDark) {
			layout = FarmInfoText.layout(sections.apply(current), width, (text, wrapWidth) -> ui.painter().text().wrapLines(text, wrapWidth));
			laidOutKey = current;
			laidOutWidth = width;
			laidOutDark = dark;
		}
		return layout;
	}

	private int textY() {
		return ui.view().cardY(0) + CARD_HEIGHT + TEXT_GAP;
	}

	private int backY() {
		return textY() + layout().height() + TEXT_GAP;
	}

	private int flowX() {
		return ui.view().flowX();
	}
}
