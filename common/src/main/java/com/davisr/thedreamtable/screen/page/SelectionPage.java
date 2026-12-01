package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.Viewport;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * The home page. While the table holds a project, its card with the build's progress goes back to it, and quick actions
 * open its help, materials and requirements. Below, the categories to choose from and the queued farms, in the order they
 * will be built, with the buttons that start or drop the queue. On wide screens the two halves stand side by side; on
 * compact ones everything is one column, the queue first.
 */
public final class SelectionPage implements TablePage {
	private static final Category[] CATEGORIES = Category.values();

	/** Room a group's heading takes above its cards. */
	static final int HEADING = 14;
	/** The home page starts a little higher than a list, so a project fits without scrolling. */
	private static final int RAISE = 4;
	static final int ACTION_HEIGHT = 13;
	private static final int ACTION_GAP = 2;
	/** Between the cards of both halves, so their rows line up and Up and Down stay in one column. */
	private static final int ROW_GAP = 3;
	/** Heading, card, a small gap and the progress bar. */
	static final int PROJECT_HEIGHT = HEADING + CARD_HEIGHT + 3 + 6;
	static final int ACTIONS_HEIGHT = HEADING + 3 * ACTION_HEIGHT + 2 * ACTION_GAP;

	private record Action(String key, String label, int page, int button) {
	}

	private final PageContext ui;

	public SelectionPage(PageContext ui) {
		this.ui = ui;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		if (hasProject()) {
			drawProject(context, mouseX, mouseY);
			drawActions(context, mouseX, mouseY);
		}
		// Tab follows the drawing order: on one column the queue stands above the categories.
		if (ui.view().columnCount() == 1) {
			drawQueue(context, mouseX, mouseY);
			drawCategories(context, mouseX, mouseY);
		} else {
			drawCategories(context, mouseX, mouseY);
			drawQueue(context, mouseX, mouseY);
		}
	}

	private void drawProject(DrawContext context, int mouseX, int mouseY) {
		Viewport view = ui.view();
		int x = view.collectionX();
		int y = top(view);
		heading(context, "gui.the_dream_table.group_current", x, y);
		ItemStack icon = icon(ui.farm());
		int done = ui.handler().getBuildIndex();
		int total = ui.handler().getTotal();
		boolean started = total > 0 && ui.handler().getPhase() != ProjectState.IDLE;
		Text status = started ? Text.translatable("gui.the_dream_table.home_progress", done * 100 / total, done, total)
				: Text.translatable("gui.the_dream_table.current_open");
		ui.cardAt("current", context, icon, SessionQueue.name(ui.farm()), status, x, y + HEADING, CARD_WIDTH, mouseX, mouseY, true, true);
		ui.painter().progress(context, x, y + HEADING + CARD_HEIGHT + 3, CARD_WIDTH, started ? done : 0, total);
	}

	private void drawActions(DrawContext context, int mouseX, int mouseY) {
		Viewport view = ui.view();
		int x = actionsX(view);
		heading(context, "gui.the_dream_table.group_actions", x, actionsY(view));
		List<Action> actions = actions();
		for (int index = 0; index < actions.size(); index++) {
			Action action = actions.get(index);
			ui.chipAt(action.key(), context, Text.translatable(action.label()), x, actionY(view, index), CARD_WIDTH, ACTION_HEIGHT, mouseX, mouseY);
		}
	}

	/** The project's own pages; help only for a farm that has it, as on the Work page. */
	private List<Action> actions() {
		List<Action> actions = new ArrayList<>();
		if (FarmInfo.hasInfo(ui.farm())) {
			actions.add(new Action("info", "gui.the_dream_table.info_button", DreamTableScreenHandler.PAGE_FARM_INFO, DreamTableScreenHandler.BUTTON_FARM_INFO));
		}
		actions.add(new Action("materials", "gui.the_dream_table.materials", DreamTableScreenHandler.PAGE_MATERIALS, DreamTableScreenHandler.BUTTON_MATERIALS));
		actions.add(new Action("requirements", "gui.the_dream_table.requirements", DreamTableScreenHandler.PAGE_REQUIREMENTS, DreamTableScreenHandler.BUTTON_REQUIREMENTS));
		return actions;
	}

	private void drawCategories(DrawContext context, int mouseX, int mouseY) {
		Viewport view = ui.view();
		Category current = Category.of(ui.farm()).orElse(null);
		heading(context, "gui.the_dream_table.group_choose", view.collectionX(), categoryY(view, 0, hasProject(), queuedCount()) - HEADING);
		for (int index = 0; index < CATEGORIES.length; index++) {
			Category category = CATEGORIES[index];
			ui.cardAt("category." + category.name().toLowerCase(Locale.ROOT), context, category.icon().getDefaultStack(), category.title(), count(category),
					view.collectionX(), categoryY(view, index, hasProject(), queuedCount()), CARD_WIDTH, mouseX, mouseY, category == current, true);
		}
	}

	/** The queued farms, one under the other, numbered in building order. The cards only inform. */
	private void drawQueue(DrawContext context, int mouseX, int mouseY) {
		Viewport view = ui.view();
		List<String> queued = ui.handler().getQueuedFarms();
		// One column has no room to spare for an empty queue.
		if (queued.isEmpty() && view.columnCount() == 1) {
			return;
		}
		int x = queueX(view);
		heading(context, "gui.the_dream_table.group_queue", x, queueY(view, hasProject()));
		if (queued.isEmpty()) {
			ui.painter().draw(context, Text.translatable("gui.the_dream_table.queue_none"), x, queueCardY(view, 0, hasProject()) + 3, HINT);
			return;
		}
		for (int index = 0; index < queued.size(); index++) {
			String farm = queued.get(index);
			ui.cardAt("queued_" + index, context, icon(farm), Text.translatable("gui.the_dream_table.queue_entry", SessionQueue.name(farm), index + 1),
					Text.translatable(index == 0 ? "gui.the_dream_table.queue_entry_next" : "gui.the_dream_table.queue_entry_waiting"),
					x, queueCardY(view, index, hasProject()), CARD_WIDTH, mouseX, mouseY, false, true);
		}
		// A queue nobody started waits for this button; Clear Queue drops it. Neither holds items, so neither can lose any.
		ui.buttonAt("queue_start", context, Text.translatable("gui.the_dream_table.queue_start"), x, startY(view, queued.size(), hasProject()), mouseX, mouseY, !ProjectState.locked(ui.handler()), true);
		ui.buttonAt("queue_clear", context, Text.translatable("gui.the_dream_table.queue_clear"), x, clearY(view, queued.size(), hasProject()), mouseX, mouseY, true, false);
	}

	private static ItemStack icon(String farm) {
		return FarmOptions.byId(farm).map(option -> option.icon().getDefaultStack()).orElseGet(() -> new ItemStack(Items.STRUCTURE_BLOCK));
	}

	private boolean hasProject() {
		return !ui.farm().isEmpty();
	}

	private int queuedCount() {
		return ui.handler().getQueuedFarms().size();
	}

	static int top(Viewport view) {
		return view.cardY(0) - RAISE;
	}

	/** The room the project and its quick actions take at the top: side by side on two columns, stacked on one. */
	static int projectRoom(boolean project, int columns) {
		if (!project) {
			return 0;
		}
		return columns > 1 ? Math.max(PROJECT_HEIGHT, ACTIONS_HEIGHT) + ROW_GAP : PROJECT_HEIGHT + CARD_GAP + ACTIONS_HEIGHT + CARD_GAP;
	}

	static int actionsX(Viewport view) {
		return view.gridCardX(view.columnCount() - 1);
	}

	static int actionsY(Viewport view) {
		return top(view) + (view.columnCount() > 1 ? 0 : PROJECT_HEIGHT + CARD_GAP);
	}

	static int actionY(Viewport view, int index) {
		return actionsY(view) + HEADING + index * (ACTION_HEIGHT + ACTION_GAP);
	}

	static int queueX(Viewport view) {
		return view.gridCardX(view.columnCount() - 1);
	}

	/** The queue's heading. */
	static int queueY(Viewport view, boolean project) {
		return top(view) + projectRoom(project, view.columnCount());
	}

	static int queueCardY(Viewport view, int index, boolean project) {
		return queueY(view, project) + HEADING + index * (CARD_HEIGHT + ROW_GAP);
	}

	static int startY(Viewport view, int queued, boolean project) {
		return queueCardY(view, queued, project);
	}

	static int clearY(Viewport view, int queued, boolean project) {
		return startY(view, queued, project) + BUTTON_HEIGHT + BUTTON_GAP;
	}

	/** The room a queue takes: its heading, one card per farm and the two buttons. */
	static int queueRoom(int queued) {
		return queued == 0 ? 0 : HEADING + queued * (CARD_HEIGHT + ROW_GAP) + 2 * BUTTON_HEIGHT + BUTTON_GAP + CARD_GAP;
	}

	/** On one column the categories stand under the queue; on two they start beside it. */
	static int categoryY(Viewport view, int index, boolean project, int queued) {
		int above = view.columnCount() > 1 ? 0 : queueRoom(queued);
		return queueY(view, project) + above + HEADING + index * (CARD_HEIGHT + ROW_GAP);
	}

	static int contentHeight(Viewport view, boolean project, int queued) {
		int categories = HEADING + CATEGORIES.length * (CARD_HEIGHT + ROW_GAP) - ROW_GAP;
		int body = view.columnCount() > 1 ? Math.max(categories, queueRoom(queued)) : queueRoom(queued) + categories;
		return PAD - RAISE + projectRoom(project, view.columnCount()) + body;
	}

	private void heading(DrawContext context, String key, int x, int y) {
		ui.painter().heading(context, Text.translatable(key), x, y + 3, CARD_WIDTH);
	}

	private static Text count(Category category) {
		int farms = category.farms().size();
		// Smelters are machines that process the player's items, not farms.
		String key = category == Category.SMELTERS ? "gui.the_dream_table.machine_count" : "gui.the_dream_table.farm_count";
		return farms == 1 ? Text.translatable(key + "_one") : Text.translatable(key, farms);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		Viewport view = ui.view();
		boolean project = hasProject();
		if (project && ui.cardHit(mouseX, mouseY, view.collectionX(), top(view) + HEADING, CARD_WIDTH)) {
			ui.go(DreamTableScreenHandler.PAGE_WORK, DreamTableScreenHandler.BUTTON_BACK);
			return true;
		}
		if (project) {
			List<Action> actions = actions();
			for (int index = 0; index < actions.size(); index++) {
				if (view.hit(mouseX, mouseY, actionsX(view), actionY(view, index), CARD_WIDTH, ACTION_HEIGHT)) {
					ui.go(actions.get(index).page(), actions.get(index).button());
					return true;
				}
			}
		}
		if (queuedCount() > 0) {
			if (ui.buttonHit(mouseX, mouseY, queueX(view), startY(view, queuedCount(), project))) {
				if (ProjectState.locked(ui.handler())) {
					ui.message("gui.the_dream_table.farm_busy");
				} else {
					ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_START);
				}
				return true;
			}
			if (ui.buttonHit(mouseX, mouseY, queueX(view), clearY(view, queuedCount(), project))) {
				ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_CLEAR);
				return true;
			}
		}
		for (int index = 0; index < CATEGORIES.length; index++) {
			if (ui.cardHit(mouseX, mouseY, view.collectionX(), categoryY(view, index, project, queuedCount()), CARD_WIDTH)) {
				ui.go(DreamTableScreenHandler.PAGE_CATEGORY + index, DreamTableScreenHandler.BUTTON_CATEGORY + index);
				return true;
			}
		}
		return false;
	}

	@Override
	public int contentHeight() {
		return contentHeight(ui.view(), hasProject(), queuedCount());
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.choose");
	}

}
