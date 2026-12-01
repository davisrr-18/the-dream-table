package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.Viewport;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * The first menu page. While the table holds a project, a card at the top names it and goes straight back to it. Below,
 * while farms are queued, they are listed in the order they will be built, followed by the buttons that start or drop the
 * queue. Then the category cards in two groups, Farms and Utilities; the project's category is highlighted.
 */
public final class SelectionPage implements TablePage {
	private static final Category[] CATEGORIES = Category.values();

	/** The categories before this one are farms; it and what follows are utilities. */
	static final int FARM_CARDS = Category.SMELTERS.ordinal();
	/** Room a group's heading takes above its cards. */
	static final int HEADING = 14;

	private final PageContext ui;

	public SelectionPage(PageContext ui) {
		this.ui = ui;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		Category current = Category.of(ui.farm()).orElse(null);
		if (hasCurrent(ui.farm())) {
			drawCurrent(context, ui.farm(), mouseX, mouseY);
		}
		drawQueue(context, mouseX, mouseY);
		heading(context, "gui.the_dream_table.group_farms", 0);
		heading(context, "gui.the_dream_table.group_utilities", FARM_CARDS);
		for (int index = 0; index < CATEGORIES.length; index++) {
			Category category = CATEGORIES[index];
			ui.cardAt("category." + category.name().toLowerCase(Locale.ROOT), context, category.icon().getDefaultStack(), category.title(), count(category),
					cardX(ui.view(), index), cardY(index), cardWidth(ui.view(), index), mouseX, mouseY, category == current, true);
		}
	}

	private void drawCurrent(DrawContext context, String farm, int mouseX, int mouseY) {
		FarmOption option = FarmOptions.byId(farm).orElse(null);
		ItemStack icon = option != null ? option.icon().getDefaultStack() : new ItemStack(Items.STRUCTURE_BLOCK);
		Text title = option != null ? option.title() : SessionQueue.name(farm);
		DreamTableScreenHandler handler = ui.handler();
		Text detail = currentDetail(handler.getPhase(), handler.getBuildIndex(), handler.getTotal());
		context.drawText(ui.painter().text(), Text.translatable("gui.the_dream_table.group_current"), ui.view().collectionX(), ui.view().cardY(0) + 3, ACCENT, false);
		ui.cardAt("current", context, icon, title, detail, ui.view().collectionX(), currentY(), ui.view().flowWidth(), mouseX, mouseY, true, true);
	}

	static boolean hasCurrent(String farm) {
		return farm != null && !farm.isEmpty();
	}

	static Text currentDetail(int phase, int built, int total) {
		if (phase == ProjectState.DONE) {
			return Text.translatable("gui.the_dream_table.done_short");
		}
		if (total > 0) {
			int percent = Math.min(100, Math.max(0, built * 100 / total));
			String key = switch (phase) {
				case ProjectState.BUILDING -> "gui.the_dream_table.current_building";
				case ProjectState.PAUSED -> "gui.the_dream_table.current_paused";
				case ProjectState.WAITING -> "gui.the_dream_table.current_waiting";
				case ProjectState.BLOCKED -> "gui.the_dream_table.current_blocked";
				default -> null;
			};
			if (key != null) {
				return Text.translatable(key, built, total, percent);
			}
		}
		return Text.translatable("gui.the_dream_table.current_open");
	}

	/** The room the current project takes at the top: its heading and its card. */
	static int currentRoom(boolean current) {
		return current ? HEADING + CARD_HEIGHT + CARD_GAP : 0;
	}

	private int currentY() {
		return ui.view().cardY(0) + HEADING;
	}

	private int currentRoom() {
		return currentRoom(hasCurrent(ui.farm()));
	}

	/** The queued farms, one under the other, numbered in building order. The cards only inform. */
	private void drawQueue(DrawContext context, int mouseX, int mouseY) {
		List<String> queued = ui.handler().getQueuedFarms();
		if (queued.isEmpty()) {
			return;
		}
		int top = currentRoom();
		context.drawText(ui.painter().text(), Text.translatable("gui.the_dream_table.group_queue"), ui.view().collectionX(), ui.view().cardY(0) + top + 3, ACCENT, false);
		for (int index = 0; index < queued.size(); index++) {
			String farm = queued.get(index);
			ItemStack icon = FarmOptions.byId(farm).map(option -> option.icon().getDefaultStack()).orElseGet(() -> new ItemStack(Items.STRUCTURE_BLOCK));
			ui.cardAt("queued_" + index, context, icon, Text.translatable("gui.the_dream_table.queue_entry", SessionQueue.name(farm), index + 1),
					Text.translatable(index == 0 ? "gui.the_dream_table.queue_entry_next" : "gui.the_dream_table.queue_entry_waiting"),
					ui.view().collectionX(), queueCardY(ui.view(), index) + top, ui.view().flowWidth(), mouseX, mouseY, false, true);
		}
		// A queue nobody started waits for this button; Clear Queue drops it. Neither holds items, so neither can lose any.
		// Standard full-width buttons, stacked: two of them do not fit side by side.
		ui.buttonAt("queue_start", context, Text.translatable("gui.the_dream_table.queue_start"), ui.view().collectionX(), startY(ui.view(), queued.size()) + top, mouseX, mouseY, !ProjectState.locked(ui.handler()), true);
		ui.buttonAt("queue_clear", context, Text.translatable("gui.the_dream_table.queue_clear"), ui.view().collectionX(), clearY(ui.view(), queued.size()) + top, mouseX, mouseY, true, false);
	}

	private int queuedCount() {
		return ui.handler().getQueuedFarms().size();
	}

	static int queueCardY(Viewport view, int index) {
		return view.cardY(0) + HEADING + index * (CARD_HEIGHT + CARD_GAP);
	}

	static int startY(Viewport view, int queued) {
		return queueCardY(view, queued);
	}

	static int clearY(Viewport view, int queued) {
		return startY(view, queued) + BUTTON_HEIGHT + BUTTON_GAP;
	}

	/** The room the queue takes above the categories: its heading, one card per farm and the two buttons. */
	static int queueRoom(int queued) {
		return queued == 0 ? 0 : HEADING + queued * (CARD_HEIGHT + CARD_GAP) + 2 * BUTTON_HEIGHT + BUTTON_GAP + CARD_GAP;
	}

	/** A card's column, counted within its group, so each group starts on the left. */
	static int cardX(Viewport view, int index) {
		return view.gridCardX(index < FARM_CARDS ? index : index - FARM_CARDS);
	}

	/** A card left alone on its row spans both columns, so no group ends beside a hole. */
	static int cardWidth(Viewport view, int index) {
		int position = index < FARM_CARDS ? index : index - FARM_CARDS;
		int size = index < FARM_CARDS ? FARM_CARDS : CATEGORIES.length - FARM_CARDS;
		return position == size - 1 && position % view.columnCount() == 0 ? view.flowWidth() : CARD_WIDTH;
	}

	/** Each group sits under its heading, and both sit under the queue while one exists. */
	static int cardY(Viewport view, int index, int queued) {
		int y = index < FARM_CARDS ? view.gridCardY(index) + HEADING
				: view.cardY(rows(view, FARM_CARDS) + (index - FARM_CARDS) / view.columnCount()) + 2 * HEADING;
		return y + queueRoom(queued);
	}

	static int contentHeight(Viewport view, int count, int queued) {
		int rows = rows(view, Math.min(count, FARM_CARDS)) + rows(view, Math.max(0, count - FARM_CARDS));
		return view.gridContentHeight(rows * view.columnCount()) + 2 * HEADING + queueRoom(queued);
	}

	private static int rows(Viewport view, int count) {
		return (count + view.columnCount() - 1) / view.columnCount();
	}

	/** The group's name, just above its first card. */
	private void heading(DrawContext context, String key, int firstCard) {
		context.drawText(ui.painter().text(), Text.translatable(key), ui.view().collectionX(), cardY(firstCard) - HEADING + 3, ACCENT, false);
	}

	private int cardY(int index) {
		return cardY(ui.view(), index, queuedCount()) + currentRoom();
	}

	private static Text count(Category category) {
		int farms = category.farms().size();
		// Smelters are machines that process the player's items, not farms.
		String key = category == Category.SMELTERS ? "gui.the_dream_table.machine_count" : "gui.the_dream_table.farm_count";
		return farms == 1 ? Text.translatable(key + "_one") : Text.translatable(key, farms);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		if (currentRoom() > 0 && ui.cardHit(mouseX, mouseY, ui.view().collectionX(), currentY(), ui.view().flowWidth())) {
			ui.go(DreamTableScreenHandler.PAGE_WORK, DreamTableScreenHandler.BUTTON_BACK);
			return true;
		}
		if (queuedCount() > 0) {
			if (ui.buttonHit(mouseX, mouseY, ui.view().collectionX(), startY(ui.view(), queuedCount()) + currentRoom())) {
				if (ProjectState.locked(ui.handler())) {
					ui.message("gui.the_dream_table.farm_busy");
				} else {
					ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_START);
				}
				return true;
			}
			if (ui.buttonHit(mouseX, mouseY, ui.view().collectionX(), clearY(ui.view(), queuedCount()) + currentRoom())) {
				ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_CLEAR);
				return true;
			}
		}
		for (int index = 0; index < CATEGORIES.length; index++) {
			if (ui.cardHit(mouseX, mouseY, cardX(ui.view(), index), cardY(index), cardWidth(ui.view(), index))) {
				ui.go(DreamTableScreenHandler.PAGE_CATEGORY + index, DreamTableScreenHandler.BUTTON_CATEGORY + index);
				return true;
			}
		}
		return false;
	}

	@Override
	public int contentHeight() {
		return contentHeight(ui.view(), CATEGORIES.length, queuedCount()) + currentRoom();
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.choose");
	}

}
