package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.MaterialLedger;
import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.farm.FarmSmelter;
import com.davisr.thedreamtable.farm.FarmWool;
import com.davisr.thedreamtable.network.FarmDetailsPayload;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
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
	static final int HEADER_HEIGHT = 18;
	static final int BOX_INSET = 6;
	static final int INNER_GAP = 6;
	static final int BAR_HEIGHT = 6;
	static final int ROW_HEIGHT = 20;
	static final int KIND_GAP = 4;
	static final int STEP_WIDTH = 20;
	static final int VALUE_WIDTH = 24;
	static final int STEP_GAP = 2;
	static final int SECTION_GAP = 10;

	record Layout(int mobsTop, int mobsHeight, int barY, int kindY, int buyAmountY, int buyButtonY,
			int foodTop, int foodHeight, int feedAmountY, int feedButtonY, int changeAnimalY, int backY) {
		static Layout of(int top, boolean hasKinds, boolean canFeed) {
			return of(top, hasKinds, canFeed, false);
		}

		static Layout of(int top, boolean hasKinds, boolean canFeed, boolean canChangeAnimal) {
			int barY = top + HEADER_HEIGHT + 1 + INNER_GAP;
			int kindY = hasKinds ? barY + BAR_HEIGHT + INNER_GAP : -1;
			int buyAmountY = hasKinds ? kindY + ROW_HEIGHT + INNER_GAP : barY + BAR_HEIGHT + INNER_GAP;
			int buyButtonY = buyAmountY + ROW_HEIGHT + INNER_GAP;
			int mobsHeight = buyButtonY + BUTTON_HEIGHT + BOX_INSET - top;
			int foodTop = -1;
			int foodHeight = 0;
			int feedAmountY = -1;
			int feedButtonY = -1;
			int afterBlocks;
			if (canFeed) {
				foodTop = top + mobsHeight + SECTION_GAP;
				feedAmountY = foodTop + HEADER_HEIGHT + 1 + INNER_GAP;
				feedButtonY = feedAmountY + ROW_HEIGHT + INNER_GAP;
				foodHeight = feedButtonY + BUTTON_HEIGHT + BOX_INSET - foodTop;
				afterBlocks = foodTop + foodHeight + SECTION_GAP;
			} else {
				afterBlocks = top + mobsHeight + SECTION_GAP;
			}
			int changeAnimalY = canChangeAnimal ? afterBlocks : -1;
			int backY = canChangeAnimal ? changeAnimalY + BUTTON_HEIGHT + BUTTON_GAP : afterBlocks;
			return new Layout(top, mobsHeight, barY, kindY, buyAmountY, buyButtonY,
					foodTop, foodHeight, feedAmountY, feedButtonY, changeAnimalY, backY);
		}
	}

	record ChooserLayout(int boxTop, int boxHeight, int firstButtonY, int backY) {
		static ChooserLayout of(int top, int count) {
			int firstButtonY = top + HEADER_HEIGHT + 1 + INNER_GAP;
			int buttonsHeight = count * BUTTON_HEIGHT + Math.max(0, count - 1) * INNER_GAP;
			int boxHeight = firstButtonY + buttonsHeight + BOX_INSET - top;
			return new ChooserLayout(top, boxHeight, firstButtonY, top + boxHeight + SECTION_GAP);
		}

		int buttonY(int index) {
			return firstButtonY + index * (BUTTON_HEIGHT + INNER_GAP);
		}
	}

	private final PageContext ui;
	private final Map<FarmMobs.Mob, Integer> addAmounts = new EnumMap<>(FarmMobs.Mob.class);
	private final Map<FarmMobs.Mob, Integer> feedAmounts = new EnumMap<>(FarmMobs.Mob.class);
	private final SmelterControlsSection smelter = new SmelterControlsSection();
	private final WoolControlsSection wool = new WoolControlsSection();
	private String lastKey = "";
	private FarmMobs.Mob lastAnimal;
	private boolean choosingAnimal;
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

	private static boolean isAnimalFarm(FarmLoader.Entry farm) {
		return farm != null && farm.available() && "animal".equals(FarmPage.infoId(farm));
	}

	private static boolean isSmelterFarm(FarmLoader.Entry farm) {
		return farm != null && farm.available() && FarmSmelter.isSmelterId(FarmPage.infoId(farm));
	}

	private static boolean isWoolFarm(FarmLoader.Entry farm) {
		return farm != null && farm.available() && FarmWool.isWoolId(FarmPage.infoId(farm));
	}

	boolean showingChooser(FarmLoader.Entry farm) {
		return isAnimalFarm(farm) && (farm.animal() == null || choosingAnimal);
	}

	private void syncSelection(FarmLoader.Entry farm) {
		String key = farm == null ? "" : farm.key();
		if (!key.equals(lastKey)) {
			lastKey = key;
			mobIndex = 0;
			choosingAnimal = false;
			lastAnimal = farm == null ? null : farm.animal();
			smelter.reset();
			wool.reset();
		} else if (farm != null && farm.animal() != lastAnimal) {
			lastAnimal = farm.animal();
			choosingAnimal = false;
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
		if (isSmelterFarm(farm)) {
			smelter.draw(ui, context, farm, LoadedFarmsView.details(), x, width, mouseX, mouseY);
			return;
		}
		List<FarmMobs.Mob> mobs = mobs(farm);
		if (showingChooser(farm) && !mobs.isEmpty()) {
			drawChooser(context, farm, mobs, x, width, mouseX, mouseY);
			return;
		}
		if (!mobs.isEmpty()) {
			boolean animalFarm = isAnimalFarm(farm);
			boolean woolFarm = isWoolFarm(farm);
			int shownIndex = animalFarm ? Math.max(0, mobs.indexOf(farm.animal())) : mobIndex % mobs.size();
			FarmMobs.Mob mob = mobs.get(shownIndex);
			boolean hasKinds = !animalFarm && mobs.size() > 1;
			Layout layout = Layout.of(ui.view().cardY(0), hasKinds, mob.canFeed(), animalFarm);
			FarmDetailsPayload details = LoadedFarmsView.details();
			int mobCount = details != null && shownIndex < details.mobCounts().size() ? details.mobCounts().get(shownIndex) : FarmLoader.UNKNOWN;
			int readyCount = details != null && shownIndex < details.readyCounts().size() ? details.readyCounts().get(shownIndex) : FarmLoader.UNKNOWN;
			drawMobs(context, mobs, shownIndex, mob, hasKinds, mobCount, layout, x, width, mouseX, mouseY);
			if (mob.canFeed()) {
				drawFood(context, mob, readyCount, layout, x, width, mouseX, mouseY);
			}
			int backY = layout.backY();
			if (woolFarm) {
				wool.draw(ui, context, farm, details, layout.backY(), x, width, mouseX, mouseY);
				backY = WoolControlsSection.Layout.of(layout.backY()).backY();
			}
			if (animalFarm) {
				ui.buttonAt("change_animal", context, Text.translatable("gui.the_dream_table.controls_change_animal"),
						x, layout.changeAnimalY(), width, mouseX, mouseY, true, false);
			}
			ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"), x, backY, width, mouseX, mouseY, true, false);
			return;
		}
		ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"), x, ui.view().cardY(0), width, mouseX, mouseY, true, false);
	}

	private void drawChooser(DrawContext context, FarmLoader.Entry farm, List<FarmMobs.Mob> animals, int x, int width, int mouseX, int mouseY) {
		ChooserLayout chooser = ChooserLayout.of(ui.view().cardY(0), animals.size());
		ui.painter().section(context, x, chooser.boxTop(), width, chooser.boxHeight(), HEADER_HEIGHT,
				Text.translatable("gui.the_dream_table.controls_which_animal"), Text.empty());
		int innerX = x + BOX_INSET;
		int innerWidth = width - BOX_INSET * 2;
		for (int index = 0; index < animals.size(); index++) {
			FarmMobs.Mob animal = animals.get(index);
			ui.animalButtonAt("animal_" + index, context, animal, animal.type().getName(),
					innerX, chooser.buttonY(index), innerWidth, mouseX, mouseY, animal == farm.animal());
		}
		ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"), x, chooser.backY(), width, mouseX, mouseY, true, false);
	}

	private void drawMobs(DrawContext context, List<FarmMobs.Mob> mobs, int shownIndex, FarmMobs.Mob mob, boolean hasKinds, int mobCount,
			Layout layout, int x, int width, int mouseX, int mouseY) {
		Text status = mobCount < 0 ? Text.literal("?") : Text.translatable("gui.the_dream_table.controls_count", mobCount, mob.max());
		ui.painter().section(context, x, layout.mobsTop(), width, layout.mobsHeight(), HEADER_HEIGHT,
				Text.translatable("gui.the_dream_table.controls_mobs"), status);
		int innerX = x + BOX_INSET;
		int innerWidth = width - BOX_INSET * 2;
		ui.painter().progress(context, innerX, layout.barY(), innerWidth, mobCount < 0 ? 0 : Math.min(mobCount, mob.max()), mob.max());
		if (hasKinds) {
			for (int index = 0; index < mobs.size(); index++) {
				ui.chipAt("mob_kind_" + index, context, mobs.get(index).type().getName(),
						kindX(innerX, innerWidth, mobs.size(), index), layout.kindY(),
						kindWidth(innerWidth, mobs.size(), index), ROW_HEIGHT, mouseX, mouseY, index == shownIndex);
			}
		}
		int amount = addAmounts.getOrDefault(mob, 1);
		drawStepper(context, "mob", Text.translatable("gui.the_dream_table.controls_amount"), amount, innerX, innerWidth, layout.buyAmountY(), mouseX, mouseY);
		Text detail = buyDetail(mob, amount, heldInInventory(mob.item()), ui.actions().creative());
		ui.buttonAt("mob_add", context, Text.translatable("gui.the_dream_table.mobs_add", amount, mob.type().getName()),
				detail, innerX, layout.buyButtonY(), innerWidth, mouseX, mouseY, true, true);
	}

	private void drawFood(DrawContext context, FarmMobs.Mob mob, int readyCount, Layout layout, int x, int width, int mouseX, int mouseY) {
		Text status = readyCount < 0 ? Text.empty() : Text.translatable("gui.the_dream_table.controls_ready", readyCount);
		ui.painter().section(context, x, layout.foodTop(), width, layout.foodHeight(), HEADER_HEIGHT,
				Text.translatable("gui.the_dream_table.controls_food"), status);
		int innerX = x + BOX_INSET;
		int innerWidth = width - BOX_INSET * 2;
		int amount = feedAmounts.getOrDefault(mob, 2);
		drawStepper(context, "feed", Text.translatable("gui.the_dream_table.controls_feed_amount"), amount, innerX, innerWidth, layout.feedAmountY(), mouseX, mouseY);
		Text detail = feedDetail(mob, amount, ui.actions().creative());
		ui.buttonAt("feed_run", context, Text.translatable("gui.the_dream_table.mobs_feed", amount, mob.type().getName()),
				detail, innerX, layout.feedButtonY(), innerWidth, mouseX, mouseY, true, true);
	}

	private void drawStepper(DrawContext context, String prefix, Text label, int amount, int innerX, int innerWidth, int y, int mouseX, int mouseY) {
		int minusX = minusX(innerX, innerWidth);
		int valueX = valueX(innerX, innerWidth);
		int plusX = plusX(innerX, innerWidth);
		int textY = y + (ROW_HEIGHT - 8) / 2;
		ui.painter().fitted(context, label, innerX, textY, Math.max(0, minusX - INNER_GAP - innerX), NAME, false);
		ui.chipAt(prefix + "_less", context, Text.literal("-"), stepperNarration(false, label, amount), minusX, y, STEP_WIDTH, ROW_HEIGHT, mouseX, mouseY, false);
		ui.painter().fitted(context, Text.literal(Integer.toString(amount)), valueX, textY, VALUE_WIDTH, NAME, true);
		ui.chipAt(prefix + "_more", context, Text.literal("+"), stepperNarration(true, label, amount), plusX, y, STEP_WIDTH, ROW_HEIGHT, mouseX, mouseY, false);
	}

	static Text stepperNarration(boolean increase, Text label, int amount) {
		return Text.translatable(increase ? "gui.the_dream_table.controls_increase" : "gui.the_dream_table.controls_decrease", label, amount);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		FarmLoader.Entry farm = farm();
		syncSelection(farm);
		int x = flowX();
		int width = ui.view().flowWidth();
		if (ui.buttonHit(mouseX, mouseY, x, backY(farm), width)) {
			choosingAnimal = false;
			ui.go(DreamTableScreenHandler.PAGE_FARM, DreamTableScreenHandler.BUTTON_FARM_OPEN);
			return true;
		}
		if (farm == null) {
			return false;
		}
		if (isSmelterFarm(farm)) {
			if (smelter.click(ui, farm, x, width, mouseX, mouseY)) {
				ui.actions().click();
				return true;
			}
			return false;
		}
		List<FarmMobs.Mob> mobs = mobs(farm);
		if (mobs.isEmpty()) {
			return false;
		}
		int innerX = x + BOX_INSET;
		int innerWidth = width - BOX_INSET * 2;
		if (showingChooser(farm)) {
			ChooserLayout chooser = ChooserLayout.of(ui.view().cardY(0), mobs.size());
			for (int index = 0; index < mobs.size(); index++) {
				if (ui.buttonHit(mouseX, mouseY, innerX, chooser.buttonY(index), innerWidth)) {
					FarmMobs.Mob picked = mobs.get(index);
					if (picked == farm.animal()) {
						choosingAnimal = false;
					} else {
						LoadedFarmsView.setAnimal(ui.handler().getTablePos(), farm.key(), picked);
					}
					ui.actions().click();
					return true;
				}
			}
			return false;
		}
		boolean animalFarm = isAnimalFarm(farm);
		int shownIndex = animalFarm ? Math.max(0, mobs.indexOf(farm.animal())) : mobIndex % mobs.size();
		FarmMobs.Mob mob = mobs.get(shownIndex);
		boolean hasKinds = !animalFarm && mobs.size() > 1;
		Layout layout = Layout.of(ui.view().cardY(0), hasKinds, mob.canFeed(), animalFarm);
		if (animalFarm && ui.buttonHit(mouseX, mouseY, x, layout.changeAnimalY(), width)) {
			choosingAnimal = true;
			ui.view().resetScroll();
			ui.actions().click();
			return true;
		}
		if (clickMobs(farm, mobs, mob, hasKinds, layout, innerX, innerWidth, mouseX, mouseY)) {
			ui.actions().click();
			return true;
		}
		if (mob.canFeed() && clickFood(farm, mob, layout, innerX, innerWidth, mouseX, mouseY)) {
			ui.actions().click();
			return true;
		}
		if (isWoolFarm(farm) && wool.click(ui, farm, layout.backY(), x, width, mouseX, mouseY)) {
			ui.actions().click();
			return true;
		}
		return false;
	}

	private boolean clickMobs(FarmLoader.Entry farm, List<FarmMobs.Mob> mobs, FarmMobs.Mob mob, boolean hasKinds, Layout layout,
			int innerX, int innerWidth, double mouseX, double mouseY) {
		if (hasKinds) {
			for (int index = 0; index < mobs.size(); index++) {
				if (ui.view().hit(mouseX, mouseY, kindX(innerX, innerWidth, mobs.size(), index), layout.kindY(),
						kindWidth(innerWidth, mobs.size(), index), ROW_HEIGHT)) {
					mobIndex = index;
					return true;
				}
			}
		}
		int amount = addAmounts.getOrDefault(mob, 1);
		if (ui.view().hit(mouseX, mouseY, minusX(innerX, innerWidth), layout.buyAmountY(), STEP_WIDTH, ROW_HEIGHT)) {
			addAmounts.put(mob, stepAmount(amount, -1, mob.max()));
		} else if (ui.view().hit(mouseX, mouseY, plusX(innerX, innerWidth), layout.buyAmountY(), STEP_WIDTH, ROW_HEIGHT)) {
			addAmounts.put(mob, stepAmount(amount, 1, mob.max()));
		} else if (ui.buttonHit(mouseX, mouseY, innerX, layout.buyButtonY(), innerWidth)) {
			LoadedFarmsView.addMobs(ui.handler().getTablePos(), farm.key(), mob, amount);
		} else {
			return false;
		}
		return true;
	}

	private boolean clickFood(FarmLoader.Entry farm, FarmMobs.Mob mob, Layout layout, int innerX, int innerWidth, double mouseX, double mouseY) {
		int amount = feedAmounts.getOrDefault(mob, 2);
		if (ui.view().hit(mouseX, mouseY, minusX(innerX, innerWidth), layout.feedAmountY(), STEP_WIDTH, ROW_HEIGHT)) {
			feedAmounts.put(mob, stepEvenAmount(amount, -1, mob.max()));
		} else if (ui.view().hit(mouseX, mouseY, plusX(innerX, innerWidth), layout.feedAmountY(), STEP_WIDTH, ROW_HEIGHT)) {
			feedAmounts.put(mob, stepEvenAmount(amount, 1, mob.max()));
		} else if (ui.buttonHit(mouseX, mouseY, innerX, layout.feedButtonY(), innerWidth)) {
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

	/** Plain stacks of {@code item} in {@code inventory}, matching the server's {@code FarmCare.held} check. */
	static int held(Inventory inventory, Item item) {
		if (inventory == null || item == null) {
			return 0;
		}
		int total = 0;
		for (int slot = 0; slot < inventory.size(); slot++) {
			ItemStack stack = inventory.getStack(slot);
			if (stack.isOf(item) && MaterialLedger.plain(stack)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	static Text buyDetail(FarmMobs.Mob mob, int amount, int owned, boolean creative) {
		return creative
				? Text.translatable("gui.the_dream_table.controls_free")
				: Text.translatable("gui.the_dream_table.controls_buy_cost", amount * mob.price(), mob.item().getName(), owned);
	}

	static Text feedDetail(FarmMobs.Mob mob, int amount, boolean creative) {
		int babies = amount / 2;
		if (creative) {
			return babies == 1
					? Text.translatable("gui.the_dream_table.controls_feed_free_one")
					: Text.translatable("gui.the_dream_table.controls_feed_free", babies);
		}
		int cost = amount * FarmMobs.FOOD_PER_ANIMAL;
		return babies == 1
				? Text.translatable("gui.the_dream_table.controls_feed_cost_one", cost, mob.food().getName())
				: Text.translatable("gui.the_dream_table.controls_feed_cost", cost, mob.food().getName(), babies);
	}

	static int kindX(int innerX, int innerWidth, int count, int index) {
		int slot = (innerWidth - KIND_GAP * (count - 1)) / count;
		return innerX + index * (slot + KIND_GAP);
	}

	static int kindWidth(int innerWidth, int count, int index) {
		int slot = (innerWidth - KIND_GAP * (count - 1)) / count;
		return index == count - 1 ? innerWidth - (slot + KIND_GAP) * (count - 1) : slot;
	}

	static int plusX(int innerX, int innerWidth) {
		return innerX + innerWidth - STEP_WIDTH;
	}

	static int valueX(int innerX, int innerWidth) {
		return plusX(innerX, innerWidth) - STEP_GAP - VALUE_WIDTH;
	}

	static int minusX(int innerX, int innerWidth) {
		return valueX(innerX, innerWidth) - STEP_GAP - STEP_WIDTH;
	}

	private static int heldInInventory(Item item) {
		MinecraftClient client = MinecraftClient.getInstance();
		return client.player == null ? 0 : held(client.player.getInventory(), item);
	}

	@Override
	public void flush() {
		choosingAnimal = false;
	}

	@Override
	public int contentHeight() {
		return backY(farm()) - ui.view().cardY(0) + PAD + BUTTON_HEIGHT + 8;
	}

	@Override
	public Text subtitle() {
		FarmLoader.Entry farm = farm();
		return farm == null
				? Text.translatable("gui.the_dream_table.farm_controls")
				: Text.translatable("gui.the_dream_table.farm_controls_subtitle", LoadedFarmsPage.name(farm));
	}

	private int flowX() {
		return ui.view().flowX();
	}

	private int backY(FarmLoader.Entry farm) {
		if (farm == null) {
			return ui.view().cardY(0) + 28;
		}
		if (isSmelterFarm(farm)) {
			return smelter.backY(ui.view().cardY(0));
		}
		List<FarmMobs.Mob> mobs = mobs(farm);
		if (mobs.isEmpty()) {
			return ui.view().cardY(0);
		}
		if (showingChooser(farm)) {
			return ChooserLayout.of(ui.view().cardY(0), mobs.size()).backY();
		}
		boolean animalFarm = isAnimalFarm(farm);
		int shownIndex = animalFarm ? Math.max(0, mobs.indexOf(farm.animal())) : mobIndex % mobs.size();
		FarmMobs.Mob mob = mobs.get(shownIndex);
		int baseBack = Layout.of(ui.view().cardY(0), !animalFarm && mobs.size() > 1, mob.canFeed(), animalFarm).backY();
		return isWoolFarm(farm) ? WoolControlsSection.Layout.of(baseBack).backY() : baseBack;
	}
}
