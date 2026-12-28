package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmWool;
import com.davisr.thedreamtable.network.FarmDetailsPayload;
import com.davisr.thedreamtable.network.WoolFarmActionPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.DyeItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;

import static com.davisr.thedreamtable.screen.page.FarmControlsPage.*;
import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** Wool Farm maintenance sections (Refill Shears + Dye Flock) rendered beneath the sheep buy section. */
final class WoolControlsSection {
	private static final DyeColor[] COLORS = DyeColor.values();
	private static final int COLOR_VALUE_WIDTH = 68;

	record Layout(int shearsTop, int shearsHeight, int shearsButtonY,
			int dyeTop, int dyeHeight, int colorRowY, int dyeButtonY, int backY) {
		static Layout of(int top) {
			int shearsButtonY = top + HEADER_HEIGHT + 1 + INNER_GAP;
			int shearsHeight = shearsButtonY + BUTTON_HEIGHT + BOX_INSET - top;
			int dyeTop = top + shearsHeight + SECTION_GAP;
			int colorRowY = dyeTop + HEADER_HEIGHT + 1 + INNER_GAP;
			int dyeButtonY = colorRowY + ROW_HEIGHT + INNER_GAP;
			int dyeHeight = dyeButtonY + BUTTON_HEIGHT + BOX_INSET - dyeTop;
			int backY = dyeTop + dyeHeight + SECTION_GAP;
			return new Layout(top, shearsHeight, shearsButtonY, dyeTop, dyeHeight, colorRowY, dyeButtonY, backY);
		}
	}

	private int colorIndex;

	void reset() {
		colorIndex = 0;
	}

	DyeColor selectedColor() {
		return COLORS[Math.floorMod(colorIndex, COLORS.length)];
	}

	void draw(PageContext ui, DrawContext context, FarmLoader.Entry farm, FarmDetailsPayload details,
			int top, int x, int width, int mouseX, int mouseY) {
		Layout layout = Layout.of(top);
		int innerX = x + BOX_INSET;
		int innerWidth = width - BOX_INSET * 2;
		boolean loaded = details != null && details.hasWool() && details.dispensersReady() >= 0;
		Text shearStatus = loaded
				? Text.translatable("gui.the_dream_table.wool_stocked", details.dispensersReady(), details.dispensersTotal())
				: Text.literal("?");
		ui.painter().section(context, x, layout.shearsTop(), width, layout.shearsHeight(), HEADER_HEIGHT,
				Text.translatable("gui.the_dream_table.controls_wool_shears"), shearStatus);
		Text shearDetail = ui.actions().creative()
				? Text.translatable("gui.the_dream_table.controls_free")
				: Text.translatable("gui.the_dream_table.wool_shears_owned", heldInInventory(Items.SHEARS));
		ui.buttonAt("wool_shears", context, Text.translatable("gui.the_dream_table.wool_refill_shears"),
				shearDetail, innerX, layout.shearsButtonY(), innerWidth, mouseX, mouseY, true, true);

		DyeColor color = selectedColor();
		Text colorName = FarmWool.colorName(color);
		ui.painter().section(context, x, layout.dyeTop(), width, layout.dyeHeight(), HEADER_HEIGHT,
				Text.translatable("gui.the_dream_table.controls_wool_dye"), Text.empty());
		drawColorPicker(ui, context, colorName, innerX, innerWidth, layout.colorRowY(), mouseX, mouseY);
		Item dye = DyeItem.byColor(color);
		Text dyeDetail = ui.actions().creative()
				? Text.translatable("gui.the_dream_table.controls_free")
				: Text.translatable("gui.the_dream_table.wool_dye_cost", dye.getName(), heldInInventory(dye));
		ui.buttonAt("wool_dye", context, Text.translatable("gui.the_dream_table.wool_dye_flock", colorName),
				dyeDetail, innerX, layout.dyeButtonY(), innerWidth, mouseX, mouseY, true, true);
	}

	boolean click(PageContext ui, FarmLoader.Entry farm, int top, int x, int width, double mouseX, double mouseY) {
		Layout layout = Layout.of(top);
		int innerX = x + BOX_INSET;
		int innerWidth = width - BOX_INSET * 2;
		if (ui.buttonHit(mouseX, mouseY, innerX, layout.shearsButtonY(), innerWidth)) {
			LoadedFarmsView.woolAction(ui.handler().getTablePos(), farm.key(), WoolFarmActionPayload.Action.REFILL_SHEARS, DyeColor.WHITE);
			return true;
		}
		if (ui.view().hit(mouseX, mouseY, colorMinusX(innerX, innerWidth), layout.colorRowY(), STEP_WIDTH, ROW_HEIGHT)) {
			colorIndex = Math.floorMod(colorIndex - 1, COLORS.length);
			return true;
		}
		if (ui.view().hit(mouseX, mouseY, plusX(innerX, innerWidth), layout.colorRowY(), STEP_WIDTH, ROW_HEIGHT)) {
			colorIndex = Math.floorMod(colorIndex + 1, COLORS.length);
			return true;
		}
		if (ui.buttonHit(mouseX, mouseY, innerX, layout.dyeButtonY(), innerWidth)) {
			LoadedFarmsView.woolAction(ui.handler().getTablePos(), farm.key(), WoolFarmActionPayload.Action.DYE_SHEEP, selectedColor());
			return true;
		}
		return false;
	}

	static int colorValueWidth(int innerWidth) {
		return Math.min(COLOR_VALUE_WIDTH, Math.max(32, innerWidth - STEP_WIDTH * 2 - STEP_GAP * 2 - 42));
	}

	static int colorValueX(int innerX, int innerWidth) {
		return plusX(innerX, innerWidth) - STEP_GAP - colorValueWidth(innerWidth);
	}

	static int colorMinusX(int innerX, int innerWidth) {
		return colorValueX(innerX, innerWidth) - STEP_GAP - STEP_WIDTH;
	}

	private static void drawColorPicker(PageContext ui, DrawContext context, Text colorName,
			int innerX, int innerWidth, int y, int mouseX, int mouseY) {
		int minusX = colorMinusX(innerX, innerWidth);
		int valueX = colorValueX(innerX, innerWidth);
		int valueW = colorValueWidth(innerWidth);
		int plusX = plusX(innerX, innerWidth);
		int textY = y + (ROW_HEIGHT - 8) / 2;
		Text label = Text.translatable("gui.the_dream_table.wool_color");
		ui.painter().fitted(context, label, innerX, textY, Math.max(0, minusX - INNER_GAP - innerX), NAME, false);
		ui.chipAt("wool_color_prev", context, Text.literal("<"), Text.translatable("gui.the_dream_table.wool_color_prev", colorName),
				minusX, y, STEP_WIDTH, ROW_HEIGHT, mouseX, mouseY, false);
		ui.painter().fitted(context, colorName, valueX, textY, valueW, NAME, true);
		ui.chipAt("wool_color_next", context, Text.literal(">"), Text.translatable("gui.the_dream_table.wool_color_next", colorName),
				plusX, y, STEP_WIDTH, ROW_HEIGHT, mouseX, mouseY, false);
	}

	private static int heldInInventory(Item item) {
		MinecraftClient client = MinecraftClient.getInstance();
		return client.player == null ? 0 : FarmControlsPage.held(client.player.getInventory(), item);
	}
}
