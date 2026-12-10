package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.FarmTemplates;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

/** The cards the pages draw for a farm, so a farm looks the same wherever it is listed. */
final class FarmCards {
	private FarmCards() {
	}

	/** The farm's icon; an imported schematic (or a farm this version no longer has) shows a structure block. */
	static ItemStack icon(String farm) {
		return FarmOptions.byId(farm).map(option -> option.icon().getDefaultStack()).orElseGet(() -> new ItemStack(Items.STRUCTURE_BLOCK));
	}

	/** True when {@code farm} is an Animal Farm with no chosen animal, illustrated by the three small faces. */
	static boolean animalGroup(String farm, @Nullable FarmMobs.Mob animal) {
		return animal == null && FarmOptions.ANIMAL.id().equals(FarmTemplates.baseId(farm));
	}

	/** The card on top of a single-column farm page, at the page's flow column: the farm's icon and name across the page. */
	static void header(PageContext ui, DrawContext context, String farm, int flowX, int mouseX, int mouseY) {
		header(ui, context, farm, null, SessionQueue.name(farm), flowX, mouseX, mouseY);
	}

	static void header(PageContext ui, DrawContext context, String farm, @Nullable FarmMobs.Mob animal, Text title, int flowX, int mouseX, int mouseY) {
		ui.cardAt("farm", context, icon(farm), animal, animalGroup(farm, animal), title, flowX, ui.view().cardY(0), ui.view().flowWidth(), mouseX, mouseY, true, true);
	}

	/** A farm to pick from a list: its block count and how long it takes at the current pace, then its import warnings. */
	static void pick(PageContext ui, DrawContext context, FarmOption option, int x, int y, int width, int mouseX, int mouseY, boolean selected, boolean enabled) {
		boolean group = animalGroup(option.id(), null);
		int steps = FarmTemplates.stepCount(option.id());
		if (steps < 0) {
			ui.cardAt(option.id(), context, option.icon().getDefaultStack(), null, group, option.title(), x, y, width, mouseX, mouseY, selected, enabled);
			return;
		}
		int seconds = BuildPace.secondsLeftAt(ui.handler().blocksPerSecondAt(ui.handler().getPace()), steps, 0);
		Text detail = Text.translatable("gui.the_dream_table.with_eta", Text.translatable("gui.the_dream_table.farm_size", steps), TimeText.of(seconds));
		int warnings = FarmTemplates.notes(option.id()).size();
		if (warnings > 0) {
			Text count = Text.translatable(warnings == 1 ? "gui.the_dream_table.warning_one" : "gui.the_dream_table.warnings", warnings);
			detail = Text.translatable("gui.the_dream_table.joined", detail, count);
		}
		ui.cardAt(option.id(), context, option.icon().getDefaultStack(), null, group, option.title(), detail, x, y, width, mouseX, mouseY, selected, enabled);
	}
}
