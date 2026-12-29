package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.farm.FarmSmelter;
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

import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.page.FarmTexts.*;
import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * One finished farm from My Farms: where it is, whether it is running, its storage, and its condition. Keep Loaded
 * switches it on or off, Repair rebuilds only what is missing at this table, showing first what that takes, and Take
 * Down removes it and hands the blocks back: the first click turns the same button into a confirmation, with a warning
 * that names the farm, and it turns back after five seconds. A farm the mod no longer has can only be forgotten.
 * Farms that sell mobs open {@link FarmControlsPage} beside How It Works.
 */
public final class FarmPage implements TablePage {
	static final int CONTROLS = 0;
	static final int INFO = 1;
	static final int LOADED = 2;
	static final int REPAIR = 3;
	static final int TRACK = 4;
	static final int FAVORITE = 5;
	static final int TAKE_DOWN = 6;
	static final int BACK = 7;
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

	record ButtonPlacement(int x, int slot, int width) {
	}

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
			drawButton("back", context, Text.translatable("gui.the_dream_table.back"), null, BACK, mouseX, mouseY, true, false);
			return;
		}
		Text where = Text.translatable("gui.the_dream_table.farm_at", farm.where().getX(), farm.where().getY(), farm.where().getZ(),
				LoadedFarmsPage.dimension(farm.dimension()));
		LoadedFarmsPage.card(ui, context, farm, where, flowX(), ui.view().cardY(0), ui.view().flowWidth(), mouseX, mouseY);
		drawWrapped(context, summaryText(farm, LoadedFarmsView.viewer()), statusY(), Integer.MAX_VALUE, HINT);
		drawStorage(context, mouseX, mouseY);
		drawCondition(context, farm, mouseX, mouseY);
		drawAlerts(context, farm);
		if (hasControls(farm)) {
			drawButton("controls", context, Text.translatable("gui.the_dream_table.farm_controls"), farm, CONTROLS, mouseX, mouseY, true, false);
		}
		if (hasInfo(farm)) {
			drawButton("info", context, Text.translatable("gui.the_dream_table.info_button"), farm, INFO, mouseX, mouseY, true, false);
		}
		Text loadedReason = keepLoadedReason(LoadedFarmsView.limit(), farm.loaded(), farm.ownerQuotaFull(), farm.owned());
		reasonButton("keep_loaded", context, loadedLabel(farm, LoadedFarmsView.limit(), canLoad(farm)), loadedReason, farm, LOADED, mouseX, mouseY, farm.loaded());
		if (farm.available()) {
			FarmDetailsPayload details = LoadedFarmsView.details();
			boolean hasNeeds = details != null && !details.needs().isEmpty();
			boolean busy = ProjectState.locked(ui.handler());
			reasonButton("repair", context, busy ? Text.translatable("gui.the_dream_table.repair_table_busy") : repairLabel(farm, hasNeeds),
					repairReason(busy, farm.missing(), hasNeeds), farm, REPAIR, mouseX, mouseY, false);
		}
		drawButton("track", context, Text.translatable(farm.tracked() ? "gui.the_dream_table.untrack" : "gui.the_dream_table.track"),
				farm, TRACK, mouseX, mouseY, true, farm.tracked());
		drawButton("favorite", context, Text.translatable(farm.favorite() ? "gui.the_dream_table.unfavorite" : "gui.the_dream_table.favorite"),
				farm, FAVORITE, mouseX, mouseY, true, farm.favorite());
		if (farm.owned()) {
			ButtonPlacement takeDown = place(farm, TAKE_DOWN);
			if (farm.available()) {
				ui.destructiveButtonAt("take_down", context, Text.translatable(confirming(farm) ? "gui.the_dream_table.confirm_take_down" : "gui.the_dream_table.take_down"),
						takeDown.x(), slotY(takeDown.slot()), takeDown.width(), mouseX, mouseY, true);
			} else {
				ui.destructiveButtonAt("forget", context, Text.translatable("gui.the_dream_table.forget"),
						takeDown.x(), slotY(takeDown.slot()), takeDown.width(), mouseX, mouseY, true);
			}
		}
		drawButton("back", context, Text.translatable("gui.the_dream_table.back"), farm, BACK, mouseX, mouseY, true, false);
	}

	static boolean hasControls(FarmLoader.Entry farm) {
		if (farm == null || !farm.available()) {
			return false;
		}
		String id = infoId(farm);
		return !FarmMobs.of(id).isEmpty() || FarmSmelter.isSmelterId(id);
	}

	static boolean hasInfo(FarmLoader.Entry farm) {
		return farm != null && FarmInfo.hasInfo(infoId(farm));
	}

	/** The built-in farm whose help a finished farm shows; a farm kept on its own saved design has its original farm's. */
	static String infoId(FarmLoader.Entry farm) {
		return FarmTemplates.baseId(farm.farmId());
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		FarmLoader.Entry farm = farm();
		if (hitButton(farm, BACK, mouseX, mouseY)) {
			armedKey = "";
			ui.go(DreamTableScreenHandler.PAGE_LOADED, DreamTableScreenHandler.BUTTON_FARM_BACK);
			return true;
		}
		if (farm == null) {
			return false;
		}
		if (hasControls(farm) && hitButton(farm, CONTROLS, mouseX, mouseY)) {
			armedKey = "";
			ui.go(DreamTableScreenHandler.PAGE_FARM_CONTROLS, DreamTableScreenHandler.BUTTON_FARM_CONTROLS);
			return true;
		}
		if (hasInfo(farm) && hitButton(farm, INFO, mouseX, mouseY)) {
			armedKey = "";
			ui.go(DreamTableScreenHandler.PAGE_MY_FARM_INFO, DreamTableScreenHandler.BUTTON_MY_FARM_INFO);
			return true;
		}
		if (hitButton(farm, FAVORITE, mouseX, mouseY)) {
			LoadedFarmsView.preference(farm.key(), farm.favorite() ? FarmPreferencePayload.Operation.UNFAVORITE : FarmPreferencePayload.Operation.FAVORITE);
			return true;
		}
		if (hitButton(farm, TRACK, mouseX, mouseY)) {
			LoadedFarmsView.preference(farm.key(), farm.tracked() ? FarmPreferencePayload.Operation.UNTRACK : FarmPreferencePayload.Operation.TRACK);
			return true;
		}
		if (hitButton(farm, LOADED, mouseX, mouseY) && farm.owned() && LoadedFarmsView.limit() > 0) {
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
		if (farm.available() && hitButton(farm, REPAIR, mouseX, mouseY) && canRepair) {
			if (ProjectState.locked(ui.handler())) {
				ui.message("gui.the_dream_table.repair_busy");
				return true;
			}
			LoadedFarmsView.care(ui.handler().getTablePos(), farm.key(), FarmCarePayload.Action.REPAIR);
			ui.actions().click();
			return true;
		}
		if (!farm.owned()) {
			return false;
		}
		if (!farm.available()) {
			if (hitButton(farm, TAKE_DOWN, mouseX, mouseY)) {
				LoadedFarmsView.care(ui.handler().getTablePos(), farm.key(), FarmCarePayload.Action.FORGET);
				ui.actions().click();
				ui.go(DreamTableScreenHandler.PAGE_LOADED, DreamTableScreenHandler.BUTTON_FARM_BACK);
				return true;
			}
			return false;
		}
		if (hitButton(farm, TAKE_DOWN, mouseX, mouseY)) {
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

	private void drawButton(String key, DrawContext context, Text label, FarmLoader.Entry farm, int button, int mouseX, int mouseY, boolean enabled, boolean active) {
		ButtonPlacement rect = place(farm, button);
		ui.buttonAt(key, context, label, rect.x(), slotY(rect.slot()), rect.width(), mouseX, mouseY, enabled, active);
	}

	private boolean hitButton(FarmLoader.Entry farm, int button, double mouseX, double mouseY) {
		ButtonPlacement rect = place(farm, button);
		return ui.buttonHit(mouseX, mouseY, rect.x(), slotY(rect.slot()), rect.width());
	}

	/**
	 * A button that, when it can't be used, says why on its second line. {@code reason} null means it can be used.
	 * {@code active} marks a toggle that is on.
	 */
	private void reasonButton(String key, DrawContext context, Text label, Text reason, FarmLoader.Entry farm, int button, int mouseX, int mouseY, boolean active) {
		ButtonPlacement rect = place(farm, button);
		int y = slotY(rect.slot());
		if (reason == null) {
			ui.buttonAt(key, context, label, rect.x(), y, rect.width(), mouseX, mouseY, true, active);
		} else {
			ui.buttonAt(key, context, label, reason, rect.x(), y, rect.width(), mouseX, mouseY, false, active);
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
		return slotY(place(farm(), BACK).slot()) - ui.view().cardY(0) + PAD + BUTTON_HEIGHT + 8;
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

	private int slotY(int slot) {
		return ui.view().cardY(0) + layout().rows + slot * (BUTTON_HEIGHT + BUTTON_GAP);
	}

	private ButtonPlacement place(FarmLoader.Entry farm, int button) {
		if (farm == null) {
			return new ButtonPlacement(flowX(), 0, ui.view().flowWidth());
		}
		return placement(ui.view(), hasControls(farm), hasInfo(farm), farm.available(), farm.owned(), button);
	}

	/**
	 * Wide mode pairs buttons into four rows: [Controls, Info], [Keep Loaded, Repair], [Track, Favorite], [Take Down, Back].
	 * A button without a partner spans the whole line; compact mode stacks every present button one per line.
	 */
	static ButtonPlacement placement(Viewport view, boolean controls, boolean info, boolean repair, int button) {
		return placement(view, controls, info, repair, true, button);
	}

	static ButtonPlacement placement(Viewport view, boolean controls, boolean info, boolean repair, boolean takeDown, int button) {
		boolean wide = view.columnCount() > 1;
		int pair = button / 2;
		boolean right = button % 2 == 1;
		int slot = 0;
		for (int p = 0; p < pair; p++) {
			int count = pairCount(p, controls, info, repair, takeDown);
			slot += wide ? (count > 0 ? 1 : 0) : count;
		}
		int count = pairCount(pair, controls, info, repair, takeDown);
		boolean alone = count == 1;
		if (!wide) {
			if (right && !alone) {
				slot++;
			}
			return new ButtonPlacement(view.flowX(), slot, view.flowWidth());
		}
		if (alone) {
			return new ButtonPlacement(view.flowX(), slot, view.flowWidth());
		}
		return new ButtonPlacement(view.gridCardX(right ? 1 : 0), slot, CARD_WIDTH);
	}

	private static int pairCount(int pair, boolean controls, boolean info, boolean repair, boolean takeDown) {
		return switch (pair) {
			case 0 -> (controls ? 1 : 0) + (info ? 1 : 0);
			case 1 -> 1 + (repair ? 1 : 0);
			case 3 -> (takeDown ? 1 : 0) + 1;
			default -> 2;
		};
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
			rows = alerts + alertsHeight(farm, alertPage) + 4;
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
}
