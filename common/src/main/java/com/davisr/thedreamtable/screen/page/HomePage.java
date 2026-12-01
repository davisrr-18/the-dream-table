package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.MenuArt;
import com.davisr.thedreamtable.screen.ui.Rounded;
import com.davisr.thedreamtable.screen.ui.layout.MenuLayout;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FurnaceBlock;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * The home page of the side menu window, laid out in the design's units: the current project with its progress, four
 * quick actions, the two big choices (Farms and Utilities) and the head of the build queue.
 */
public final class HomePage implements TablePage {
	static final UiRect PROJECT = new UiRect(177, 76, 326, 126);
	static final UiRect ACTIONS = new UiRect(513, 76, 299, 130);
	static final UiRect CHOOSE = new UiRect(177, 213, 386, 224);
	static final UiRect QUEUE = new UiRect(573, 213, 239, 224);
	static final UiRect FARMS = new UiRect(191, 250, 169, 173);
	static final UiRect UTILITIES = new UiRect(378, 250, 171, 173);
	static final int QUEUE_ROWS = 3;
	private static final Map<String, EntityType<? extends LivingEntity>> MOB_FARMS = Map.of(
			"chicken", EntityType.CHICKEN, "creeper", EntityType.CREEPER, "iron_golem", EntityType.IRON_GOLEM,
			"animal", EntityType.COW, "mob_dark_room", EntityType.ZOMBIE);

	private record Region(UiRect bounds, boolean enabled, Runnable action) {
	}

	private final PageContext ui;
	private final Runnable leave;
	private final List<Region> regions = new ArrayList<>();
	private Canvas canvas;
	private int mouseX;
	private int mouseY;

	/** @param leave closes the menu, for the Back action */
	public HomePage(PageContext ui, Runnable leave) {
		this.ui = ui;
		this.leave = leave;
	}

	static UiRect action(int index) {
		return new UiRect(522 + index * 73, 116, 64, 76);
	}

	static UiRect queueRow(int index) {
		return new UiRect(585, 254 + index * 42, 215, 37);
	}

	static UiRect queueButton(int index) {
		return new UiRect(585 + index * 110, 393, 103, 33);
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		MenuLayout layout = ui.view().menu();
		if (layout == null) {
			return;
		}
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		regions.clear();
		try (Canvas open = new Canvas(context, layout)) {
			canvas = open;
			drawProject();
			drawActions();
			drawChoices();
			drawQueue();
		}
		canvas = null;
	}

	private void drawProject() {
		panel(PROJECT, "gui.the_dream_table.group_current");
		String farm = ui.farm();
		Rounded.box(canvas.context(), 191, 116, 78, 76, 6, PANEL, EDGE);
		if (farm.isEmpty()) {
			canvas.text(Text.translatable("gui.the_dream_table.no_project"), Face.NAME, 282, 140, 210, NAME, Align.LEFT);
			canvas.text(Text.translatable("gui.the_dream_table.no_project_hint"), Face.STATUS, 282, 163, 210, HINT, Align.LEFT);
			return;
		}
		int total = ui.handler().getTotal();
		boolean started = total > 0 && ui.handler().getPhase() != ProjectState.IDLE;
		int done = started ? ui.handler().getBuildIndex() : 0;
		int percent = started ? done * 100 / total : 0;
		// The narrator reads the label, so it carries what the card shows.
		region("current", Text.empty().append(SessionQueue.name(farm)).append(", ").append(state()).append(", " + percent + "%"),
				new UiRect(187, 112, 308, 84), true, () -> ui.go(DreamTableScreenHandler.PAGE_WORK, DreamTableScreenHandler.BUTTON_BACK));
		drawFarm(farm);
		canvas.text(SessionQueue.name(farm), Face.NAME, 282, 132, 210, NAME, Align.LEFT);
		canvas.text(state(), Face.STATUS, 282, 163, 210, HINT, Align.LEFT);
		DrawContext context = canvas.context();
		Rounded.fill(context, 282, 178, 165, 6, 3, TRACK);
		if (started && done > 0) {
			Rounded.gradient(context, 282, 178, Math.max(6, 165 * done / total), 6, 3, BLUE, BLUE_DEEP);
		}
		canvas.text(Text.literal(percent + "%"), Face.PERCENT, 485, 181, 34, NAME, Align.RIGHT);
	}

	private Text state() {
		String key = switch (ui.handler().getPhase()) {
			case ProjectState.BUILDING -> "state_building";
			case ProjectState.BLOCKED -> "state_blocked";
			case ProjectState.DONE -> "done_short";
			case ProjectState.WAITING -> "state_waiting";
			case ProjectState.PAUSED -> "state_paused";
			default -> "current_open";
		};
		return Text.translatable("gui.the_dream_table." + key);
	}

	private void drawFarm(String farm) {
		String base = FarmTemplates.baseId(farm);
		EntityType<? extends LivingEntity> mob = MOB_FARMS.get(base);
		if (mob != null) {
			MenuArt.mob(canvas.context(), mob, 196, 118, 68, 68);
		} else {
			canvas.item(FarmOptions.byId(farm).map(option -> option.icon().getDefaultStack()).orElseGet(() -> new ItemStack(Items.STRUCTURE_BLOCK)), 202, 126, 56);
		}
	}

	private void drawActions() {
		panel(ACTIONS, "gui.the_dream_table.group_actions");
		boolean project = !ui.farm().isEmpty();
		tile(0, "gui.the_dream_table.info_button", Items.WRITABLE_BOOK.getDefaultStack(), project && FarmInfo.hasInfo(ui.farm()),
				() -> ui.go(DreamTableScreenHandler.PAGE_FARM_INFO, DreamTableScreenHandler.BUTTON_FARM_INFO));
		tile(1, "gui.the_dream_table.materials", Items.BARREL.getDefaultStack(), project,
				() -> ui.go(DreamTableScreenHandler.PAGE_MATERIALS, DreamTableScreenHandler.BUTTON_MATERIALS));
		tile(2, "gui.the_dream_table.requirements", Items.PAPER.getDefaultStack(), project,
				() -> ui.go(DreamTableScreenHandler.PAGE_REQUIREMENTS, DreamTableScreenHandler.BUTTON_REQUIREMENTS));
		tile(3, "gui.the_dream_table.back", ItemStack.EMPTY, true, leave);
	}

	private void tile(int index, String key, ItemStack icon, boolean enabled, Runnable action) {
		UiRect tile = action(index);
		Text label = Text.translatable(key);
		boolean hovered = region("action_" + index, label, tile, enabled, action);
		canvas.card(tile.x(), tile.y(), tile.width(), tile.height(), 6, enabled ? hovered ? CARD_FILL_HOVER : CARD_FILL : DISABLED_FILL, hovered ? BLUE : EDGE);
		if (icon.isEmpty()) {
			canvas.icon("back", tile.x() + 32, tile.y() + 28, NAME);
		} else {
			canvas.item(icon, tile.x() + 18, tile.y() + 14, 28);
		}
		canvas.text(label, Face.TILE, tile.x() + 32, tile.y() + 59, 60, enabled ? NAME : MUTED, Align.CENTER);
		ring("action_" + index, tile);
	}

	private void drawChoices() {
		panel(CHOOSE, "gui.the_dream_table.group_choose");
		hero("farms", FARMS, "gui.the_dream_table.group_farms", "gui.the_dream_table.farms_line", 0xFF3A86C4, 0xFF163F69,
				() -> ui.go(DreamTableScreenHandler.PAGE_FARMS_HUB, DreamTableScreenHandler.BUTTON_FARMS_HUB));
		DrawContext context = canvas.context();
		MenuArt.block(context, Blocks.WHEAT.getDefaultState().with(CropBlock.AGE, CropBlock.MAX_AGE), FARMS.x() + 2, 355, 62);
		MenuArt.mob(context, EntityType.COW, FARMS.x() + 38, 332, 84, 78);
		canvas.item(Items.CREEPER_HEAD.getDefaultStack(), FARMS.x() + 124, 337, 34);
		MenuArt.mob(context, EntityType.CHICKEN, FARMS.x() + 112, 369, 48, 46);
		int smelters = Category.SMELTERS.ordinal();
		hero("utilities", UTILITIES, "gui.the_dream_table.group_utilities", "gui.the_dream_table.utilities_line", 0xFF40536E, 0xFF162236,
				() -> ui.go(DreamTableScreenHandler.PAGE_CATEGORY + smelters, DreamTableScreenHandler.BUTTON_CATEGORY + smelters));
		MenuArt.block(context, Blocks.FURNACE.getDefaultState(), UTILITIES.x() + 6, 355, 64);
		MenuArt.block(context, Blocks.BLAST_FURNACE.getDefaultState().with(FurnaceBlock.LIT, true), UTILITIES.x() + 54, 349, 70);
		MenuArt.block(context, Blocks.SMOKER.getDefaultState().with(FurnaceBlock.LIT, true), UTILITIES.x() + 114, 337, 50);
		MenuArt.block(context, Blocks.FURNACE.getDefaultState().with(FurnaceBlock.LIT, true), UTILITIES.x() + 112, 373, 52);
	}

	/** A big choice card; its two lines of text share one language entry, split at the line break. */
	private void hero(String key, UiRect card, String title, String lines, int top, int bottom, Runnable action) {
		Text name = Text.translatable(title);
		boolean hovered = region(key, name, card, true, action);
		Rounded.shadow(canvas.context(), card.x(), card.y(), card.width(), card.height(), 8, 6, 3, 0.18F);
		Rounded.gradient(canvas.context(), card.x(), card.y(), card.width(), card.height(), 8, top, bottom);
		if (hovered) {
			Rounded.ring(canvas.context(), card.x(), card.y(), card.width(), card.height(), 8, 0, 2, CYAN);
		}
		int middle = card.x() + card.width() / 2;
		canvas.text(Text.literal(name.getString().toUpperCase(Locale.ROOT)), Face.HERO, middle, card.y() + 25, card.width() - 12, TITLE, Align.CENTER);
		String[] words = Text.translatable(lines).getString().split("\n", 2);
		for (int line = 0; line < words.length; line++) {
			canvas.text(Text.literal(words[line]), Face.BODY, middle, card.y() + 50 + line * 16, card.width() - 12, TITLE, Align.CENTER);
		}
		ring(key, card);
	}

	private void drawQueue() {
		panel(QUEUE, "gui.the_dream_table.group_queue");
		List<String> queued = ui.handler().getQueuedFarms();
		if (queued.isEmpty()) {
			canvas.text(Text.translatable("gui.the_dream_table.queue_none"), Face.STATUS, 692, 291, 200, HINT, Align.CENTER);
		}
		for (int index = 0; index < Math.min(QUEUE_ROWS, queued.size()); index++) {
			UiRect row = queueRow(index);
			Text entry = Text.translatable("gui.the_dream_table.queue_entry", SessionQueue.name(queued.get(index)), index + 1);
			boolean hovered = region("queued_" + index, entry, row, true, this::openQueue);
			canvas.card(row.x(), row.y(), row.width(), row.height(), 6, CARD_FILL, hovered ? BLUE : EDGE);
			Rounded.fill(canvas.context(), row.x() + 5, row.y() + 6, 24, 25, 5, PANEL);
			canvas.text(Text.literal(Integer.toString(index + 1)), Face.NUMBER, row.x() + 17, row.y() + 19, 20, NAME, Align.CENTER);
			canvas.text(SessionQueue.name(queued.get(index)), Face.QUEUE, row.x() + 37, row.y() + 19, 112, NAME, Align.LEFT);
			canvas.text(Text.translatable(index == 0 ? "gui.the_dream_table.queue_entry_next" : "gui.the_dream_table.queue_entry_waiting"),
					Face.STATE, row.x() + 205, row.y() + 19, 54, index == 0 ? BLUE : HINT, Align.RIGHT);
			ring("queued_" + index, row);
		}
		queueButton(0, "queue_clear", "trash", "gui.the_dream_table.queue_clear", !queued.isEmpty(),
				() -> ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_CLEAR));
		queueButton(1, "queue_view", "queue", "gui.the_dream_table.queue_view", true, this::openQueue);
	}

	private void openQueue() {
		ui.go(DreamTableScreenHandler.PAGE_QUEUE, DreamTableScreenHandler.BUTTON_TAB_QUEUE);
	}

	private void queueButton(int index, String key, String icon, String translation, boolean enabled, Runnable action) {
		UiRect button = queueButton(index);
		Text label = Text.translatable(translation);
		boolean hovered = region(key, label, button, enabled, action);
		canvas.card(button.x(), button.y(), button.width(), button.height(), 6, enabled ? hovered ? CARD_FILL_HOVER : CARD_FILL : DISABLED_FILL, hovered ? BLUE : EDGE);
		int color = enabled ? NAME : MUTED;
		canvas.icon(icon, button.x() + 19, button.y() + 16, color);
		canvas.text(label, Face.BUTTON, button.x() + 36, button.y() + 17, 62, color, Align.LEFT);
		ring(key, button);
	}

	private void panel(UiRect bounds, String key) {
		canvas.panel(bounds.x(), bounds.y(), bounds.width(), bounds.height(),
				Text.literal(Text.translatable(key).getString().toUpperCase(Locale.ROOT)));
	}

	/** Registers a clickable part, given in design units, and says whether the mouse is over it while it is usable. */
	private boolean region(String key, Text label, UiRect design, boolean enabled, Runnable action) {
		UiRect bounds = ui.view().menu().rect(design.x(), design.y(), design.width(), design.height());
		regions.add(new Region(bounds, enabled, action));
		ui.region(key, label, bounds, enabled);
		return enabled && ui.view().hit(mouseX, mouseY, bounds.x(), bounds.y(), bounds.width(), bounds.height());
	}

	private void ring(String key, UiRect design) {
		if (ui.focused(key)) {
			ui.painter().focusRing(canvas.context(), design.x(), design.y(), design.width(), design.height());
		}
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		for (Region region : regions) {
			UiRect bounds = region.bounds();
			if (ui.view().hit(mouseX, mouseY, bounds.x(), bounds.y(), bounds.width(), bounds.height())) {
				if (region.enabled()) {
					region.action().run();
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public int contentHeight() {
		return 0;
	}

	@Override
	public Text subtitle() {
		return Text.empty();
	}
}
