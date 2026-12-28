package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.map.MapMode;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.network.ManageSchematicPayload;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.SchematicRenameScreen;
import com.davisr.thedreamtable.screen.ui.Viewport;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** Manage mode on My Schematics: lists captured schematics with Rename and two-click confirmed Delete. */
final class SchemesManage {
	static final int ROW_HEIGHT = BUTTON_HEIGHT + CARD_GAP;
	private static final int ITEM_STEP = CARD_HEIGHT + 2 + BUTTON_HEIGHT + CARD_GAP;

	private boolean active;
	private String armedDeleteId;
	private long armedDeleteAt;

	boolean active() {
		return active;
	}

	boolean available(List<FarmOption> all) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || !MapMode.canManageSchematics(client)) {
			return false;
		}
		for (FarmOption option : all) {
			if (FarmTemplates.isManageable(option.id())) {
				return true;
			}
		}
		return false;
	}

	void reset() {
		active = false;
		armedDeleteId = null;
	}

	void toggle() {
		active = !active;
		armedDeleteId = null;
	}

	int listHeight(int count, int emptyHeight) {
		return count == 0 ? emptyHeight : count * ITEM_STEP;
	}

	void draw(PageContext ui, DrawContext context, Viewport view, List<FarmOption> shown, int startY, int mouseX, int mouseY) {
		if (shown.isEmpty()) {
			ui.collectionNote(context, Text.translatable("gui.the_dream_table.search_empty"), startY, HINT);
			return;
		}
		int x = view.collectionX();
		int full = view.flowWidth();
		int half = SchemesPage.halfWidth(view);
		int rightX = SchemesPage.folderX(view);
		for (int i = 0; i < shown.size(); i++) {
			FarmOption option = shown.get(i);
			int y = startY + i * ITEM_STEP;
			ui.painter().card(context, new ItemStack(option.icon()), Text.literal(option.literalName()), null, x, y, full, false, false, true);
			int buttonY = y + CARD_HEIGHT + 2;
			ui.segmentAt("rename." + option.id(), context, Text.translatable("gui.the_dream_table.schematic_rename"), x, buttonY, half, mouseX, mouseY, false, true);
			boolean armed = confirming(option.id());
			ui.destructiveButtonAt("delete." + option.id(), context,
					Text.translatable(armed ? "gui.the_dream_table.schematic_delete_confirm" : "gui.the_dream_table.schematic_delete"),
					rightX, buttonY, half, mouseX, mouseY, true);
		}
	}

	boolean click(PageContext ui, Viewport view, List<FarmOption> shown, int startY, double mouseX, double mouseY) {
		int x = view.collectionX();
		int half = SchemesPage.halfWidth(view);
		int rightX = SchemesPage.folderX(view);
		for (int i = 0; i < shown.size(); i++) {
			FarmOption option = shown.get(i);
			int buttonY = startY + i * ITEM_STEP + CARD_HEIGHT + 2;
			if (view.hit(mouseX, mouseY, x, buttonY, half, BUTTON_HEIGHT)) {
				armedDeleteId = null;
				ui.actions().click();
				MinecraftClient client = MinecraftClient.getInstance();
				client.setScreen(new SchematicRenameScreen(client.currentScreen, option.id(), option.literalName()));
				return true;
			}
			if (view.hit(mouseX, mouseY, rightX, buttonY, half, BUTTON_HEIGHT)) {
				if (!confirming(option.id())) {
					armedDeleteId = option.id();
					armedDeleteAt = Util.getMeasuringTimeMs();
					ui.actions().click();
					ui.hint("gui.the_dream_table.schematic_delete_warning");
				} else if (FarmPage.confirms(Util.getMeasuringTimeMs() - armedDeleteAt)) {
					armedDeleteId = null;
					ui.actions().click();
					if (Platform.clientNetwork().canSend(ManageSchematicPayload.ID)) {
						Platform.clientNetwork().send(new ManageSchematicPayload(option.id(), ManageSchematicPayload.Action.DELETE, ""));
					}
				}
				return true;
			}
		}
		return false;
	}

	private boolean confirming(String id) {
		return id.equals(armedDeleteId) && FarmPage.armed(Util.getMeasuringTimeMs() - armedDeleteAt);
	}
}
