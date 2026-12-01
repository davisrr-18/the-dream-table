package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.MaterialSpec;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.Rounded;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** Preview 9 (Materials): one row per material with its block count and, where it can change, a Swap button. */
public final class MaterialsView extends DesignPage {
	static final int ROWS_Y = BODY_Y + 24;
	static final int ROW_HEIGHT = 48;
	static final int ROW_GAP = 8;
	private static final int BUTTON_WIDTH = 90;

	private final DesignPages pages;

	public MaterialsView(PageContext ui, DesignPages pages) {
		super(ui);
		this.pages = pages;
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.materials");
	}

	@Override
	public UiRect search() {
		return headerSearch();
	}

	static UiRect row(int index) {
		return new UiRect(LEFT, ROWS_Y + index * (ROW_HEIGHT + ROW_GAP), WIDTH, ROW_HEIGHT);
	}

	private Item shownItem(FarmTemplate template, int index) {
		Item replacement = ui.handler().materialItem(index);
		return replacement == null ? template.materials().get(index).item() : replacement;
	}

	/** The materials whose name, shown or original, contains the search. */
	private List<Integer> shown() {
		FarmTemplate template = ui.template();
		String query = pages.search.text().trim().toLowerCase(Locale.ROOT);
		List<Integer> shown = new ArrayList<>();
		for (int index = 0; index < ui.materialCount(); index++) {
			String names = shownItem(template, index).getName().getString() + "\n" + template.materials().get(index).item().getName().getString();
			if (names.toLowerCase(Locale.ROOT).contains(query)) {
				shown.add(index);
			}
		}
		return shown;
	}

	@Override
	protected void body(Canvas canvas) {
		canvas.text(Text.translatable("gui.the_dream_table.swap_locked"), Face.STATUS, LEFT, BODY_Y + 8, WIDTH, HINT, Align.LEFT);
		FarmTemplate template = ui.template();
		List<Integer> shown = shown();
		if (shown.isEmpty() && ui.materialCount() > 0) {
			canvas.text(Text.translatable("gui.the_dream_table.search_empty"), Face.STATUS, (LEFT + RIGHT) / 2, ROWS_Y + 20, WIDTH, HINT, Align.CENTER);
		}
		for (int position = 0; position < shown.size(); position++) {
			drawRow(canvas, template, shown.get(position), row(position));
		}
	}

	private void drawRow(Canvas canvas, FarmTemplate template, int index, UiRect row) {
		MaterialSpec spec = template.materials().get(index);
		Item item = shownItem(template, index);
		boolean swaps = ui.handler().canSwap(index);
		// A material with replacements that the build already uses keeps its row clickable, to say why it can't change.
		boolean offers = swaps || !ui.handler().swapOptions(index).isEmpty();
		Text name = item.getName();
		Text count = Text.translatable("gui.the_dream_table.farm_size", spec.count());
		String key = "material_" + index;
		boolean hovered = region(key, Text.empty().append(name).append(", ").append(count), row, offers, () -> {
			if (swaps) {
				ui.handler().previewSwap(index);
				ui.go(DreamTableScreenHandler.PAGE_SWAP, DreamTableScreenHandler.BUTTON_SWAP_OPEN + index);
			} else {
				ui.actions().click();
				ui.message("gui.the_dream_table.swap_locked");
			}
		});
		canvas.card(row.x(), row.y(), row.width(), row.height(), 6, hovered ? CARD_FILL_HOVER : CARD_FILL, hovered ? BLUE : EDGE);
		if (item != spec.item()) {
			outline(canvas, row);
		}
		Rounded.fill(canvas.context(), row.x() + 8, row.y() + 6, 36, 36, 5, PANEL);
		canvas.item(new ItemStack(item), row.x() + 14, row.y() + 12, 24);
		canvas.text(name, Face.PANEL, row.x() + 56, row.y() + 17, WIDTH - 180, NAME, Align.LEFT);
		canvas.text(count, Face.STATE, row.x() + 56, row.y() + 34, WIDTH - 180, HINT, Align.LEFT);
		if (offers) {
			int x = row.right() - BUTTON_WIDTH - 12;
			int fill = !swaps ? DISABLED_FILL : hovered ? BLUE_HOVER : BLUE;
			canvas.card(x, row.y() + 10, BUTTON_WIDTH, 28, 6, fill, swaps ? fill : EDGE);
			canvas.text(Text.translatable("gui.the_dream_table.swap_button"), Face.BUTTON, x + BUTTON_WIDTH / 2, row.y() + 24, BUTTON_WIDTH - 8,
					swaps ? TITLE : MUTED, Align.CENTER);
		}
		ring(canvas, key, row);
	}

	@Override
	protected int bodyHeight() {
		return row(Math.max(0, shown().size() - 1)).bottom() - BODY_Y;
	}
}
