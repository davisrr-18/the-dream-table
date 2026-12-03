package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.client.ClientSettings;
import com.davisr.thedreamtable.client.WaterRow;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.MaterialSpec;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.RequirementsLayout;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.function.IntBinaryOperator;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * One card per material with a real slot on its icon, where items can be dropped in, then the player inventory and the
 * two delivery buttons. The cards follow the screen like the other pages: one column on compact screens, two on wide ones.
 */
public final class RequirementsPage implements TablePage {
	private final PageContext ui;

	public RequirementsPage(PageContext ui) {
		this.ui = ui;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		DreamTableScreenHandler handler = ui.handler();
		TextRenderer text = ui.painter().text();
		int columns = columns();
		int count = ui.materialCount();
		boolean creative = ui.actions().creative();
		FarmTemplate template = ui.template();
		int[] have = new int[count];
		boolean[] done = new boolean[count];
		for (int index = 0; index < count; index++) {
			MaterialSpec spec = template.materials().get(index);
			// A water source nearby covers the buckets, so they count as delivered.
			have[index] = WaterRow.covers(handler.getTablePos(), template, spec.item()) ? spec.count() : handler.supplied(index);
			done[index] = have[index] >= spec.count();
		}
		handler.alignSlots(columns, RequirementsLayout.order(done));
		int left = ui.view().slotOriginX();
		int top = ui.view().slotOriginY();
		for (int index = 0; index < count; index++) {
			MaterialSpec spec = template.materials().get(index);
			Slot slot = handler.getSlot(index);
			Item shown = handler.materialItem(index);
			ItemStack required = new ItemStack(shown == null ? spec.item() : shown);
			Text amount = Text.translatable("gui.the_dream_table.count", have[index], spec.count());
			ui.painter().card(context, required, required.getName(), amount, left + RequirementsLayout.cardX(handler.cardPosition(index), columns),
					top + RequirementsLayout.cardY(handler.cardPosition(index), columns), CARD_WIDTH, false, done[index], true);
			// An empty slot shows only the faded icon of what it wants, with no name; a filled one has the vanilla slot tip.
			if (slot.getStack().isEmpty() && handler.getCursorStack().isEmpty()) {
				ui.hoverItem(required, Text.translatable("gui.the_dream_table.item_supplied", amount).formatted(Formatting.GRAY),
						left + slot.x, top + slot.y, mouseX, mouseY);
			}
		}
		if (template != null && WaterRow.needed(template)) {
			TableSession table = WaterRow.sessionAt(handler.getTablePos());
			if (table != null) {
				boolean nearby = WaterRow.nearby(table, template);
				// Red only while water is missing for real: no source nearby and the buckets are not all delivered.
				context.drawText(text, Text.translatable(WaterRow.key(nearby)), left + RequirementsLayout.columnX(0),
						top + RequirementsLayout.waterY(count, columns), nearby ? ACCENT : creative || waterBucketsDelivered(template, handler) ? HINT : ERROR, false);
			}
		}
		context.drawText(text, Text.translatable("gui.the_dream_table.inventory"), left + RequirementsLayout.inventoryX(columns),
				top + RequirementsLayout.inventoryLabelY(count, columns), HINT, false);
		for (int index = FarmTemplate.MAX_SLOTS; index < handler.slots.size(); index++) {
			Slot slot = handler.getSlot(index);
			// Same rule as DreamTableScreen.drawSlot: a slot cut by the clip shows neither item nor frame, since it cannot be clicked.
			if (ui.view().fullyVisible(new UiRect(left + slot.x, top + slot.y, 16, 16))) {
				ui.painter().slotFrame(context, left + slot.x, top + slot.y);
			}
		}
		drawDelivery(context, rowY(RequirementsLayout::deliverAllY), "deliver_all", "gui.the_dream_table.deliver_all", "gui.the_dream_table.deliver_all_hint",
				creative ? "gui.the_dream_table.deliver_creative" : null, mouseX, mouseY);
		drawDelivery(context, rowY(RequirementsLayout::deliverNearbyY), "deliver_nearby", "gui.the_dream_table.deliver_nearby", "gui.the_dream_table.deliver_nearby_tip",
				nearbyBlocker(creative), mouseX, mouseY);
		drawDelivery(context, rowY(RequirementsLayout::returnAllY), "return_all", "gui.the_dream_table.return_all", "gui.the_dream_table.return_all_hint",
				handler.holdsDelivered() ? null : "gui.the_dream_table.return_all_none", mouseX, mouseY);
		ui.button(context, Text.translatable("gui.the_dream_table.back"), rowY(RequirementsLayout::backY), mouseX, mouseY, true, false);
	}

	private static boolean waterBucketsDelivered(FarmTemplate template, DreamTableScreenHandler handler) {
		for (int index = 0; index < template.materials().size(); index++) {
			MaterialSpec spec = template.materials().get(index);
			if (spec.item() == net.minecraft.item.Items.WATER_BUCKET && handler.supplied(index) < spec.count()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		if (ui.buttonHit(mouseX, mouseY, rowY(RequirementsLayout::backY))) {
			ui.go(DreamTableScreenHandler.PAGE_WORK, DreamTableScreenHandler.BUTTON_BACK);
			return true;
		}
		return pressIfHit(mouseX, mouseY, RequirementsLayout::returnAllY, ui.handler().holdsDelivered(), DreamTableScreenHandler.BUTTON_RETURN_ALL)
				|| pressIfHit(mouseX, mouseY, RequirementsLayout::deliverAllY, !ui.actions().creative(), DreamTableScreenHandler.BUTTON_DELIVER_ALL)
				|| pressIfHit(mouseX, mouseY, RequirementsLayout::deliverNearbyY, nearbyBlocker(ui.actions().creative()) == null, DreamTableScreenHandler.BUTTON_DELIVER_NEARBY);
	}

	/** A click on the button takes it, and sends {@code button} only while the button is on. */
	private boolean pressIfHit(double mouseX, double mouseY, IntBinaryOperator layoutY, boolean enabled, int button) {
		if (!ui.buttonHit(mouseX, mouseY, rowY(layoutY))) {
			return false;
		}
		if (enabled) {
			ui.actions().press(button);
		}
		return true;
	}

	/** Why Deliver From Nearby is off, or null: the server setting wins over this player's own switch. */
	private String nearbyBlocker(boolean creative) {
		return nearbyBlocker(creative, ui.handler().nearbyDeliveryAllowed(), ClientSettings.deliverFromNearby());
	}

	static String nearbyBlocker(boolean creative, boolean serverAllows, boolean playerWants) {
		if (creative) {
			return "gui.the_dream_table.deliver_creative";
		}
		if (!serverAllows) {
			return "gui.the_dream_table.deliver_nearby_off_server";
		}
		return playerWants ? null : "gui.the_dream_table.deliver_nearby_off_player";
	}

	/** A disabled button explains itself on its second line; an enabled one says what it does. */
	private void drawDelivery(DrawContext context, int y, String key, String label, String hint, String blocker, int mouseX, int mouseY) {
		ui.button(key, context, Text.translatable(label), Text.translatable(blocker == null ? hint : blocker), y, mouseX, mouseY, blocker == null, false);
	}

	private int columns() {
		return ui.view().columnCount();
	}

	/** The screen y of a button, from the layout's y for this many materials and columns. */
	private int rowY(IntBinaryOperator layoutY) {
		return ui.view().slotOriginY() + layoutY.applyAsInt(ui.materialCount(), columns());
	}

	@Override
	public int contentHeight() {
		return Math.max(1, RequirementsLayout.contentHeight(ui.materialCount(), columns()));
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.requirements");
	}
}
