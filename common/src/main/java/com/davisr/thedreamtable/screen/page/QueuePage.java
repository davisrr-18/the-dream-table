package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.Viewport;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** The whole build queue in building order, with the buttons that start or drop it. The cards only inform. */
public final class QueuePage implements TablePage {
	private final PageContext ui;

	public QueuePage(PageContext ui) {
		this.ui = ui;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		List<String> queued = ui.handler().getQueuedFarms();
		Viewport view = ui.view();
		if (queued.isEmpty()) {
			ui.flowNote(context, Text.translatable("gui.the_dream_table.queue_none"), view.cardY(0) + 10, HINT);
		}
		for (int index = 0; index < queued.size(); index++) {
			String farm = queued.get(index);
			ItemStack icon = FarmOptions.byId(farm).map(option -> option.icon().getDefaultStack()).orElseGet(() -> new ItemStack(Items.STRUCTURE_BLOCK));
			ui.cardAt("queued_" + index, context, icon, Text.translatable("gui.the_dream_table.queue_entry", SessionQueue.name(farm), index + 1),
					Text.translatable(index == 0 ? "gui.the_dream_table.queue_entry_next" : "gui.the_dream_table.queue_entry_waiting"),
					view.flowX(), view.cardY(index), view.flowWidth(), mouseX, mouseY, false, true);
		}
		// A queue nobody started waits for this button; Clear Queue drops it. Neither holds items, so neither can lose any.
		if (!queued.isEmpty()) {
			ui.buttonAt("queue_start", context, Text.translatable("gui.the_dream_table.queue_start"), view.flowX(), buttonY(0), mouseX, mouseY, !ProjectState.locked(ui.handler()), true);
			ui.buttonAt("queue_clear", context, Text.translatable("gui.the_dream_table.queue_clear"), view.flowX(), buttonY(1), mouseX, mouseY, true, false);
		}
		ui.backButton(context, backY(), mouseX, mouseY);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		Viewport view = ui.view();
		if (!ui.handler().getQueuedFarms().isEmpty()) {
			if (ui.buttonHit(mouseX, mouseY, view.flowX(), buttonY(0))) {
				if (ProjectState.locked(ui.handler())) {
					ui.message("gui.the_dream_table.farm_busy");
				} else {
					ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_START);
				}
				return true;
			}
			if (ui.buttonHit(mouseX, mouseY, view.flowX(), buttonY(1))) {
				ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_CLEAR);
				return true;
			}
		}
		if (ui.backHit(mouseX, mouseY, backY())) {
			ui.go(DreamTableScreenHandler.PAGE_SELECT, DreamTableScreenHandler.BUTTON_MENU);
			return true;
		}
		return false;
	}

	/** Rows the list takes; an empty one keeps room for its note. */
	private int rows() {
		return Math.max(1, ui.handler().getQueuedFarms().size());
	}

	private int buttonY(int index) {
		return ui.view().cardY(rows()) + index * (BUTTON_HEIGHT + BUTTON_GAP);
	}

	private int backY() {
		return buttonY(ui.handler().getQueuedFarms().isEmpty() ? 0 : 2);
	}

	@Override
	public int contentHeight() {
		return backY() - ui.view().cardY(0) + PAD + BUTTON_HEIGHT + 8;
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.group_queue");
	}
}
