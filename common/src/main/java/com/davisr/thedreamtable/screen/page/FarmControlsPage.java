package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.network.FarmDetailsPayload;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Controls for a finished farm: buying the mobs it needs and, for the Animal and Chicken Farms, feeding ready adults
 * in even numbers to breed them. Opened from {@link FarmPage}; Back returns there.
 */
public final class FarmControlsPage implements TablePage {
	private static final int STEP_WIDTH = 28;
	private static final int TITLE_HEIGHT = 12;
	private static final int SECTION_GAP = 10;

	private final PageContext ui;
	private final Map<FarmMobs.Mob, Integer> addAmounts = new EnumMap<>(FarmMobs.Mob.class);
	private final Map<FarmMobs.Mob, Integer> feedAmounts = new EnumMap<>(FarmMobs.Mob.class);
	private String lastKey = "";
	private int mobIndex;

	public FarmControlsPage(PageContext ui) {
		this.ui = ui;
	}

	private FarmLoader.Entry farm() {
		int index = LoadedFarmsView.selectedIndex();
		return index < 0 ? null : LoadedFarmsView.farms().get(index);
	}

	private static List<FarmMobs.Mob> mobs(FarmLoader.Entry farm) {
		return farm != null && farm.available() ? FarmMobs.of(FarmPage.infoId(farm)) : List.of();
	}

	private void syncSelection(FarmLoader.Entry farm) {
		String key = farm == null ? "" : farm.key();
		if (!key.equals(lastKey)) {
			lastKey = key;
			mobIndex = 0;
		}
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		LoadedFarmsView.ensure();
		FarmLoader.Entry farm = farm();
		syncSelection(farm);
		if (farm != null) {
			LoadedFarmsView.ensureDetails();
		}
		int x = flowX();
		int width = ui.view().flowWidth();
		if (farm == null) {
			ui.flowNote(context, Text.translatable(LoadedFarmsView.received() ? "gui.the_dream_table.farm_gone" : "gui.the_dream_table.loaded_waiting"),
					ui.view().cardY(0) + 8, HINT);
			ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"), x, backY(null), width, mouseX, mouseY, true, false);
			return;
		}
		List<FarmMobs.Mob> mobs = mobs(farm);
		if (!mobs.isEmpty()) {
			int shownIndex = mobIndex % mobs.size();
			FarmMobs.Mob mob = mobs.get(shownIndex);
			FarmDetailsPayload details = LoadedFarmsView.details();
			int mobCount = details != null && shownIndex < details.mobCounts().size() ? details.mobCounts().get(shownIndex) : FarmLoader.UNKNOWN;
			int readyCount = details != null && shownIndex < details.readyCounts().size() ? details.readyCounts().get(shownIndex) : FarmLoader.UNKNOWN;
			drawMobs(context, mob, mobs.size() > 1, mobCount, mouseX, mouseY);
			if (mob.canFeed()) {
				drawFood(context, mob, readyCount, mouseX, mouseY);
			}
		}
		ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"), x, backY(farm), width, mouseX, mouseY, true, false);
	}

	private void drawMobs(DrawContext context, FarmMobs.Mob mob, boolean swap, int mobCount, int mouseX, int mouseY) {
		int x = flowX();
		int width = ui.view().flowWidth();
		int headerY = mobsHeaderY();
		Text count = mobCount < 0 ? Text.literal("?") : Text.translatable("gui.the_dream_table.controls_count", mobCount, mob.max());
		int countWidth = ui.painter().text().getWidth(count);
		ui.painter().fitted(context, Text.translatable("gui.the_dream_table.controls_mobs"), x, headerY, Math.max(0, width - countWidth - 6), NAME, false);
		context.drawText(ui.painter().text(), count, x + width - countWidth, headerY, HINT, false);

		int y = mobsRowY();
		int amount = addAmounts.getOrDefault(mob, 1);
		ui.buttonAt("mob_less", context, Text.literal("-"), x, y, STEP_WIDTH, mouseX, mouseY, true, false);
		ui.buttonAt("mob_add", context, Text.translatable("gui.the_dream_table.mobs_add", amount, mob.type().getName()),
				Text.translatable("gui.the_dream_table.mobs_cost", amount * mob.price(), mob.item().getName()),
				mobButtonX(), y, mobButtonWidth(swap), mouseX, mouseY, true, false);
		ui.buttonAt("mob_more", context, Text.literal("+"), moreX(swap), y, STEP_WIDTH, mouseX, mouseY, true, false);
		if (swap) {
			ui.buttonAt("mob_swap", context, Text.literal("\u21C4"), swapX(), y, STEP_WIDTH, mouseX, mouseY, true, false);
		}
	}

	private void drawFood(DrawContext context, FarmMobs.Mob mob, int readyCount, int mouseX, int mouseY) {
		int x = flowX();
		int width = ui.view().flowWidth();
		ui.painter().fitted(context, Text.translatable("gui.the_dream_table.controls_food"), x, foodHeaderY(), width, NAME, false);

		int y = foodRowY();
		int amount = feedAmounts.getOrDefault(mob, 2);
		int cost = amount * FarmMobs.FOOD_PER_ANIMAL;
		Text detail = readyCount < 0
				? Text.translatable("gui.the_dream_table.mobs_cost", cost, mob.food().getName())
				: Text.translatable("gui.the_dream_table.mobs_feed_cost_ready", cost, mob.food().getName(), readyCount);
		ui.buttonAt("feed_less", context, Text.literal("-"), x, y, STEP_WIDTH, mouseX, mouseY, true, false);
		ui.buttonAt("feed_run", context, Text.translatable("gui.the_dream_table.mobs_feed", amount, mob.type().getName()),
				detail, mobButtonX(), y, mobButtonWidth(false), mouseX, mouseY, true, false);
		ui.buttonAt("feed_more", context, Text.literal("+"), moreX(false), y, STEP_WIDTH, mouseX, mouseY, true, false);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		FarmLoader.Entry farm = farm();
		syncSelection(farm);
		int x = flowX();
		int width = ui.view().flowWidth();
		if (ui.buttonHit(mouseX, mouseY, x, backY(farm), width)) {
			ui.go(DreamTableScreenHandler.PAGE_FARM, DreamTableScreenHandler.BUTTON_FARM_OPEN);
			return true;
		}
		if (farm == null) {
			return false;
		}
		List<FarmMobs.Mob> mobs = mobs(farm);
		if (mobs.isEmpty()) {
			return false;
		}
		FarmMobs.Mob mob = mobs.get(mobIndex % mobs.size());
		if (clickMobs(farm, mobs, mob, mouseX, mouseY)) {
			ui.actions().click();
			return true;
		}
		if (mob.canFeed() && clickFood(farm, mob, mouseX, mouseY)) {
			ui.actions().click();
			return true;
		}
		return false;
	}

	private boolean clickMobs(FarmLoader.Entry farm, List<FarmMobs.Mob> mobs, FarmMobs.Mob mob, double mouseX, double mouseY) {
		int amount = addAmounts.getOrDefault(mob, 1);
		boolean swap = mobs.size() > 1;
		int y = mobsRowY();
		if (ui.buttonHit(mouseX, mouseY, flowX(), y, STEP_WIDTH)) {
			addAmounts.put(mob, stepAmount(amount, -1, mob.max()));
		} else if (ui.buttonHit(mouseX, mouseY, moreX(swap), y, STEP_WIDTH)) {
			addAmounts.put(mob, stepAmount(amount, 1, mob.max()));
		} else if (swap && ui.buttonHit(mouseX, mouseY, swapX(), y, STEP_WIDTH)) {
			mobIndex = (mobIndex + 1) % mobs.size();
		} else if (ui.buttonHit(mouseX, mouseY, mobButtonX(), y, mobButtonWidth(swap))) {
			LoadedFarmsView.addMobs(ui.handler().getTablePos(), farm.key(), mob, amount);
		} else {
			return false;
		}
		return true;
	}

	private boolean clickFood(FarmLoader.Entry farm, FarmMobs.Mob mob, double mouseX, double mouseY) {
		int amount = feedAmounts.getOrDefault(mob, 2);
		int y = foodRowY();
		if (ui.buttonHit(mouseX, mouseY, flowX(), y, STEP_WIDTH)) {
			feedAmounts.put(mob, stepEvenAmount(amount, -1, mob.max()));
		} else if (ui.buttonHit(mouseX, mouseY, moreX(false), y, STEP_WIDTH)) {
			feedAmounts.put(mob, stepEvenAmount(amount, 1, mob.max()));
		} else if (ui.buttonHit(mouseX, mouseY, mobButtonX(), y, mobButtonWidth(false))) {
			LoadedFarmsView.feedMobs(ui.handler().getTablePos(), farm.key(), mob, amount);
		} else {
			return false;
		}
		return true;
	}

	/** Steps a buy amount between 1 and {@code max}, wrapping both ways. */
	static int stepAmount(int amount, int delta, int max) {
		return Math.floorMod(amount - 1 + delta, max) + 1;
	}

	/** Steps a feed amount in even numbers between 2 and the highest even number up to {@code max}, wrapping both ways. */
	static int stepEvenAmount(int amount, int delta, int max) {
		int steps = Math.max(1, max / 2);
		int index = Math.max(0, amount / 2 - 1);
		return (Math.floorMod(index + delta, steps) + 1) * 2;
	}

	@Override
	public int contentHeight() {
		return backY(farm()) - ui.view().cardY(0) + PAD + BUTTON_HEIGHT + 8;
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.farm_controls");
	}

	private int flowX() {
		return ui.view().flowX();
	}

	private int mobsHeaderY() {
		return ui.view().cardY(0);
	}

	private int mobsRowY() {
		return mobsHeaderY() + TITLE_HEIGHT;
	}

	private int foodHeaderY() {
		return mobsRowY() + BUTTON_HEIGHT + SECTION_GAP;
	}

	private int foodRowY() {
		return foodHeaderY() + TITLE_HEIGHT;
	}

	private int backY(FarmLoader.Entry farm) {
		if (farm == null) {
			return ui.view().cardY(0) + 28;
		}
		List<FarmMobs.Mob> mobs = mobs(farm);
		if (mobs.isEmpty()) {
			return ui.view().cardY(0);
		}
		FarmMobs.Mob mob = mobs.get(mobIndex % mobs.size());
		int lastRow = mob.canFeed() ? foodRowY() : mobsRowY();
		return lastRow + BUTTON_HEIGHT + SECTION_GAP;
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

	private int swapX() {
		return flowX() + ui.view().flowWidth() - STEP_WIDTH;
	}
}
