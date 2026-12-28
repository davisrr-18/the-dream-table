package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.SwapPresets;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.MaterialFamilies;
import com.davisr.thedreamtable.farm.MaterialFamilies.Detected;
import com.davisr.thedreamtable.farm.MaterialFamilies.Family;
import com.davisr.thedreamtable.farm.MaterialSpec;
import com.davisr.thedreamtable.network.ApplySwapsPayload;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.PresetNameScreen;
import com.davisr.thedreamtable.screen.ui.Viewport;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Palettes & Presets opened from Materials: one-click wood/stone family swaps for the current build, plus saved client
 * swap presets that follow the player across worlds. Family calculations are memoized per template and source selection.
 */
public final class SwapPresetsPage implements TablePage {
	private static final int SECTION_GAP = 14;
	private static final int PRESET_ROW_STEP = BUTTON_HEIGHT + CARD_GAP;
	private static final int DELETE_WIDTH = 56;

	private record TargetOption(Family family, Map<Item, Item> swaps) {
	}

	private final PageContext ui;
	private int selectedSource;
	private String armedDelete;
	private long armedDeleteAt;

	private FarmTemplate cachedTemplate;
	private int cachedSource = -1;
	private List<Detected> cachedDetected = List.of();
	private List<TargetOption> cachedTargets = List.of();

	public SwapPresetsPage(PageContext ui) {
		this.ui = ui;
	}

	private void syncCache(FarmTemplate template) {
		if (template != cachedTemplate) {
			cachedTemplate = template;
			cachedDetected = MaterialFamilies.detect(template);
			cachedSource = -1;
		}
		if (cachedDetected.isEmpty()) {
			selectedSource = 0;
			cachedSource = 0;
			cachedTargets = List.of();
			return;
		}
		if (selectedSource >= cachedDetected.size()) {
			selectedSource = 0;
		}
		if (selectedSource != cachedSource) {
			cachedSource = selectedSource;
			Family source = cachedDetected.get(selectedSource).family();
			List<TargetOption> out = new ArrayList<>();
			for (Family candidate : MaterialFamilies.targetsFor(source.kind())) {
				if (candidate.id().equals(source.id())) {
					continue;
				}
				Map<Item, Item> swaps = MaterialFamilies.swapsFor(template, source, candidate);
				if (!swaps.isEmpty()) {
					out.add(new TargetOption(candidate, swaps));
				}
			}
			cachedTargets = List.copyOf(out);
		}
	}

	private int swappableMatches(FarmTemplate template, Map<Item, Item> swaps) {
		if (template == null || swaps.isEmpty()) {
			return 0;
		}
		int count = 0;
		List<MaterialSpec> materials = template.materials();
		for (int index = 0; index < materials.size(); index++) {
			if (swaps.containsKey(materials.get(index).item()) && ui.handler().canSwap(index)) {
				count++;
			}
		}
		return count;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		Viewport view = ui.view();
		FarmTemplate template = ui.template();
		syncCache(template);
		int x = view.collectionX();
		int width = view.flowWidth();
		int y = view.cardY(0);

		if (!cachedDetected.isEmpty()) {
			context.drawText(ui.painter().text(), Text.translatable("gui.the_dream_table.presets_family_section"), x, y, ACCENT, false);
			y += 12;
			if (cachedDetected.size() > 1) {
				y = drawSourceSelector(context, view, x, y, width, mouseX, mouseY);
			}
			Map<Item, Item> currentSwaps = ui.handler().activeSwaps();
			for (int i = 0; i < cachedTargets.size(); i++) {
				TargetOption target = cachedTargets.get(i);
				int swappable = swappableMatches(template, target.swaps());
				int cx = view.gridCardX(i);
				int cy = y + (i / view.columnCount()) * (CARD_HEIGHT + CARD_GAP);
				boolean activeTarget = allMatched(currentSwaps, target.swaps());
				Text detail = swappable > 0
						? Text.translatable("gui.the_dream_table.presets_swap_count", swappable)
						: Text.translatable("gui.the_dream_table.swap_locked");
				ui.cardAt("family." + target.family().id(), context, new ItemStack(target.family().icon()), target.family().icon().getName(), detail,
						cx, cy, CARD_WIDTH, mouseX, mouseY, activeTarget, swappable > 0);
			}
			int rows = (cachedTargets.size() + view.columnCount() - 1) / view.columnCount();
			y += rows == 0 ? 0 : rows * CARD_HEIGHT + (rows - 1) * CARD_GAP + SECTION_GAP;
		}

		context.drawText(ui.painter().text(), Text.translatable("gui.the_dream_table.presets_saved_section"), x, y, ACCENT, false);
		y += 12;
		Map<Item, Item> active = ui.handler().activeSwaps();
		List<SwapPresets.Preset> presets = SwapPresets.list();
		boolean full = presets.size() >= SwapPresets.MAX_PRESETS;
		boolean canSave = !active.isEmpty() && !full;
		Text saveDetail = active.isEmpty()
				? Text.translatable("gui.the_dream_table.preset_save_none")
				: full
				? Text.translatable("gui.the_dream_table.preset_full", SwapPresets.MAX_PRESETS)
				: Text.translatable("gui.the_dream_table.preset_save_hint", active.size());
		ui.buttonAt("save_preset", context, Text.translatable("gui.the_dream_table.preset_save"), saveDetail, x, y, width, mouseX, mouseY, canSave, false);
		y += BUTTON_HEIGHT + CARD_GAP;

		if (presets.isEmpty()) {
			ui.collectionNote(context, Text.translatable("gui.the_dream_table.presets_empty"), y, HINT);
			y += 20;
		} else {
			int applyWidth = width - DELETE_WIDTH - CARD_GAP;
			int deleteX = x + applyWidth + CARD_GAP;
			for (SwapPresets.Preset preset : presets) {
				int matches = swappableMatches(template, preset.resolve());
				Text detail = matches > 0
						? Text.translatable("gui.the_dream_table.preset_pairs", preset.swaps().size())
						: Text.translatable("gui.the_dream_table.swaps_none");
				ui.buttonAt("preset." + preset.name(), context, Text.literal(preset.name()), detail, x, y, applyWidth, mouseX, mouseY, matches > 0, false);
				boolean armed = confirmingDelete(preset.name());
				ui.destructiveButtonAt("preset_del." + preset.name(), context,
						Text.translatable(armed ? "gui.the_dream_table.schematic_delete_confirm" : "gui.the_dream_table.schematic_delete"),
						deleteX, y, DELETE_WIDTH, mouseX, mouseY, true);
				y += PRESET_ROW_STEP;
			}
		}
		ui.backButton(context, y + 6, mouseX, mouseY);
	}

	private int drawSourceSelector(DrawContext context, Viewport view, int x, int y, int width, int mouseX, int mouseY) {
		int columns = Math.min(cachedDetected.size(), view.columnCount() > 1 ? 3 : 2);
		int chipWidth = (width - (columns - 1) * CARD_GAP) / columns;
		for (int i = 0; i < cachedDetected.size(); i++) {
			int cx = x + (i % columns) * (chipWidth + CARD_GAP);
			int cy = y + (i / columns) * (BUTTON_HEIGHT + CARD_GAP);
			Family family = cachedDetected.get(i).family();
			ui.segmentAt("source." + family.id(), context, family.icon().getName(), cx, cy, chipWidth, mouseX, mouseY, i == selectedSource, true);
		}
		int rows = (cachedDetected.size() + columns - 1) / columns;
		return y + rows * (BUTTON_HEIGHT + CARD_GAP) + 2;
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		Viewport view = ui.view();
		FarmTemplate template = ui.template();
		syncCache(template);
		int x = view.collectionX();
		int width = view.flowWidth();
		int y = view.cardY(0);

		if (!cachedDetected.isEmpty()) {
			y += 12;
			if (cachedDetected.size() > 1) {
				int columns = Math.min(cachedDetected.size(), view.columnCount() > 1 ? 3 : 2);
				int chipWidth = (width - (columns - 1) * CARD_GAP) / columns;
				for (int i = 0; i < cachedDetected.size(); i++) {
					int cx = x + (i % columns) * (chipWidth + CARD_GAP);
					int cy = y + (i / columns) * (BUTTON_HEIGHT + CARD_GAP);
					if (view.hit(mouseX, mouseY, cx, cy, chipWidth, BUTTON_HEIGHT)) {
						selectedSource = i;
						ui.actions().click();
						return true;
					}
				}
				int rows = (cachedDetected.size() + columns - 1) / columns;
				y += rows * (BUTTON_HEIGHT + CARD_GAP) + 2;
			}
			for (int i = 0; i < cachedTargets.size(); i++) {
				int cx = view.gridCardX(i);
				int cy = y + (i / view.columnCount()) * (CARD_HEIGHT + CARD_GAP);
				if (ui.cardHit(mouseX, mouseY, cx, cy)) {
					Map<Item, Item> swaps = cachedTargets.get(i).swaps();
					if (swappableMatches(template, swaps) > 0) {
						sendSwaps(swaps, false, false);
					}
					return true;
				}
			}
			int rows = (cachedTargets.size() + view.columnCount() - 1) / view.columnCount();
			y += rows == 0 ? 0 : rows * CARD_HEIGHT + (rows - 1) * CARD_GAP + SECTION_GAP;
		}

		y += 12;
		Map<Item, Item> active = ui.handler().activeSwaps();
		List<SwapPresets.Preset> presets = SwapPresets.list();
		if (view.hit(mouseX, mouseY, x, y, width, BUTTON_HEIGHT)) {
			if (!active.isEmpty() && presets.size() < SwapPresets.MAX_PRESETS) {
				ui.actions().click();
				MinecraftClient client = MinecraftClient.getInstance();
				client.setScreen(new PresetNameScreen(client.currentScreen, active));
			}
			return true;
		}
		y += BUTTON_HEIGHT + CARD_GAP;

		if (presets.isEmpty()) {
			y += 20;
		} else {
			int applyWidth = width - DELETE_WIDTH - CARD_GAP;
			int deleteX = x + applyWidth + CARD_GAP;
			for (SwapPresets.Preset preset : presets) {
				if (view.hit(mouseX, mouseY, x, y, applyWidth, BUTTON_HEIGHT)) {
					armedDelete = null;
					Map<Item, Item> resolved = preset.resolve();
					if (swappableMatches(template, resolved) > 0) {
						sendSwaps(resolved, false, true);
					}
					return true;
				}
				if (view.hit(mouseX, mouseY, deleteX, y, DELETE_WIDTH, BUTTON_HEIGHT)) {
					if (!confirmingDelete(preset.name())) {
						armedDelete = preset.name();
						armedDeleteAt = Util.getMeasuringTimeMs();
						ui.actions().click();
						ui.hint("gui.the_dream_table.preset_delete_warning");
					} else if (FarmPage.confirms(Util.getMeasuringTimeMs() - armedDeleteAt)) {
						armedDelete = null;
						ui.actions().click();
						SwapPresets.delete(preset.name());
					}
					return true;
				}
				y += PRESET_ROW_STEP;
			}
		}
		if (ui.backHit(mouseX, mouseY, y + 6)) {
			ui.go(DreamTableScreenHandler.PAGE_MATERIALS, DreamTableScreenHandler.BUTTON_SWAP_PRESETS_BACK);
			return true;
		}
		return false;
	}

	private void sendSwaps(Map<Item, Item> swaps, boolean resetFirst, boolean goBack) {
		ui.actions().click();
		if (Platform.clientNetwork().canSend(ApplySwapsPayload.ID)) {
			Platform.clientNetwork().send(new ApplySwapsPayload(ui.handler().getTablePos(), ApplySwapsPayload.encodeItems(swaps), resetFirst));
		}
		if (goBack) {
			ui.go(DreamTableScreenHandler.PAGE_MATERIALS, DreamTableScreenHandler.BUTTON_SWAP_PRESETS_BACK);
		}
	}

	private static boolean allMatched(Map<Item, Item> active, Map<Item, Item> target) {
		if (target.isEmpty() || active.isEmpty()) {
			return false;
		}
		for (Map.Entry<Item, Item> entry : target.entrySet()) {
			if (active.get(entry.getKey()) != entry.getValue()) {
				return false;
			}
		}
		return true;
	}

	private boolean confirmingDelete(String name) {
		return name.equals(armedDelete) && FarmPage.armed(Util.getMeasuringTimeMs() - armedDeleteAt);
	}

	@Override
	public int contentHeight() {
		Viewport view = ui.view();
		syncCache(ui.template());
		int height = PAD;
		if (!cachedDetected.isEmpty()) {
			height += 12;
			if (cachedDetected.size() > 1) {
				int columns = Math.min(cachedDetected.size(), view.columnCount() > 1 ? 3 : 2);
				int rows = (cachedDetected.size() + columns - 1) / columns;
				height += rows * (BUTTON_HEIGHT + CARD_GAP) + 2;
			}
			int rows = (cachedTargets.size() + view.columnCount() - 1) / view.columnCount();
			height += rows == 0 ? 0 : rows * CARD_HEIGHT + (rows - 1) * CARD_GAP + SECTION_GAP;
		}
		height += 12 + BUTTON_HEIGHT + CARD_GAP;
		List<SwapPresets.Preset> presets = SwapPresets.list();
		height += presets.isEmpty() ? 20 : presets.size() * PRESET_ROW_STEP;
		return height + 6 + BUTTON_HEIGHT + 12;
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.presets_title");
	}
}
