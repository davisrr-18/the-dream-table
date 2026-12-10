package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.network.FarmAlertsPayload;
import com.davisr.thedreamtable.network.FarmCarePayload;
import com.davisr.thedreamtable.network.FarmDetailsPayload;
import com.davisr.thedreamtable.network.FarmPreferencePayload;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.Viewport;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.davisr.thedreamtable.screen.page.FarmTexts.*;
import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * One finished farm from My Farms: where it is, whether it is running, its storage, and its condition. Keep Loaded
 * switches it on or off, Repair rebuilds only what is missing at this table, showing first what that takes, and Take
 * Down removes it and hands the blocks back: the first click turns the same button into a confirmation, with a warning
 * that names the farm, and it turns back after five seconds. A farm the mod no longer has can only be forgotten. How It
 * Works, the first button, opens the same help page the Work page does. A farm that needs mobs sells them above it,
 * in one row with the amount between a minus and a plus, and a button that swaps to its other mobs.
 */
public final class FarmPage implements TablePage {
	static final int LOADED = 0;
	static final int REPAIR = 1;
	static final int TRACK = 2;
	static final int FAVORITE = 3;
	static final int TAKE_DOWN = 4;
	private static final long CONFIRM_MS = 5000L;
	/** Clicks sooner than this after arming are the tail of a double click, not a confirmation. */
	private static final long DOUBLE_CLICK_MS = 500L;
	private static final int ITEM_SPACING = 21;
	private static final int ITEM_SIZE = 16;
	private static final int ITEM_ROW_HEIGHT = 28;
	private static final int LINE_HEIGHT = 10;
	/** Room under the condition line for the items a repair takes, or the four lines of the Take Down warning. */
	private static final int NEEDS_HEIGHT = 40;

	private final PageContext ui;
	/** The farm whose Take Down waits for its confirming click, and when it started waiting; empty when none does. */
	private String armedKey = "";
	private long armedAt;
	private String acknowledged = "";
	private Layout layout;
	/** How many of each mob the player picked to buy; one until changed. */
	private final Map<FarmMobs.Mob, Integer> amounts = new EnumMap<>(FarmMobs.Mob.class);
	private static final int STEP_WIDTH = 28;
	/** Which of the farm's mobs the row shows. */
	private int mobIndex;

	public FarmPage(PageContext ui) {
		this.ui = ui;
	}

	private FarmLoader.Entry farm() {
		int index = LoadedFarmsView.selectedIndex();
		return index < 0 ? null : LoadedFarmsView.farms().get(index);
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		LoadedFarmsView.ensure();
		FarmLoader.Entry farm = farm();
		if (farm != null) {
			LoadedFarmsView.ensureDetails();
		}
		syncAlerts(farm);
		if (farm == null) {
			ui.flowNote(context, Text.translatable(LoadedFarmsView.received() ? "gui.the_dream_table.farm_gone" : "gui.the_dream_table.loaded_waiting"),
					ui.view().cardY(0) + 8, HINT);
			ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"), buttonX(backRow(null)), rowY(backRow(null)), buttonWidth(backRow(null)), mouseX, mouseY, true, false);
			return;
		}
		Text where = Text.translatable("gui.the_dream_table.farm_at", farm.where().getX(), farm.where().getY(), farm.where().getZ(),
				LoadedFarmsPage.dimension(farm.dimension()));
		LoadedFarmsPage.card(ui, context, farm, where, flowX(), ui.view().cardY(0), ui.view().flowWidth(), mouseX, mouseY);
		drawWrapped(context, summaryText(farm, LoadedFarmsView.viewer()), statusY(), Integer.MAX_VALUE, HINT);
		drawStorage(context, mouseX, mouseY);
		drawCondition(context, farm, mouseX, mouseY);
		drawAlerts(context, farm);
		drawMobs(context, farm, mouseX, mouseY);
		drawInfo(context, farm, mouseX, mouseY);
		Text loadedReason = keepLoadedReason(LoadedFarmsView.limit(), farm.loaded(), farm.ownerQuotaFull());
		reasonButton("keep_loaded", context, loadedLabel(farm, LoadedFarmsView.limit(), canLoad(farm)), loadedReason, LOADED, mouseX, mouseY, farm.loaded());
		if (farm.available()) {
			FarmDetailsPayload details = LoadedFarmsView.details();
			boolean hasNeeds = details != null && !details.needs().isEmpty();
			boolean busy = ProjectState.locked(ui.handler());
			reasonButton("repair", context, busy ? Text.translatable("gui.the_dream_table.repair_table_busy") : repairLabel(farm, hasNeeds),
					repairReason(busy, farm.missing(), hasNeeds), REPAIR, mouseX, mouseY, false);
		}
		ui.buttonAt("track", context, Text.translatable(farm.tracked() ? "gui.the_dream_table.untrack" : "gui.the_dream_table.track"),
				buttonX(row(farm, TRACK)), rowY(row(farm, TRACK)), buttonWidth(row(farm, TRACK)), mouseX, mouseY, true, farm.tracked());
		ui.buttonAt("favorite", context, Text.translatable(farm.favorite() ? "gui.the_dream_table.unfavorite" : "gui.the_dream_table.favorite"),
				buttonX(row(farm, FAVORITE)), rowY(row(farm, FAVORITE)), buttonWidth(row(farm, FAVORITE)), mouseX, mouseY, true, farm.favorite());
		if (farm.available()) {
			ui.destructiveButtonAt("take_down", context, Text.translatable(confirming(farm) ? "gui.the_dream_table.confirm_take_down" : "gui.the_dream_table.take_down"),
					buttonX(takeDownRow(farm)), rowY(takeDownRow(farm)), buttonWidth(takeDownRow(farm)), mouseX, mouseY, true);
		} else {
			ui.destructiveButtonAt("forget", context, Text.translatable("gui.the_dream_table.forget"), buttonX(takeDownRow(farm)), rowY(takeDownRow(farm)), buttonWidth(takeDownRow(farm)), mouseX, mouseY, true);
		}
		ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"), buttonX(backRow(farm)), rowY(backRow(farm)), buttonWidth(backRow(farm)), mouseX, mouseY, true, false);
	}

	private static List<FarmMobs.Mob> mobs(FarmLoader.Entry farm) {
		return farm != null && farm.available() ? FarmMobs.of(infoId(farm)) : List.of();
	}

	/** One row for all the farm's mobs: the shown one between minus and plus, and a swap button when there is another. */
	private void drawMobs(DrawContext context, FarmLoader.Entry farm, int mouseX, int mouseY) {
		List<FarmMobs.Mob> mobs = mobs(farm);
		if (mobs.isEmpty()) {
			return;
		}
		FarmMobs.Mob mob = shown(mobs);
		int amount = amounts.getOrDefault(mob, 1);
		boolean swap = mobs.size() > 1;
		int y = mobY();
		ui.buttonAt("mob_less", context, Text.literal("-"), flowX(), y, STEP_WIDTH, mouseX, mouseY, true, false);
		ui.buttonAt("mob_add", context, Text.translatable("gui.the_dream_table.mobs_add", amount, mob.type().getName()),
				Text.translatable("gui.the_dream_table.mobs_cost", amount * mob.price(), mob.item().getName()),
				mobButtonX(), y, mobButtonWidth(swap), mouseX, mouseY, true, false);
		ui.buttonAt("mob_more", context, Text.literal("+"), moreX(swap), y, STEP_WIDTH, mouseX, mouseY, true, false);
		if (swap) {
			ui.buttonAt("mob_swap", context, Text.literal("\u21C4"), swapX(), y, STEP_WIDTH, mouseX, mouseY, true, false);
		}
	}

	private FarmMobs.Mob shown(List<FarmMobs.Mob> mobs) {
		return mobs.get(mobIndex % mobs.size());
	}

	/** The amount after a click on minus or plus, wrapping so one minus from 1 picks the most the farm takes. */
	static int stepAmount(int amount, int delta, int max) {
		return Math.floorMod(amount - 1 + delta, max) + 1;
	}

	private boolean clickMobs(FarmLoader.Entry farm, double mouseX, double mouseY) {
		List<FarmMobs.Mob> mobs = mobs(farm);
		if (mobs.isEmpty()) {
			return false;
		}
		FarmMobs.Mob mob = shown(mobs);
		int amount = amounts.getOrDefault(mob, 1);
		boolean swap = mobs.size() > 1;
		int y = mobY();
		if (ui.buttonHit(mouseX, mouseY, flowX(), y, STEP_WIDTH)) {
			amounts.put(mob, stepAmount(amount, -1, mob.max()));
		} else if (ui.buttonHit(mouseX, mouseY, moreX(swap), y, STEP_WIDTH)) {
			amounts.put(mob, stepAmount(amount, 1, mob.max()));
		} else if (swap && ui.buttonHit(mouseX, mouseY, swapX(), y, STEP_WIDTH)) {
			mobIndex = (mobIndex + 1) % mobs.size();
		} else if (ui.buttonHit(mouseX, mouseY, mobButtonX(), y, mobButtonWidth(swap))) {
			LoadedFarmsView.addMobs(ui.handler().getTablePos(), farm.key(), mob, amount);
		} else {
			return false;
		}
		ui.actions().click();
		return true;
	}

	private int mobY() {
		return ui.view().cardY(0) + layout().mobs;
	}

	private int mobButtonX() {
		return flowX() + STEP_WIDTH + BUTTON_GAP;
	}

	private int mobButtonWidth(boolean swap) {
		return moreX(swap) - BUTTON_GAP - mobButtonX();
	}

	private int moreX(boolean swap) {
		return swap ? swapX() - BUTTON_GAP - STEP_WIDTH : swapX();
	}

	/** The last place of the row, which plus takes when there is no swap button. */
	private int swapX() {
		return flowX() + ui.view().flowWidth() - STEP_WIDTH;
	}

	private void drawInfo(DrawContext context, FarmLoader.Entry farm, int mouseX, int mouseY) {
		if (FarmInfo.hasInfo(infoId(farm))) {
			ui.buttonAt("info", context, Text.translatable("gui.the_dream_table.info_button"), flowX(), infoButtonY(), mouseX, mouseY, true, false);
		}
	}

	private int infoButtonY() {
		return ui.view().cardY(0) + layout().rows;
	}

	/** The built-in farm whose help a finished farm shows; a farm kept on its own saved design has its original farm's. */
	static String infoId(FarmLoader.Entry farm) {
		return FarmTemplates.baseId(farm.farmId());
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		FarmLoader.Entry farm = farm();
		if (ui.buttonHit(mouseX, mouseY, buttonX(backRow(farm)), rowY(backRow(farm)), buttonWidth(backRow(farm)))) {
			armedKey = "";
			ui.go(DreamTableScreenHandler.PAGE_LOADED, DreamTableScreenHandler.BUTTON_FARM_BACK);
			return true;
		}
		if (farm == null) {
			return false;
		}
		if (clickMobs(farm, mouseX, mouseY)) {
			armedKey = "";
			return true;
		}
		if (FarmInfo.hasInfo(infoId(farm)) && ui.buttonHit(mouseX, mouseY, flowX(), infoButtonY())) {
			armedKey = "";
			ui.go(DreamTableScreenHandler.PAGE_MY_FARM_INFO, DreamTableScreenHandler.BUTTON_MY_FARM_INFO);
			return true;
		}
		if (ui.buttonHit(mouseX, mouseY, buttonX(row(farm, FAVORITE)), rowY(row(farm, FAVORITE)), buttonWidth(row(farm, FAVORITE)))) {
			LoadedFarmsView.preference(farm.key(), farm.favorite() ? FarmPreferencePayload.Operation.UNFAVORITE : FarmPreferencePayload.Operation.FAVORITE);
			return true;
		}
		if (ui.buttonHit(mouseX, mouseY, buttonX(row(farm, TRACK)), rowY(row(farm, TRACK)), buttonWidth(row(farm, TRACK)))) {
			LoadedFarmsView.preference(farm.key(), farm.tracked() ? FarmPreferencePayload.Operation.UNTRACK : FarmPreferencePayload.Operation.TRACK);
			return true;
		}
		if (ui.buttonHit(mouseX, mouseY, buttonX(LOADED), rowY(LOADED), buttonWidth(LOADED)) && LoadedFarmsView.limit() > 0) {
			if (!canLoad(farm)) {
				ui.actions().message(Text.translatable("gui.the_dream_table.loaded_full", LoadedFarmsView.limit()));
				return true;
			}
			LoadedFarmsView.toggle(farm.key());
			ui.actions().click();
			return true;
		}
		FarmDetailsPayload details = LoadedFarmsView.details();
		boolean canRepair = farm.missing() != 0 || (details != null && !details.needs().isEmpty());
		if (farm.available() && ui.buttonHit(mouseX, mouseY, buttonX(REPAIR), rowY(REPAIR), buttonWidth(REPAIR)) && canRepair) {
			if (ProjectState.locked(ui.handler())) {
				ui.message("gui.the_dream_table.repair_busy");
				return true;
			}
			LoadedFarmsView.care(ui.handler().getTablePos(), farm.key(), FarmCarePayload.Action.REPAIR);
			ui.actions().click();
			return true;
		}
		if (!farm.available()) {
			if (ui.buttonHit(mouseX, mouseY, buttonX(takeDownRow(farm)), rowY(takeDownRow(farm)), buttonWidth(takeDownRow(farm)))) {
				LoadedFarmsView.care(ui.handler().getTablePos(), farm.key(), FarmCarePayload.Action.FORGET);
				ui.actions().click();
				ui.go(DreamTableScreenHandler.PAGE_LOADED, DreamTableScreenHandler.BUTTON_FARM_BACK);
				return true;
			}
			return false;
		}
		if (ui.buttonHit(mouseX, mouseY, buttonX(takeDownRow(farm)), rowY(takeDownRow(farm)), buttonWidth(takeDownRow(farm)))) {
			if (!confirming(farm)) {
				armedKey = farm.key();
				armedAt = Util.getMeasuringTimeMs();
				ui.actions().click();
				ui.hint("gui.the_dream_table.take_down_click", LoadedFarmsPage.name(farm));
			} else if (confirms(Util.getMeasuringTimeMs() - armedAt)) {
				armedKey = "";
				LoadedFarmsView.care(ui.handler().getTablePos(), farm.key(), FarmCarePayload.Action.TAKE_DOWN);
				ui.actions().click();
				ui.go(DreamTableScreenHandler.PAGE_LOADED, DreamTableScreenHandler.BUTTON_FARM_BACK);
			}
			return true;
		}
		return false;
	}

	/** Storage use, the items held with their counts, and the farm's block count, from the latest {@link FarmDetailsPayload}. */
	private void drawStorage(DrawContext context, int mouseX, int mouseY) {
		FarmDetailsPayload details = LoadedFarmsView.details();
		drawWrapped(context, storageText(details), storageY(), Integer.MAX_VALUE, NAME);
		if (details != null) {
			drawItems(context, details.items(), details.counts(), itemsY(), "gui.the_dream_table.item_stored", mouseX, mouseY);
			drawWrapped(context, infoText(details), blocksY(), Integer.MAX_VALUE, HINT);
			Text production = productionText(details);
			if (production != null) {
				drawWrapped(context, production, productionY(), Integer.MAX_VALUE, NAME);
				drawItems(context, productionItems(details), details.perHour(), productionItemsY(), "gui.the_dream_table.item_per_hour", mouseX, mouseY);
			}
		}
	}

	/** Lines the text takes when wrapped to the page, at least one so an empty spot keeps its room. */
	private int lines(Text text) {
		return text == null ? 1 : Math.max(1, ui.painter().text().wrapLines(text, ui.view().flowWidth()).size());
	}

	/**
	 * How much of the farm stands: blocks missing, which Repair places, and blocks the player changed, which it leaves.
	 * Below, the items the missing blocks take, or, while Take Down waits for its second click, what it will do.
	 */
	private void drawCondition(DrawContext context, FarmLoader.Entry farm, int mouseX, int mouseY) {
		FarmDetailsPayload details = LoadedFarmsView.details();
		if (details == null || !farm.available()) {
			return;
		}
		drawWrapped(context, condition(details), conditionY(), Integer.MAX_VALUE, HINT);
		if (confirming(farm)) {
			int y = needsY();
			int bottom = needsY() + NEEDS_HEIGHT;
			y = drawWrapped(context, takeDownWarning(farm), y, bottom, NAME);
			drawWrapped(context, Text.translatable("gui.the_dream_table.take_down_returns"), y, bottom, HINT);
			return;
		}
		drawItems(context, details.needs(), details.needCounts(), needsY(), "gui.the_dream_table.item_needed", mouseX, mouseY);
	}

	/** The farm's active alerts, in red, as the last lines of its description. */
	private void drawAlerts(DrawContext context, FarmLoader.Entry farm) {
		int y = alertsY();
		for (Text alert : AlertText.lines(farm, LoadedFarmsView.alerts())) {
			y = drawWrapped(context, alert, y, Integer.MAX_VALUE, ERROR);
		}
	}

	/**
	 * Asks for the farm's alert page when the list says it has an alert, and acknowledges the events of the page once it
	 * arrives and is drawn. Done by {@link #draw} only, never by the height math.
	 */
	private void syncAlerts(FarmLoader.Entry farm) {
		if (farm == null || farm.alerts() <= 0) {
			return;
		}
		LoadedFarmsView.ensureAlerts();
		FarmAlertsPayload page = LoadedFarmsView.alerts();
		if (page != null && !acknowledged.equals(page.token())) {
			LoadedFarmsView.acknowledgeAlerts(page);
			acknowledged = page.token();
		}
	}

	/** Draws the text wrapped from y, stopping before bottom, and returns where the next line goes. */
	private int drawWrapped(DrawContext context, Text text, int y, int bottom, int color) {
		for (OrderedText line : ui.painter().text().wrapLines(text, ui.view().flowWidth())) {
			if (y + LINE_HEIGHT > bottom) {
				break;
			}
			context.drawText(ui.painter().text(), line, flowX(), y, color, false);
			y += LINE_HEIGHT;
		}
		return y;
	}

	/** Draws the icons with their short counts; hovering one shows the item's name and the exact count under {@code countKey}. */
	private void drawItems(DrawContext context, List<String> items, List<Integer> counts, int y, String countKey, int mouseX, int mouseY) {
		int x = flowX();
		for (int index = 0; index < items.size(); index++) {
			Identifier id = Identifier.tryParse(items.get(index));
			if (id == null || !Registries.ITEM.containsId(id)) {
				continue;
			}
			int itemX = x + itemXOffset(index);
			int itemY = y + itemRow(index) * ITEM_ROW_HEIGHT;
			ItemStack stack = new ItemStack(Registries.ITEM.get(id));
			context.drawItem(stack, itemX, itemY);
			context.drawText(ui.painter().text(), shortCount(counts.get(index)), itemX, itemY + 17, HINT, false);
			ui.hoverItem(stack, Text.translatable(countKey, String.format(Locale.ROOT, "%,d", counts.get(index))).formatted(Formatting.GRAY), itemX, itemY, mouseX, mouseY);
		}
	}

	static int itemXOffset(int index) {
		return index % itemColumns() * ITEM_SPACING;
	}

	static int itemRow(int index) {
		return index / itemColumns();
	}

	static int itemRows(int itemCount) {
		return itemCount == 0 ? 0 : (itemCount - 1) / itemColumns() + 1;
	}

	private static int itemColumns() {
		return (CARD_WIDTH - ITEM_SIZE) / ITEM_SPACING + 1;
	}

	private static int itemHeight(List<String> items) {
		return Math.max(ITEM_ROW_HEIGHT, itemRows(items.size()) * ITEM_ROW_HEIGHT);
	}

	/** Off when the server turned keeping farms loaded off, or when the limit is reached and this farm isn't one of them. */
	private static boolean canLoad(FarmLoader.Entry farm) {
		return LoadedFarmsView.limit() > 0 && (farm.loaded() || !farm.ownerQuotaFull());
	}

	/**
	 * A button that, when it can't be used, says why on its second line. {@code reason} null means it can be used.
	 * {@code active} marks a toggle that is on.
	 */
	private void reasonButton(String key, DrawContext context, Text label, Text reason, int row, int mouseX, int mouseY, boolean active) {
		if (reason == null) {
			ui.buttonAt(key, context, label, buttonX(row), rowY(row), buttonWidth(row), mouseX, mouseY, true, active);
		} else {
			ui.buttonAt(key, context, label, reason, buttonX(row), rowY(row), buttonWidth(row), mouseX, mouseY, false, active);
		}
	}

	private boolean confirming(FarmLoader.Entry farm) {
		return farm.key().equals(armedKey) && armed(Util.getMeasuringTimeMs() - armedAt);
	}

	/** Whether the Take Down button still asks for confirmation this long after the first click. */
	static boolean armed(long elapsed) {
		return elapsed < CONFIRM_MS;
	}

	/** Whether a click this long after the first one takes the farm down. */
	static boolean confirms(long elapsed) {
		return elapsed >= DOUBLE_CLICK_MS && armed(elapsed);
	}

	@Override
	public int contentHeight() {
		return rowY(backRow(farm())) - ui.view().cardY(0) + PAD + BUTTON_HEIGHT + 8;
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.my_farms");
	}

	private int statusY() {
		return ui.view().cardY(0) + layout().status;
	}

	private int flowX() {
		return ui.view().flowX();
	}

	private int storageY() {
		return ui.view().cardY(0) + layout().storage;
	}

	private int itemsY() {
		return ui.view().cardY(0) + layout().items;
	}

	private int blocksY() {
		return ui.view().cardY(0) + layout().blocks;
	}

	private int productionY() {
		return ui.view().cardY(0) + layout().production;
	}

	private int productionItemsY() {
		return ui.view().cardY(0) + layout().productionItems;
	}

	private int conditionY() {
		return ui.view().cardY(0) + layout().condition;
	}

	private int needsY() {
		return ui.view().cardY(0) + layout().needs;
	}

	/** Under everything else the farm shows, so a farm without an alert looks as it did before. */
	private int alertsY() {
		return ui.view().cardY(0) + layout().alerts;
	}

	/** The y of a button that follows How It Works. */
	private int rowY(int row) {
		FarmLoader.Entry farm = farm();
		boolean help = farm != null && FarmInfo.hasInfo(infoId(farm));
		return ui.view().cardY(0) + layout().rows + slot(ui.view(), row, help) * (BUTTON_HEIGHT + BUTTON_GAP);
	}

	/** Where a row sits counting How It Works, which takes the first place on farms that have help; in wide mode two rows share a line. */
	static int slot(Viewport view, int row, boolean help) {
		return (view.columnCount() > 1 ? row / 2 : row) + (help ? 1 : 0);
	}

	/** In wide mode the buttons after How It Works pair into the two grid columns; one left alone on the last line spans both. */
	static int buttonX(Viewport view, int row, int count) {
		return view.columnCount() <= 1 || alone(row, count) ? view.flowX() : view.gridCardX(row % 2);
	}

	static int buttonWidth(Viewport view, int row, int count) {
		return view.columnCount() <= 1 || alone(row, count) ? view.flowWidth() : CARD_WIDTH;
	}

	private static boolean alone(int row, int count) {
		return row == count - 1 && row % 2 == 0;
	}

	private int buttonX(int row) {
		return farm() == null ? flowX() : buttonX(ui.view(), row, buttonCount());
	}

	private int buttonWidth(int row) {
		return farm() == null ? ui.view().flowWidth() : buttonWidth(ui.view(), row, buttonCount());
	}

	private int buttonCount() {
		return backRow(farm()) + 1;
	}

	/**
	 * Where each text block below the card starts, relative to the card's top. Each block wraps to as many lines as it
	 * needs and what follows moves down with it, so the offsets are worked out once per change of the inputs, not on
	 * every call: they are asked for hundreds of times per frame.
	 */
	private Layout layout() {
		FarmLoader.Entry farm = farm();
		FarmDetailsPayload details = LoadedFarmsView.details();
		FarmAlertsPayload alertPage = LoadedFarmsView.alerts();
		String summary = farm == null ? "" : summaryText(farm, LoadedFarmsView.viewer()).getString();
		int width = ui.view().flowWidth();
		Layout current = layout;
		if (current == null || current.width != width || current.farm != farm || current.details != details || current.alertPage != alertPage || !current.summary.equals(summary)) {
			current = new Layout(farm, details, alertPage, summary, width);
			layout = current;
		}
		return current;
	}

	/** The page's own snapshot of the text offsets for one set of inputs, compared by identity. */
	private final class Layout {
		private final FarmLoader.Entry farm;
		private final FarmDetailsPayload details;
		private final FarmAlertsPayload alertPage;
		private final String summary;
		private final int width;
		private final int status;
		private final int storage;
		private final int items;
		private final int blocks;
		private final int production;
		private final int productionItems;
		private final int condition;
		private final int needs;
		private final int alerts;
		private final int mobs;
		private final int rows;

		private Layout(FarmLoader.Entry farm, FarmDetailsPayload details, FarmAlertsPayload alertPage, String summary, int width) {
			this.farm = farm;
			this.details = details;
			this.alertPage = alertPage;
			this.summary = summary;
			this.width = width;
			status = CARD_HEIGHT + 8;
			storage = status + (farm == null ? 1 : lines(summaryText(farm, LoadedFarmsView.viewer()))) * LINE_HEIGHT + 3;
			items = storage + lines(storageText(details)) * LINE_HEIGHT + 2;
			blocks = items + itemHeight(details == null ? List.of() : details.items());
			production = blocks + (details == null ? 1 : lines(infoText(details))) * LINE_HEIGHT + 2;
			Text productionText = productionText(details);
			productionItems = production + (productionText == null ? 0 : lines(productionText) * LINE_HEIGHT + 2);
			List<String> shown = productionItems(details);
			condition = productionItems + (shown.isEmpty() ? 0 : itemHeight(shown));
			needs = condition + (details == null ? 1 : lines(condition(details))) * LINE_HEIGHT + 2;
			alerts = needs + Math.max(NEEDS_HEIGHT, itemHeight(details == null ? List.of() : details.needs()));
			mobs = alerts + alertsHeight(farm, alertPage) + 4;
			rows = mobs + (mobs(farm).isEmpty() ? 0 : BUTTON_HEIGHT + BUTTON_GAP);
		}

		private int alertsHeight(FarmLoader.Entry farm, FarmAlertsPayload alertPage) {
			if (farm == null || farm.alerts() <= 0) {
				return 0;
			}
			// At least a line per alert the list announced, so the buttons don't move down when the alert page arrives.
			int height = 0;
			for (Text alert : AlertText.lines(farm, alertPage)) {
				height += lines(alert) * LINE_HEIGHT;
			}
			return Math.max(height, farm.alerts() * LINE_HEIGHT) + 2;
		}
	}

	/** The row a button takes on this farm: a farm the mod no longer has has no Repair, so what follows it moves up. */
	static int row(FarmLoader.Entry farm, int row) {
		return farm != null && !farm.available() && row > REPAIR ? row - 1 : row;
	}

	/** The row of Take Down, which Forget takes for a farm the mod no longer has. */
	static int takeDownRow(FarmLoader.Entry farm) {
		return row(farm, TAKE_DOWN);
	}

	/** Back is last. */
	static int backRow(FarmLoader.Entry farm) {
		return row(farm, TAKE_DOWN + 1);
	}

}
