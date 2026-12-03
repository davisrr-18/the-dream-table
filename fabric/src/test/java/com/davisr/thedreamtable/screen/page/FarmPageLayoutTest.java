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

	/** Favorite, track, Keep Loaded, Repair, Take Down, then Back right under it: confirming reuses the Take Down button, so no row is kept for it. */
	@Test
	void aFinishedFarmsButtonsFollowEachOtherWithoutGaps() {
		FarmLoader.Entry farm = new FarmLoader.Entry("overworld|farm", "farm", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.RUNNING, 0, true, 0);

		assertEquals(4, FarmPage.takeDownRow(farm));
		assertEquals(5, FarmPage.backRow(farm));
	}

	/** A farm the mod no longer has has no Repair, so Forget takes Repair's row and Back follows it. */
	@Test
	void aMissingFarmsForgetAndBackFillTheRowsRepairWouldUse() {
		FarmLoader.Entry farm = new FarmLoader.Entry("overworld|farm", "farm", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.UNLOADED, 0, false, 0);

		assertEquals(3, FarmPage.takeDownRow(farm));
		assertEquals(4, FarmPage.backRow(farm));
	}

	/** How It Works is the first button of a farm that has help, and saved designs use their farm's help. */
	@Test
	void howItWorksComesFirstAndUsesTheBaseFarmsHelp() {
		FarmLoader.Entry farm = new FarmLoader.Entry("overworld|farm", "saved:iron_golem#1a", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.RUNNING, 0, true, 0);

		Viewport compact = new Viewport();
		compact.layout(ScreenGeometry.calculate(416, 240, 0, false), 0, 300);
		assertEquals(1, FarmPage.slot(compact, 0, true), "Favorite moves under How It Works");
		assertEquals(0, FarmPage.slot(compact, 0, false), "no gap for a farm without help");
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

	/** Help first, then the actions in the order they are used, the destructive one near the end and Back last. */
	@Test
	void bothPagesOrderTheirButtonsByUse() {
		assertIncreasing(WorkPage.INFO, WorkPage.MATERIALS, WorkPage.REQUIREMENTS, WorkPage.BUILD, WorkPage.QUEUE, WorkPage.DISCARD, WorkPage.MENU);
		assertIncreasing(FarmPage.LOADED, FarmPage.REPAIR, FarmPage.TRACK, FarmPage.FAVORITE, FarmPage.TAKE_DOWN);
		FarmLoader.Entry missing = new FarmLoader.Entry("overworld|farm", "farm", "", "", "minecraft:overworld", BlockPos.ORIGIN,
				false, false, false, false, FarmStorage.UNLOADED, 0, false, 0);
		assertEquals(1, FarmPage.row(missing, FarmPage.TRACK), "no Repair row on a missing farm");
		assertEquals(2, FarmPage.row(missing, FarmPage.FAVORITE));
	}

	/** Wide mode pairs the farm's actions like the work page: Take Down beside Back, and a lone last button spans both columns. */
	@Test
	void farmPagePairsActionButtonsInWideModeAndStacksInCompactMode() {
		Viewport wide = new Viewport();
		wide.layout(ScreenGeometry.calculate(420, 240, 0, false), 0, 300);
		Viewport compact = new Viewport();
		compact.layout(ScreenGeometry.calculate(416, 240, 0, false), 0, 300);

		assertEquals(0, FarmPage.slot(wide, 1, false));
		assertEquals(2, FarmPage.slot(wide, 5, false));
		assertEquals(5, FarmPage.slot(compact, 5, false));
		assertEquals(wide.gridCardX(1), FarmPage.buttonX(wide, 1, 6));
		assertEquals(wide.flowX(), FarmPage.buttonX(wide, 4, 5));
		assertEquals(wide.flowWidth(), FarmPage.buttonWidth(wide, 4, 5));
		assertEquals(compact.flowWidth(), FarmPage.buttonWidth(compact, 1, 6));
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
				production, production.stream().map(item -> 60).toList(), minutes);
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
