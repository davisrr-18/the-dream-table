package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.network.ApplySwapsPayload;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.Viewport;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.Map;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Lists the farm materials; a swapped one shows its replacement and is marked as selected. Above the list sit Palettes
 * & Presets (for wood/stone family swaps and saved presets) and Reset All.
 */
public final class MaterialsPage implements TablePage {
	static final int TOP_ROW = BUTTON_HEIGHT + CARD_GAP;

	private final PageContext ui;

	public MaterialsPage(PageContext ui) {
		this.ui = ui;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		Viewport view = ui.view();
		int x = view.collectionX();
		int half = (view.flowWidth() - CARD_GAP) / 2;
		int rightX = x + half + CARD_GAP;
		int topY = view.cardY(0);
		boolean canReset = ui.handler().anyActiveSwappable();
		ui.buttonAt("presets", context, Text.translatable("gui.the_dream_table.presets_button"),
				Text.translatable("gui.the_dream_table.presets_hint"), x, topY, half, mouseX, mouseY, true, false);
		ui.buttonAt("reset_swaps", context, Text.translatable("gui.the_dream_table.swaps_reset_button"),
				Text.translatable(canReset ? "gui.the_dream_table.swaps_reset_hint" : "gui.the_dream_table.swaps_reset_none"),
				rightX, topY, half, mouseX, mouseY, canReset, false);

		FarmTemplate template = ui.template();
		int count = ui.materialCount();
		for (int index = 0; index < count; index++) {
			int cx = cardX(view, index);
			int cy = cardY(view, index);
			Item original = template.materials().get(index).item();
			Item replacement = ui.handler().materialItem(index);
			Item shown = replacement == null ? original : replacement;
			ui.cardAt("material." + index, context, new ItemStack(shown), shown.getName(), cx, cy, mouseX, mouseY, shown != original, ui.handler().canSwap(index));
		}
		ui.backButton(context, backY(view, count), mouseX, mouseY);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		Viewport view = ui.view();
		int x = view.collectionX();
		int half = (view.flowWidth() - CARD_GAP) / 2;
		int rightX = x + half + CARD_GAP;
		int topY = view.cardY(0);
		if (view.hit(mouseX, mouseY, x, topY, half, BUTTON_HEIGHT)) {
			ui.go(DreamTableScreenHandler.PAGE_SWAP_PRESETS, DreamTableScreenHandler.BUTTON_SWAP_PRESETS);
			return true;
		}
		if (view.hit(mouseX, mouseY, rightX, topY, half, BUTTON_HEIGHT)) {
			if (ui.handler().anyActiveSwappable()) {
				ui.actions().click();
				if (Platform.clientNetwork().canSend(ApplySwapsPayload.ID)) {
					Platform.clientNetwork().send(new ApplySwapsPayload(ui.handler().getTablePos(), Map.of(), true));
				}
			}
			return true;
		}
		int count = ui.materialCount();
		for (int index = 0; index < count; index++) {
			if (!ui.cardHit(mouseX, mouseY, cardX(view, index), cardY(view, index))) {
				continue;
			}
			if (ui.handler().canSwap(index)) {
				ui.handler().previewSwap(index);
				ui.go(DreamTableScreenHandler.PAGE_SWAP, DreamTableScreenHandler.BUTTON_SWAP_OPEN + index);
			} else if (!ui.handler().swapOptions(index).isEmpty()) {
				ui.message("gui.the_dream_table.swap_locked");
			}
			return true;
		}
		if (ui.backHit(mouseX, mouseY, backY(view, count))) {
			ui.go(DreamTableScreenHandler.PAGE_WORK, DreamTableScreenHandler.BUTTON_MATERIALS_BACK);
			return true;
		}
		return false;
	}

	@Override
	public int contentHeight() {
		return contentHeight(ui.view(), ui.materialCount());
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.materials");
	}

	static int cardX(Viewport view, int index) {
		return view.gridCardX(index);
	}

	static int cardY(Viewport view, int index) {
		return view.gridCardY(index) + TOP_ROW;
	}

	static int backY(Viewport view, int count) {
		return count == 0 ? cardY(view, 0) + 10 : cardY(view, count - 1) + CARD_HEIGHT + 10;
	}

	static int contentHeight(Viewport view, int count) {
		return backY(view, count) - view.cardY(0) + PAD + BUTTON_HEIGHT + 8;
	}
}
