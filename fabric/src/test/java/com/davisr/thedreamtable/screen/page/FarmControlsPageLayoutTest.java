package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.farm.FarmStorage;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
//? if <1.21 {
//?} else {
import net.minecraft.component.DataComponentTypes;
//?}
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.BUTTON_HEIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmControlsPageLayoutTest {
	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	@Test
	void blocksAndRowsStackWithoutOverlap() {
		FarmControlsPage.Layout full = FarmControlsPage.Layout.of(20, true, true);
		assertTrue(full.barY() >= full.mobsTop() + FarmControlsPage.HEADER_HEIGHT + 1);
		assertTrue(full.kindY() >= full.barY() + FarmControlsPage.BAR_HEIGHT);
		assertTrue(full.buyAmountY() >= full.kindY() + FarmControlsPage.ROW_HEIGHT);
		assertTrue(full.buyButtonY() >= full.buyAmountY() + FarmControlsPage.ROW_HEIGHT);
		assertTrue(full.mobsTop() + full.mobsHeight() >= full.buyButtonY() + BUTTON_HEIGHT);
		assertEquals(full.mobsTop() + full.mobsHeight() + FarmControlsPage.SECTION_GAP, full.foodTop());
		assertTrue(full.feedAmountY() >= full.foodTop() + FarmControlsPage.HEADER_HEIGHT + 1);
		assertTrue(full.feedButtonY() >= full.feedAmountY() + FarmControlsPage.ROW_HEIGHT);
		assertTrue(full.foodTop() + full.foodHeight() >= full.feedButtonY() + BUTTON_HEIGHT);
		assertEquals(full.foodTop() + full.foodHeight() + FarmControlsPage.SECTION_GAP, full.backY());

		FarmControlsPage.Layout oneKindNoFood = FarmControlsPage.Layout.of(20, false, false);
		assertEquals(-1, oneKindNoFood.kindY());
		assertEquals(-1, oneKindNoFood.foodTop());
		assertTrue(oneKindNoFood.mobsHeight() < full.mobsHeight());
		assertEquals(oneKindNoFood.mobsTop() + oneKindNoFood.mobsHeight() + FarmControlsPage.SECTION_GAP, oneKindNoFood.backY());

		FarmControlsPage.Layout animalChosen = FarmControlsPage.Layout.of(20, false, true, true);
		assertEquals(-1, animalChosen.kindY());
		assertEquals(animalChosen.foodTop() + animalChosen.foodHeight() + FarmControlsPage.SECTION_GAP, animalChosen.changeAnimalY());
		assertTrue(animalChosen.backY() >= animalChosen.changeAnimalY() + BUTTON_HEIGHT);

		FarmControlsPage.ChooserLayout chooser = FarmControlsPage.ChooserLayout.of(20, 3);
		assertTrue(chooser.firstButtonY() >= chooser.boxTop() + FarmControlsPage.HEADER_HEIGHT + 1);
		assertTrue(chooser.buttonY(1) >= chooser.buttonY(0) + BUTTON_HEIGHT);
		assertTrue(chooser.buttonY(2) >= chooser.buttonY(1) + BUTTON_HEIGHT);
		assertTrue(chooser.boxTop() + chooser.boxHeight() >= chooser.buttonY(2) + BUTTON_HEIGHT);
		assertEquals(chooser.boxTop() + chooser.boxHeight() + FarmControlsPage.SECTION_GAP, chooser.backY());
	}

	@Test
	void threeKindButtonsAndStepperFitInCompactGui() {
		Viewport compact = new Viewport();
		compact.layout(ScreenGeometry.calculate(416, 240, 0, false), 0, 300);
		int innerX = compact.flowX() + FarmControlsPage.BOX_INSET;
		int innerWidth = compact.flowWidth() - FarmControlsPage.BOX_INSET * 2;

		int x0 = FarmControlsPage.kindX(innerX, innerWidth, 3, 0);
		int w0 = FarmControlsPage.kindWidth(innerWidth, 3, 0);
		int x1 = FarmControlsPage.kindX(innerX, innerWidth, 3, 1);
		int w1 = FarmControlsPage.kindWidth(innerWidth, 3, 1);
		int x2 = FarmControlsPage.kindX(innerX, innerWidth, 3, 2);
		int w2 = FarmControlsPage.kindWidth(innerWidth, 3, 2);
		assertEquals(innerX, x0);
		assertEquals(x0 + w0 + FarmControlsPage.KIND_GAP, x1);
		assertEquals(x1 + w1 + FarmControlsPage.KIND_GAP, x2);
		assertEquals(innerX + innerWidth, x2 + w2);
		assertTrue(w0 >= 40 && w1 >= 40 && w2 >= 40);

		int minusX = FarmControlsPage.minusX(innerX, innerWidth);
		int valueX = FarmControlsPage.valueX(innerX, innerWidth);
		int plusX = FarmControlsPage.plusX(innerX, innerWidth);
		assertTrue(minusX - FarmControlsPage.INNER_GAP - innerX >= 60, "room left for the amount label in compact GUI");
		assertEquals(minusX + FarmControlsPage.STEP_WIDTH + FarmControlsPage.STEP_GAP, valueX);
		assertEquals(valueX + FarmControlsPage.VALUE_WIDTH + FarmControlsPage.STEP_GAP, plusX);
		assertEquals(innerX + innerWidth, plusX + FarmControlsPage.STEP_WIDTH);
	}

	@Test
	void buyAmountWrapsBothWays() {
		assertEquals(16, FarmControlsPage.stepAmount(1, -1, 16));
		assertEquals(2, FarmControlsPage.stepAmount(1, 1, 16));
		assertEquals(1, FarmControlsPage.stepAmount(16, 1, 16));
	}

	@Test
	void heldCountsOnlyPlainStacksOfThePriceItem() {
		SimpleInventory inventory = new SimpleInventory(4);
		inventory.setStack(0, new ItemStack(Items.WHEAT, 24));
		inventory.setStack(1, named(new ItemStack(Items.WHEAT, 16)));
		inventory.setStack(2, new ItemStack(Items.WHEAT, 16));
		inventory.setStack(3, new ItemStack(Items.CARROT, 32));
		assertEquals(40, FarmControlsPage.held(inventory, Items.WHEAT));
		assertEquals(32, FarmControlsPage.held(inventory, Items.CARROT));
		assertEquals(0, FarmControlsPage.held(inventory, Items.EMERALD));
	}

	@Test
	void detailLinesCoverSurvivalCreativeAndBabyPlural() {
		assertEquals("gui.the_dream_table.controls_buy_cost", key(FarmControlsPage.buyDetail(FarmMobs.Mob.COW, 2, 40, false)));
		assertEquals("gui.the_dream_table.controls_free", key(FarmControlsPage.buyDetail(FarmMobs.Mob.COW, 2, 0, true)));
		assertEquals("gui.the_dream_table.controls_feed_cost_one", key(FarmControlsPage.feedDetail(FarmMobs.Mob.COW, 2, false)));
		assertEquals("gui.the_dream_table.controls_feed_cost", key(FarmControlsPage.feedDetail(FarmMobs.Mob.COW, 4, false)));
		assertEquals("gui.the_dream_table.controls_feed_free_one", key(FarmControlsPage.feedDetail(FarmMobs.Mob.COW, 2, true)));
		assertEquals("gui.the_dream_table.controls_feed_free", key(FarmControlsPage.feedDetail(FarmMobs.Mob.COW, 4, true)));
	}

	@Test
	void stepperNarrationNamesWhatChangesAndTheCurrentAmount() {
		Text label = Text.translatable("gui.the_dream_table.controls_amount");
		Text less = FarmControlsPage.stepperNarration(false, label, 4);
		Text more = FarmControlsPage.stepperNarration(true, label, 4);
		assertEquals("gui.the_dream_table.controls_decrease", key(less));
		assertEquals("gui.the_dream_table.controls_increase", key(more));
		assertEquals(label, ((TranslatableTextContent) less.getContent()).getArgs()[0]);
		assertEquals(4, ((TranslatableTextContent) less.getContent()).getArgs()[1]);
		assertEquals(label, ((TranslatableTextContent) more.getContent()).getArgs()[0]);
		assertEquals(4, ((TranslatableTextContent) more.getContent()).getArgs()[1]);
	}

	@Test
	void leavingFarmControlsResetsTheAnimalChooser() throws ReflectiveOperationException {
		Viewport view = new Viewport();
		view.layout(ScreenGeometry.calculate(480, 600, 0, false), 0, 300);
		ScreenActions actions = new ScreenActions() {
			@Override
			public void press(int buttonId) {
			}

			@Override
			public void click() {
			}

			@Override
			public void message(Text text) {
			}

			@Override
			public void hint(Text text) {
			}

			@Override
			public void close() {
			}

			@Override
			public void capture() {
			}

			@Override
			public boolean creative() {
				return false;
			}
		};
		FarmLoader.Entry entry = new FarmLoader.Entry("minecraft:overworld|test-animal", "animal", "animal", "",
				"minecraft:overworld", BlockPos.ORIGIN, false, false, false, false, FarmStorage.RUNNING, 0, true, 0,
				0, FarmMobs.Mob.COW);
		Field farmsField = LoadedFarmsView.class.getDeclaredField("farms");
		farmsField.setAccessible(true);
		farmsField.set(null, List.of(entry));
		LoadedFarmsView.select(entry.key());
		try {
			FarmControlsPage page = new FarmControlsPage(new PageContext(null, view, null, actions));
			assertFalse(page.showingChooser(entry));
			FarmControlsPage.Layout layout = FarmControlsPage.Layout.of(view.cardY(0), false, true, true);
			view.reveal(new com.davisr.thedreamtable.screen.ui.layout.UiRect(view.flowX(), layout.changeAnimalY(), view.flowWidth(), BUTTON_HEIGHT));
			FarmControlsPage.Layout scrolled = FarmControlsPage.Layout.of(view.cardY(0), false, true, true);
			assertTrue(page.click(view.flowX() + 4, scrolled.changeAnimalY() + 4));
			assertTrue(page.showingChooser(entry));
			page.flush();
			assertFalse(page.showingChooser(entry));
		} finally {
			LoadedFarmsView.invalidate();
		}
	}

	@Test
	void animalGroupIconAppliesOnlyToUnchosenAnimalFarms() {
		String savedAnimal = com.davisr.thedreamtable.farm.FarmTemplates.newSavedId("animal", 12345L);
		assertTrue(FarmCards.animalGroup("animal", null));
		assertTrue(FarmCards.animalGroup(savedAnimal, null));
		assertFalse(FarmCards.animalGroup("animal", FarmMobs.Mob.COW));
		assertFalse(FarmCards.animalGroup(savedAnimal, FarmMobs.Mob.PIG));
		assertFalse(FarmCards.animalGroup("chicken", null));
		assertFalse(FarmCards.animalGroup("iron_golem", null));
	}

	@Test
	void smelterAndWoolSectionsFitCompactAndWidePanelsWithoutOverlap() {
		SmelterControlsSection.Layout smelter = SmelterControlsSection.Layout.of(20);
		assertTrue(smelter.infoY() > smelter.barY() + FarmControlsPage.BAR_HEIGHT);
		assertTrue(smelter.refuelTop() >= smelter.statusTop() + smelter.statusHeight() + FarmControlsPage.SECTION_GAP);
		assertTrue(smelter.buttonY() > smelter.amountY() + FarmControlsPage.ROW_HEIGHT);
		assertTrue(smelter.backY() >= smelter.refuelTop() + smelter.refuelHeight() + FarmControlsPage.SECTION_GAP);
		assertEquals(512, SmelterControlsSection.stepFuel(64, -1));
		assertEquals(128, SmelterControlsSection.stepFuel(64, 1));
		assertEquals(64, SmelterControlsSection.stepFuel(512, 1));
		assertEquals("gui.the_dream_table.smelter_refuel_creative", key(SmelterControlsSection.refuelDetail(64, 0, true)));
		assertEquals("gui.the_dream_table.smelter_refuel_owned", key(SmelterControlsSection.refuelDetail(64, 128, false)));

		WoolControlsSection.Layout wool = WoolControlsSection.Layout.of(120);
		assertTrue(wool.dyeTop() >= wool.shearsTop() + wool.shearsHeight() + FarmControlsPage.SECTION_GAP);
		assertTrue(wool.dyeButtonY() > wool.colorRowY() + FarmControlsPage.ROW_HEIGHT);
		assertTrue(wool.backY() >= wool.dyeTop() + wool.dyeHeight() + FarmControlsPage.SECTION_GAP);
		for (int width : new int[] {416, 420}) {
			Viewport view = new Viewport();
			view.layout(ScreenGeometry.calculate(width, 240, 0, false), 0, 300);
			int innerX = view.flowX() + FarmControlsPage.BOX_INSET;
			int innerWidth = view.flowWidth() - FarmControlsPage.BOX_INSET * 2;
			int minusX = WoolControlsSection.colorMinusX(innerX, innerWidth);
			int valueX = WoolControlsSection.colorValueX(innerX, innerWidth);
			int plusX = FarmControlsPage.plusX(innerX, innerWidth);
			assertTrue(minusX > innerX + 20, "room for Color label on width " + width);
			assertTrue(valueX > minusX + FarmControlsPage.STEP_WIDTH);
			assertTrue(plusX > valueX + WoolControlsSection.colorValueWidth(innerWidth));
			assertEquals(innerX + innerWidth, plusX + FarmControlsPage.STEP_WIDTH);
		}

		FarmLoader.Entry smelterEntry = new FarmLoader.Entry("k1", "furnace_smelter", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, true, false, FarmStorage.RUNNING, 0, true, 40, 0, null);
		FarmLoader.Entry woolEntry = new FarmLoader.Entry("k2", "wool", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.RUNNING, 0, true, 88, 1, null);
		FarmLoader.Entry tradingEntry = new FarmLoader.Entry("k3", "villager_trading_hall", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.RUNNING, 0, true, 0, 0, null);
		FarmLoader.Entry houseEntry = new FarmLoader.Entry("k4", "starter_house", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.UNLOADED, -1, true, -1, 0, null);
		assertTrue(FarmPage.hasControls(smelterEntry));
		assertTrue(FarmPage.hasControls(woolEntry));
		assertTrue(FarmPage.hasControls(tradingEntry));
		assertFalse(FarmPage.hasControls(houseEntry));
		com.davisr.thedreamtable.farm.FarmListing.Summary summary = com.davisr.thedreamtable.farm.FarmListing.summarize(
				List.of(smelterEntry, woolEntry, tradingEntry, houseEntry));
		assertEquals("gui.the_dream_table.builds_summary", key(LoadedFarmsPage.summaryLine(4, summary)));
		assertEquals("gui.the_dream_table.builds_summary_filtered", key(LoadedFarmsPage.summaryLine(2, summary)));
		assertEquals("gui.the_dream_table.builds_attention_one", key(LoadedFarmsPage.healthLine(summary)));
	}

	private static String key(Text text) {
		return ((TranslatableTextContent) text.getContent()).getKey();
	}

	private static ItemStack named(ItemStack stack) {
		//? if <1.21 {
		/*stack.setCustomName(Text.literal("Special"));
		*///?} else {
		stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Special"));
		//?}
		return stack;
	}
}
