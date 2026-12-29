package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmListing;
import com.davisr.thedreamtable.farm.FarmStorage;
import com.davisr.thedreamtable.network.FarmDetailsPayload;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmPageLayoutTest {
	@Test
	void wrapsTheNinthItemBeforeItLeavesTheFarmCard() {
		assertEquals(147, FarmPage.itemXOffset(7));
		assertEquals(0, FarmPage.itemXOffset(8));
		assertEquals(1, FarmPage.itemRow(8));
		assertEquals(2, FarmPage.itemRows(9));
	}

	@Test
	void howItWorksUsesTheBaseFarmsHelp() {
		FarmLoader.Entry farm = new FarmLoader.Entry("overworld|farm", "saved:iron_golem#1a", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.RUNNING, 0, true, 0);

		assertEquals("iron_golem", FarmPage.infoId(farm));
	}

	/** The second click takes the farm down only within five seconds, and not as the tail of a double click. */
	@Test
	void takeDownConfirmsOnTheSameButtonForFiveSeconds() {
		assertFalse(FarmPage.confirms(100));
		assertTrue(FarmPage.confirms(600));
		assertTrue(FarmPage.confirms(4999));
		assertTrue(FarmPage.armed(0));
		assertFalse(FarmPage.armed(5000));
	}

	/** Help and controls first, then the actions in the order they are used, the destructive one near the end and Back last. */
	@Test
	void bothPagesOrderTheirButtonsByUse() {
		assertIncreasing(WorkPage.INFO, WorkPage.MATERIALS, WorkPage.REQUIREMENTS, WorkPage.BUILD, WorkPage.QUEUE, WorkPage.DISCARD, WorkPage.MENU);
		assertIncreasing(FarmPage.CONTROLS, FarmPage.INFO, FarmPage.LOADED, FarmPage.REPAIR, FarmPage.TRACK, FarmPage.FAVORITE, FarmPage.TAKE_DOWN, FarmPage.BACK);
	}

	/** Wide mode pairs buttons into four rows and spans lone buttons; compact mode stacks every present button one per line. */
	@Test
	void farmPagePairsActionButtonsInWideModeAndStacksInCompactMode() {
		Viewport wide = new Viewport();
		wide.layout(ScreenGeometry.calculate(420, 240, 0, false), 0, 300);
		Viewport compact = new Viewport();
		compact.layout(ScreenGeometry.calculate(416, 240, 0, false), 0, 300);

		// Farm with controls, info and repair: four full pairs in wide mode, eight stacked lines in compact mode.
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(0), 0, 168), FarmPage.placement(wide, true, true, true, FarmPage.CONTROLS));
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(1), 0, 168), FarmPage.placement(wide, true, true, true, FarmPage.INFO));
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(0), 1, 168), FarmPage.placement(wide, true, true, true, FarmPage.LOADED));
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(1), 1, 168), FarmPage.placement(wide, true, true, true, FarmPage.REPAIR));
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(0), 2, 168), FarmPage.placement(wide, true, true, true, FarmPage.TRACK));
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(1), 2, 168), FarmPage.placement(wide, true, true, true, FarmPage.FAVORITE));
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(0), 3, 168), FarmPage.placement(wide, true, true, true, FarmPage.TAKE_DOWN));
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(1), 3, 168), FarmPage.placement(wide, true, true, true, FarmPage.BACK));
		assertEquals(new FarmPage.ButtonPlacement(compact.flowX(), 7, compact.flowWidth()), FarmPage.placement(compact, true, true, true, FarmPage.BACK));

		// Farm without controls: How It Works spans the full row alone.
		assertEquals(new FarmPage.ButtonPlacement(wide.flowX(), 0, wide.flowWidth()), FarmPage.placement(wide, false, true, true, FarmPage.INFO));
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(0), 1, 168), FarmPage.placement(wide, false, true, true, FarmPage.LOADED));
		assertEquals(new FarmPage.ButtonPlacement(compact.flowX(), 0, compact.flowWidth()), FarmPage.placement(compact, false, true, true, FarmPage.INFO));
		assertEquals(new FarmPage.ButtonPlacement(compact.flowX(), 6, compact.flowWidth()), FarmPage.placement(compact, false, true, true, FarmPage.BACK));

		// Missing farm (no controls, info or repair): Keep Loaded spans the first row, then Track/Favorite and Forget/Back.
		assertEquals(new FarmPage.ButtonPlacement(wide.flowX(), 0, wide.flowWidth()), FarmPage.placement(wide, false, false, false, FarmPage.LOADED));
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(0), 1, 168), FarmPage.placement(wide, false, false, false, FarmPage.TRACK));
		assertEquals(new FarmPage.ButtonPlacement(wide.gridCardX(1), 2, 168), FarmPage.placement(wide, false, false, false, FarmPage.BACK));
		assertEquals(new FarmPage.ButtonPlacement(compact.flowX(), 4, compact.flowWidth()), FarmPage.placement(compact, false, false, false, FarmPage.BACK));

		// Shared co-op farm (no Take Down): Back spans full width on the bottom row in wide mode and takes one slot in compact mode.
		assertEquals(new FarmPage.ButtonPlacement(wide.flowX(), 3, wide.flowWidth()), FarmPage.placement(wide, true, true, true, false, FarmPage.BACK));
		assertEquals(new FarmPage.ButtonPlacement(compact.flowX(), 6, compact.flowWidth()), FarmPage.placement(compact, true, true, true, false, FarmPage.BACK));
	}

	@Test
	void sharedFarmShowsOwnerAndDisablesKeepLoaded() {
		FarmLoader.Entry shared = new FarmLoader.Entry("overworld|farm", "farm", "", "", "minecraft:overworld", new BlockPos(10, 64, 20),
				false, false, false, false, FarmStorage.RUNNING, 0, true, 25, 0, null, "Alex");
		assertFalse(shared.owned());
		Text summary = FarmTexts.summaryText(shared, new FarmListing.Viewer("minecraft:overworld", new BlockPos(10, 64, 0)));
		assertTrue(keys(summary).contains("gui.the_dream_table.shared_by"));
		Text reason = FarmTexts.keepLoadedReason(3, false, false, false);
		assertEquals(List.of("gui.the_dream_table.reason_owner_only"), keys(reason));
	}

	@Test
	void feedAmountStepsInEvenNumbersAndWrapsBothWays() {
		assertEquals(4, FarmControlsPage.stepEvenAmount(2, 1, 16));
		assertEquals(16, FarmControlsPage.stepEvenAmount(14, 1, 16));
		assertEquals(2, FarmControlsPage.stepEvenAmount(16, 1, 16));
		assertEquals(16, FarmControlsPage.stepEvenAmount(2, -1, 16));
		assertEquals(14, FarmControlsPage.stepEvenAmount(16, -1, 16));
		assertEquals(6, FarmControlsPage.stepEvenAmount(2, -1, 7));
		assertEquals(2, FarmControlsPage.stepEvenAmount(6, 1, 7));
	}

	@Test
	void workPagePairsActionButtonsInWideModeAndStacksInCompactMode() {
		Viewport wide = new Viewport();
		wide.layout(ScreenGeometry.calculate(420, 240, 0, false), 0, 300);
		assertEquals(wide.flowX(), WorkPage.buttonX(wide, WorkPage.INFO));
		assertEquals(wide.flowWidth(), WorkPage.buttonWidth(wide, WorkPage.INFO));
		assertEquals(wide.gridCardX(0), WorkPage.buttonX(wide, WorkPage.MATERIALS));
		assertEquals(wide.gridCardX(1), WorkPage.buttonX(wide, WorkPage.REQUIREMENTS));
		assertEquals(wide.gridCardX(0), WorkPage.buttonX(wide, WorkPage.BUILD));
		assertEquals(wide.gridCardX(1), WorkPage.buttonX(wide, WorkPage.QUEUE));
		assertEquals(wide.gridCardX(0), WorkPage.buttonX(wide, WorkPage.DISCARD));
		assertEquals(wide.gridCardX(1), WorkPage.buttonX(wide, WorkPage.MENU));
		assertEquals(168, WorkPage.buttonWidth(wide, WorkPage.BUILD));
		assertEquals(0, WorkPage.buttonSlot(wide, WorkPage.INFO, true));
		assertEquals(1, WorkPage.buttonSlot(wide, WorkPage.MATERIALS, true));
		assertEquals(1, WorkPage.buttonSlot(wide, WorkPage.REQUIREMENTS, true));
		assertEquals(2, WorkPage.buttonSlot(wide, WorkPage.BUILD, true));
		assertEquals(2, WorkPage.buttonSlot(wide, WorkPage.QUEUE, true));
		assertEquals(3, WorkPage.buttonSlot(wide, WorkPage.DISCARD, true));
		assertEquals(3, WorkPage.buttonSlot(wide, WorkPage.MENU, true));
		assertEquals(0, WorkPage.buttonSlot(wide, WorkPage.MATERIALS, false));
		assertEquals(2, WorkPage.buttonSlot(wide, WorkPage.MENU, false));

		Viewport compact = new Viewport();
		compact.layout(ScreenGeometry.calculate(416, 240, 0, false), 0, 300);
		assertEquals(compact.flowX(), WorkPage.buttonX(compact, WorkPage.REQUIREMENTS));
		assertEquals(compact.flowWidth(), WorkPage.buttonWidth(compact, WorkPage.REQUIREMENTS));
		assertEquals(6, WorkPage.buttonSlot(compact, WorkPage.MENU, true));
		assertEquals(5, WorkPage.buttonSlot(compact, WorkPage.MENU, false));
	}

	private static void assertIncreasing(int... rows) {
		for (int index = 0; index < rows.length; index++) {
			assertEquals(index, rows[index]);
		}
	}

	@Test
	void farmSummaryNamesItsOperatingState() throws ReflectiveOperationException {
		FarmLoader.Entry farm = new FarmLoader.Entry("overworld|farm", "farm", "", "", "minecraft:overworld", new BlockPos(10, 64, 20),
				false, false, true, false, FarmStorage.RUNNING, 0, true, 25);

		Text summary = FarmTexts.summaryText(farm, new FarmListing.Viewer("minecraft:overworld", new BlockPos(10, 64, 0)));

		assertFalse(keys(summary).stream().anyMatch(key -> key.startsWith("gui.the_dream_table.role.")));
		assertTrue(keys(summary).contains("gui.the_dream_table.status_running_storage"));
		assertTrue(keys(summary).contains("gui.the_dream_table.kept_loaded"));
		assertTrue(keys(summary).contains("gui.the_dream_table.blocks_away"));
	}

	@Test
	void productionLineSaysMeasuringNothingOrHeadsTheList() {
		assertEquals(List.of("gui.the_dream_table.production_measuring"), keys(FarmTexts.productionText(details(true, 1, 3, List.of()))));
		assertEquals(List.of("gui.the_dream_table.production_none"), keys(FarmTexts.productionText(details(true, 1, 30, List.of()))));
		assertEquals(List.of("gui.the_dream_table.production_title"), keys(FarmTexts.productionText(details(true, 1, 30, List.of("minecraft:wheat")))));
		assertEquals(null, FarmTexts.productionText(details(false, 0, 30, List.of())));
		assertEquals(null, FarmTexts.productionText(details(true, 0, 30, List.of())));
		assertEquals(null, FarmTexts.productionText(null));
	}

	private static FarmDetailsPayload details(boolean loaded, int containers, int minutes, List<String> production) {
		return new FarmDetailsPayload("minecraft:overworld|farm", loaded, 0, 54, containers, 96, List.of(), List.of(), 0, 0, List.of(), List.of(),
				production, production.stream().map(item -> 60).toList(), minutes, List.of(), List.of());
	}

	private static List<String> keys(Text text) {
		List<String> keys = new ArrayList<>();
		collectKeys(text, keys);
		return keys;
	}

	private static void collectKeys(Text text, List<String> keys) {
		if (text.getContent() instanceof TranslatableTextContent translated) {
			keys.add(translated.getKey());
			for (Object argument : translated.getArgs()) {
				if (argument instanceof Text nested) {
					collectKeys(nested, keys);
				}
			}
		}
		for (Text sibling : text.getSiblings()) {
			collectKeys(sibling, keys);
		}
	}
}
