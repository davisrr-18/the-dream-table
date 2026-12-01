package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.client.WaterRow;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.MaterialSpec;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.RequirementsLayout;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.RequirementsPage;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.Rounded;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Preview 8 (Requirements): a card per material with its real slot on the icon, the water line, the player's inventory
 * and the delivery buttons. The slots are vanilla ones, 16 GUI pixels at any scale, so they are placed from the design
 * rectangles rounded to the screen.
 */
public final class RequirementsView extends DesignPage {
	static final int CARD_WIDTH = (WIDTH - 10) / 2;
	static final int CARD_HEIGHT = 56;
	static final int CARD_GAP = 8;
	static final int ICON_BOX = 42;
	static final int INVENTORY_X = LEFT + 170;
	static final int BUTTON_HEIGHT = 44;
	private static final int COLUMNS = 9;
	private static final int ROWS = 4;
	private static final int HOTBAR_GAP = 6;

	/** The delivery rules are the compact page's. */
	private final RequirementsPage rules;

	public RequirementsView(PageContext ui, DesignPages pages) {
		super(ui);
		rules = new RequirementsPage(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.requirements");
	}

	static UiRect card(int position) {
		return new UiRect(LEFT + position % 2 * (CARD_WIDTH + 10), BODY_Y + position / 2 * (CARD_HEIGHT + CARD_GAP), CARD_WIDTH, CARD_HEIGHT);
	}

	static UiRect iconBox(int position) {
		UiRect card = card(position);
		return new UiRect(card.x() + 7, card.y() + 7, ICON_BOX, ICON_BOX);
	}

	static int waterY(int materials) {
		return card(0).y() + (materials + 1) / 2 * (CARD_HEIGHT + CARD_GAP) + 4;
	}

	/** The distance between inventory slots: the design's, or more where 18 GUI pixels need it. */
	static int pitch(float scale) {
		return Math.max(30, (int) Math.ceil(18 / scale));
	}

	/** An inventory cell; 0 to 26 are the three rows, then the hotbar. */
	static UiRect cell(int index, int materials, float scale) {
		int pitch = pitch(scale);
		int row = index / COLUMNS;
		return new UiRect(INVENTORY_X + index % COLUMNS * pitch, waterY(materials) + 18 + row * pitch + (row == ROWS - 1 ? HOTBAR_GAP : 0),
				pitch - 2, pitch - 2);
	}

	static int buttonsY(int materials, float scale) {
		return cell(COLUMNS * ROWS - 1, materials, scale).bottom() + 10;
	}

	/** Where a 16 pixel slot goes to sit centred in a design rectangle, in GUI pixels from the window's corner. */
	static int slot(int start, int length, float scale) {
		return Math.round((start + length / 2.0F) * scale) - 8;
	}

	private void placeSlots(FarmTemplate template, int materials) {
		DreamTableScreenHandler handler = ui.handler();
		boolean[] done = new boolean[materials];
		for (int index = 0; index < materials; index++) {
			MaterialSpec spec = template.materials().get(index);
			done[index] = WaterRow.covers(handler.getTablePos(), template, spec.item()) || handler.supplied(index) >= spec.count();
		}
		int[] order = RequirementsLayout.order(done);
		float scale = layout().scale();
		handler.placeSlots(order, new DreamTableScreenHandler.SlotPlaces() {
			private UiRect rect(int id) {
				if (id >= FarmTemplate.MAX_SLOTS) {
					return cell(id - FarmTemplate.MAX_SLOTS, materials, scale);
				}
				return iconBox(id < order.length ? order[id] : id);
			}

			@Override
			public int x(int id) {
				return slot(rect(id).x(), rect(id).width(), scale);
			}

			@Override
			public int y(int id) {
				return slot(rect(id).y(), rect(id).height(), scale);
			}
		});
	}

	@Override
	protected void body(Canvas canvas) {
		DreamTableScreenHandler handler = ui.handler();
		FarmTemplate template = ui.template();
		int materials = ui.materialCount();
		float scale = layout().scale();
		placeSlots(template, materials);
		boolean creative = ui.actions().creative();
		for (int index = 0; index < materials; index++) {
			MaterialSpec spec = template.materials().get(index);
			int position = handler.cardPosition(index);
			UiRect card = card(position);
			UiRect box = iconBox(position);
			int have = WaterRow.covers(handler.getTablePos(), template, spec.item()) ? spec.count() : handler.supplied(index);
			boolean complete = have >= spec.count();
			Item shown = handler.materialItem(index);
			ItemStack required = new ItemStack(shown == null ? spec.item() : shown);
			Text amount = Text.translatable("gui.the_dream_table.count", have, spec.count());
			canvas.card(card.x(), card.y(), card.width(), card.height(), 6, CARD_FILL, EDGE);
			Rounded.fill(canvas.context(), box.x(), box.y(), box.width(), box.height(), 5, PANEL);
			// The wanted item sits exactly where the slot will draw a delivered one.
			Slot slot = handler.getSlot(index);
			canvas.item(required, Math.round(slot.x / scale), Math.round(slot.y / scale), Math.round(16 / scale));
			int textX = box.right() + 10;
			canvas.text(required.getName(), Face.QUEUE, textX, card.y() + 18, card.right() - textX - 80, NAME, Align.LEFT);
			canvas.text(amount, Face.QUEUE, card.right() - 12, card.y() + 18, 64, complete ? BLUE : HINT, Align.RIGHT);
			bar(canvas, textX, card.y() + 36, card.right() - textX - 12, 7, (float) have / spec.count());
			// An empty slot shows only the wanted item, with no name; a filled one has the vanilla slot tip.
			if (slot.getStack().isEmpty() && handler.getCursorStack().isEmpty()) {
				ui.hoverItem(required, Text.translatable("gui.the_dream_table.item_supplied", amount).formatted(Formatting.GRAY),
						ui.view().slotOriginX() + slot.x, ui.view().slotOriginY() + slot.y, mouseX, mouseY);
			}
		}
		if (template != null && WaterRow.needed(template)) {
			TableSession table = WaterRow.sessionAt(handler.getTablePos());
			if (table != null) {
				boolean nearby = WaterRow.nearby(table, template);
				// Red only while water is missing for real: no source nearby and the buckets are not all delivered.
				canvas.text(Text.translatable(WaterRow.key(nearby)), Face.STATUS, LEFT, waterY(materials) + 6, WIDTH,
						nearby ? BLUE : creative || RequirementsPage.waterBucketsDelivered(template, handler) ? HINT : ERROR, Align.LEFT);
			}
		}
		canvas.text(Text.translatable("gui.the_dream_table.inventory"), Face.PANEL, LEFT, cell(0, materials, scale).y() + 9,
				INVENTORY_X - LEFT - 8, NAME, Align.LEFT);
		for (int index = 0; index < COLUMNS * ROWS; index++) {
			UiRect cell = cell(index, materials, scale);
			Rounded.box(canvas.context(), cell.x(), cell.y(), cell.width(), cell.height(), 4, CARD_FILL, EDGE);
		}
		buttons(canvas, creative, buttonsY(materials, scale));
	}

	private void buttons(Canvas canvas, boolean creative, int y) {
		delivery(canvas, "deliver_all", "gui.the_dream_table.deliver_all", "gui.the_dream_table.deliver_all_hint",
				creative ? "gui.the_dream_table.deliver_creative" : null, new UiRect(LEFT, y, CARD_WIDTH, BUTTON_HEIGHT), Style.PRIMARY,
				DreamTableScreenHandler.BUTTON_DELIVER_ALL);
		delivery(canvas, "deliver_nearby", "gui.the_dream_table.deliver_nearby", "gui.the_dream_table.deliver_nearby_tip",
				rules.nearbyBlocker(creative), new UiRect(RIGHT - CARD_WIDTH, y, CARD_WIDTH, BUTTON_HEIGHT), Style.SECONDARY,
				DreamTableScreenHandler.BUTTON_DELIVER_NEARBY);
		boolean holds = ui.handler().holdsDelivered();
		int below = y + BUTTON_HEIGHT + 8;
		button(canvas, "return_all", Text.translatable("gui.the_dream_table.return_all"),
				Text.translatable(holds ? "gui.the_dream_table.return_all_hint" : "gui.the_dream_table.return_all_none"),
				new UiRect(LEFT, below, CARD_WIDTH, BUTTON_HEIGHT), Style.SECONDARY, holds,
				() -> ui.actions().press(DreamTableScreenHandler.BUTTON_RETURN_ALL));
		button(canvas, "leave", Text.translatable("gui.the_dream_table.back"), new UiRect(RIGHT - CARD_WIDTH, below, CARD_WIDTH, BUTTON_HEIGHT),
				Style.SECONDARY, true, () -> ui.go(DreamTableScreenHandler.PAGE_WORK, DreamTableScreenHandler.BUTTON_BACK));
	}

	/** A disabled button explains itself on its second line; an enabled one says what it does. */
	private void delivery(Canvas canvas, String key, String label, String hint, String blocker, UiRect r, Style style, int id) {
		button(canvas, key, Text.translatable(label), Text.translatable(blocker == null ? hint : blocker), r, style, blocker == null,
				() -> ui.actions().press(id));
	}

	@Override
	protected int bodyHeight() {
		return buttonsY(ui.materialCount(), layout().scale()) + 2 * BUTTON_HEIGHT + 8 - BODY_Y;
	}
}
