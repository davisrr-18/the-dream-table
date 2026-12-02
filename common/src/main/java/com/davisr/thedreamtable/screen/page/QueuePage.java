package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * The queued farms in the order they will be built, with the buttons that start or drop the queue. The cards only inform.
 * It is the queue block of {@link SelectionPage} on a page of its own, for the home page's Build Queue and View Queue.
 */
public final class QueuePage implements TablePage {
	private final PageContext ui;

	public QueuePage(PageContext ui) {
		this.ui = ui;
	}

	private List<String> queued() {
		return ui.handler().getQueuedFarms();
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		List<String> queued = queued();
		int x = ui.view().collectionX();
		context.drawText(ui.painter().text(), Text.translatable("gui.the_dream_table.group_queue"), x, ui.view().cardY(0) + 3, ACCENT, false);
		for (int index = 0; index < queued.size(); index++) {
			String farm = queued.get(index);
			ItemStack icon = FarmOptions.byId(farm).map(option -> option.icon().getDefaultStack()).orElseGet(() -> new ItemStack(Items.STRUCTURE_BLOCK));
			ui.cardAt("queued_" + index, context, icon, Text.translatable("gui.the_dream_table.queue_entry", SessionQueue.name(farm), index + 1),
					Text.translatable(index == 0 ? "gui.the_dream_table.queue_entry_next" : "gui.the_dream_table.queue_entry_waiting"),
					x, cardY(index), ui.view().flowWidth(), mouseX, mouseY, false, true);
		}
		if (queued.isEmpty()) {
			ui.collectionNote(context, Text.translatable("gui.the_dream_table.home.queue_none"), cardY(0) + 4, HINT);
		} else {
			ui.buttonAt("queue_start", context, Text.translatable("gui.the_dream_table.queue_start"), x, startY(queued.size()), mouseX, mouseY, !ProjectState.locked(ui.handler()), true);
			ui.buttonAt("queue_clear", context, Text.translatable("gui.the_dream_table.queue_clear"), x, startY(queued.size()) + BUTTON_HEIGHT + BUTTON_GAP, mouseX, mouseY, true, false);
		}
		ui.backButton(context, backY(queued.size()), mouseX, mouseY);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		int count = queued().size();
		int x = ui.view().collectionX();
		if (count > 0) {
			if (ui.buttonHit(mouseX, mouseY, x, startY(count))) {
				if (ProjectState.locked(ui.handler())) {
					ui.message("gui.the_dream_table.farm_busy");
				} else {
					ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_START);
				}
				return true;
			}
			if (ui.buttonHit(mouseX, mouseY, x, startY(count) + BUTTON_HEIGHT + BUTTON_GAP)) {
				ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_CLEAR);
				return true;
			}
		}
		if (ui.backHit(mouseX, mouseY, backY(count))) {
			ui.go(DreamTableScreenHandler.PAGE_SELECT, DreamTableScreenHandler.BUTTON_MENU);
			return true;
		}
		return false;
	}

	private int cardY(int index) {
		return ui.view().cardY(0) + SelectionPage.HEADING + index * (CARD_HEIGHT + CARD_GAP);
	}

	private int startY(int count) {
		return cardY(count);
	}

	/** Under the two queue buttons, or under the note while nothing is queued. */
	private int backY(int count) {
		return count == 0 ? cardY(0) + 24 : startY(count) + 2 * (BUTTON_HEIGHT + BUTTON_GAP);
	}

	@Override
	public int contentHeight() {
		return PAD + SelectionPage.HEADING + Math.max(1, queued().size()) * (CARD_HEIGHT + CARD_GAP) + 3 * (BUTTON_HEIGHT + BUTTON_GAP);
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.group_queue");
	}
}
