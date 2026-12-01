package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** Preview 10 (Replace): the replacements as picture tiles, three a row. Button ids carry the index in the full list. */
public final class ReplaceView extends DesignPage {
	static final int COLUMNS = 3;
	static final int GAP = 8;
	static final int TILE_WIDTH = (WIDTH - GAP * (COLUMNS - 1)) / COLUMNS;
	static final int TILE_HEIGHT = 100;

	private final DesignPages pages;

	public ReplaceView(PageContext ui, DesignPages pages) {
		super(ui);
		this.pages = pages;
	}

	@Override
	protected Text title() {
		FarmTemplate template = ui.template();
		int material = ui.handler().getSwapMaterial();
		if (template == null || material < 0 || material >= template.materials().size()) {
			return Text.translatable("gui.the_dream_table.swap");
		}
		return Text.translatable("gui.the_dream_table.replace_title", template.materials().get(material).item().getName());
	}

	@Override
	public UiRect search() {
		return headerSearch();
	}

	static UiRect tile(int index) {
		return new UiRect(LEFT + index % COLUMNS * (TILE_WIDTH + GAP), BODY_Y + index / COLUMNS * (TILE_HEIGHT + GAP), TILE_WIDTH, TILE_HEIGHT);
	}

	private List<Item> options() {
		return ui.handler().swapOptions(ui.handler().getSwapMaterial());
	}

	@Override
	protected void body(Canvas canvas) {
		List<Item> options = options();
		List<Integer> shown = pages.search.filter(options);
		Item current = ui.handler().materialItem(ui.handler().getSwapMaterial());
		if (shown.isEmpty()) {
			canvas.text(Text.translatable("gui.the_dream_table.search_empty"), Face.STATUS, (LEFT + RIGHT) / 2, BODY_Y + 22, WIDTH, HINT, Align.CENTER);
		}
		for (int position = 0; position < shown.size(); position++) {
			int index = shown.get(position);
			Item option = options.get(index);
			UiRect tile = tile(position);
			String key = "swap_" + Registries.ITEM.getId(option);
			boolean hovered = region(key, option.getName(), tile, true,
					() -> ui.go(DreamTableScreenHandler.PAGE_MATERIALS, DreamTableScreenHandler.BUTTON_SWAP_PICK + index));
			canvas.card(tile.x(), tile.y(), tile.width(), tile.height(), 6, hovered ? CARD_FILL_HOVER : CARD_FILL, hovered ? BLUE : EDGE);
			if (option == current) {
				outline(canvas, tile);
			}
			canvas.item(new ItemStack(option), tile.x() + (tile.width() - 52) / 2, tile.y() + 12, 52);
			canvas.text(option.getName(), Face.QUEUE, tile.x() + tile.width() / 2, tile.bottom() - 17, tile.width() - 12, NAME, Align.CENTER);
			ring(canvas, key, tile);
		}
	}

	@Override
	protected int bodyHeight() {
		return tile(Math.max(0, pages.search.filter(options()).size() - 1)).bottom() - BODY_Y;
	}
}
