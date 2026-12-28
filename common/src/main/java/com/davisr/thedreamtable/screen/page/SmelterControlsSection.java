package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmSmelter;
import com.davisr.thedreamtable.network.FarmDetailsPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import static com.davisr.thedreamtable.screen.page.FarmControlsPage.*;
import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** Smelter status and fuel controls drawn by {@link FarmControlsPage} for built-in smelter arrays. */
final class SmelterControlsSection {
	private static final int FUEL_STEP = 64;
	private static final int LINE_HEIGHT = 12;

	record Layout(int statusTop, int statusHeight, int barY, int infoY,
			int refuelTop, int refuelHeight, int amountY, int buttonY, int backY) {
		static Layout of(int top) {
			int barY = top + HEADER_HEIGHT + 1 + INNER_GAP;
			int infoY = barY + BAR_HEIGHT + INNER_GAP;
			int statusHeight = infoY + LINE_HEIGHT + BOX_INSET - top;
			int refuelTop = top + statusHeight + SECTION_GAP;
			int amountY = refuelTop + HEADER_HEIGHT + 1 + INNER_GAP;
			int buttonY = amountY + ROW_HEIGHT + INNER_GAP;
			int refuelHeight = buttonY + BUTTON_HEIGHT + BOX_INSET - refuelTop;
			int backY = refuelTop + refuelHeight + SECTION_GAP;
			return new Layout(top, statusHeight, barY, infoY, refuelTop, refuelHeight, amountY, buttonY, backY);
		}
	}

	private int amount = FUEL_STEP;

	void reset() {
		amount = FUEL_STEP;
	}

	void draw(PageContext ui, DrawContext context, FarmLoader.Entry farm, FarmDetailsPayload details,
			int x, int width, int mouseX, int mouseY) {
		Layout layout = Layout.of(ui.view().cardY(0));
		int innerX = x + BOX_INSET;
		int innerWidth = width - BOX_INSET * 2;
		boolean loaded = details != null && details.hasSmelter() && details.furnacesLit() >= 0;
		Text litStatus = loaded
				? Text.translatable("gui.the_dream_table.smelter_lit", details.furnacesLit(), details.furnacesTotal())
				: Text.literal("?");
		ui.painter().section(context, x, layout.statusTop(), width, layout.statusHeight(), HEADER_HEIGHT,
				Text.translatable("gui.the_dream_table.controls_smelter_status"), litStatus);
		int fuel = loaded ? details.fuelItems() : 0;
		int cap = loaded ? Math.max(1, details.fuelCapacity()) : 1;
		ui.painter().progress(context, innerX, layout.barY(), innerWidth, Math.min(fuel, cap), cap);
		Text summary = loaded
				? Text.translatable("gui.the_dream_table.smelter_summary", details.fuelItems(),
						details.fuelCapacity() > 0 ? Math.min(100, details.fuelItems() * 100 / details.fuelCapacity()) : 0,
						details.inputItems())
				: Text.translatable(details == null ? "gui.the_dream_table.loaded_waiting" : "gui.the_dream_table.status_unloaded");
		ui.painter().fitted(context, summary, innerX, layout.infoY() + 2, innerWidth, HINT, false);

		ui.painter().section(context, x, layout.refuelTop(), width, layout.refuelHeight(), HEADER_HEIGHT,
				Text.translatable("gui.the_dream_table.controls_smelter_fuel"), Text.empty());
		drawStepper(ui, context, "fuel", Text.translatable("gui.the_dream_table.controls_amount"),
				amount, innerX, innerWidth, layout.amountY(), mouseX, mouseY);
		Text detail = refuelDetail(amount, heldFuel(), ui.actions().creative());
		ui.buttonAt("smelter_refuel", context, Text.translatable("gui.the_dream_table.smelter_add_fuel", amount),
				detail, innerX, layout.buttonY(), innerWidth, mouseX, mouseY, true, true);
		ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"),
				x, layout.backY(), width, mouseX, mouseY, true, false);
	}

	boolean click(PageContext ui, FarmLoader.Entry farm, int x, int width, double mouseX, double mouseY) {
		Layout layout = Layout.of(ui.view().cardY(0));
		int innerX = x + BOX_INSET;
		int innerWidth = width - BOX_INSET * 2;
		if (ui.view().hit(mouseX, mouseY, minusX(innerX, innerWidth), layout.amountY(), STEP_WIDTH, ROW_HEIGHT)) {
			amount = stepFuel(amount, -1);
			return true;
		}
		if (ui.view().hit(mouseX, mouseY, plusX(innerX, innerWidth), layout.amountY(), STEP_WIDTH, ROW_HEIGHT)) {
			amount = stepFuel(amount, 1);
			return true;
		}
		if (ui.buttonHit(mouseX, mouseY, innerX, layout.buttonY(), innerWidth)) {
			LoadedFarmsView.refuelSmelter(ui.handler().getTablePos(), farm.key(), amount);
			return true;
		}
		return false;
	}

	int backY(int top) {
		return Layout.of(top).backY();
	}

	static int stepFuel(int current, int delta) {
		int steps = FarmSmelter.MAX_REFUEL_ITEMS / FUEL_STEP;
		int index = Math.max(0, current / FUEL_STEP - 1);
		return (Math.floorMod(index + delta, steps) + 1) * FUEL_STEP;
	}

	static Text refuelDetail(int wanted, int owned, boolean creative) {
		return creative
				? Text.translatable("gui.the_dream_table.smelter_refuel_creative")
				: Text.translatable("gui.the_dream_table.smelter_refuel_owned", owned);
	}

	private static int heldFuel() {
		MinecraftClient client = MinecraftClient.getInstance();
		return client.player == null || client.world == null ? 0
				: FarmSmelter.countPlayerFuel(client.world, client.player.getInventory());
	}

	private static void drawStepper(PageContext ui, DrawContext context, String prefix, Text label, int value,
			int innerX, int innerWidth, int y, int mouseX, int mouseY) {
		int minusX = minusX(innerX, innerWidth);
		int valueX = valueX(innerX, innerWidth);
		int plusX = plusX(innerX, innerWidth);
		int textY = y + (ROW_HEIGHT - 8) / 2;
		ui.painter().fitted(context, label, innerX, textY, Math.max(0, minusX - INNER_GAP - innerX), NAME, false);
		ui.chipAt(prefix + "_less", context, Text.literal("-"), stepperNarration(false, label, value), minusX, y, STEP_WIDTH, ROW_HEIGHT, mouseX, mouseY, false);
		ui.painter().fitted(context, Text.literal(Integer.toString(value)), valueX, textY, VALUE_WIDTH, NAME, true);
		ui.chipAt(prefix + "_more", context, Text.literal("+"), stepperNarration(true, label, value), plusX, y, STEP_WIDTH, ROW_HEIGHT, mouseX, mouseY, false);
	}
}
