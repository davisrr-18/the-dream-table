package com.davisr.thedreamtable.screen;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.network.TableNoticePayload;
import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.DreamTableConfig;
import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmPreferences;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.screen.page.PageRoutes;
import com.davisr.thedreamtable.screen.page.PrimaryTab;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.List;

import static com.davisr.thedreamtable.screen.DreamTableScreenHandler.*;

/** Server side of every table button. Each press changes only the table; the handler copies it afterwards. */
final class TableButtons {
	private TableButtons() {
	}

	static boolean press(TableSession table, ServerPlayerEntity player, int id) {
		if (id >= 0 && id < BUTTON_REQUIREMENTS && id < FarmOptions.ALL.size()) {
			return openFarm(table, player, FarmOptions.ALL.get(id).id());
		}
		if (id >= BUTTON_CATEGORY && id < BUTTON_CATEGORY + PageRoutes.CATEGORY_PAGE_COUNT) {
			return page(table, PAGE_CATEGORY + id - BUTTON_CATEGORY);
		}
		if (dynamicRange(id) == DynamicRange.CUSTOM_PACE) {
			table.build().setPace(BuildPace.ofPercent(id - BUTTON_PACE_CUSTOM));
			return true;
		}
		if (dynamicRange(id) == DynamicRange.SWAP_PICK) {
			return pickSwap(table, player, id - BUTTON_SWAP_PICK);
		}
		if (dynamicRange(id) == DynamicRange.SWAP_OPEN) {
			return openSwap(table, player, id - BUTTON_SWAP_OPEN);
		}
		if (dynamicRange(id) == DynamicRange.SCHEMATIC) {
			List<FarmOptions.FarmOption> imported = FarmTemplates.imported();
			int index = id - BUTTON_SCHEME;
			return index < imported.size() && openFarm(table, player, imported.get(index).id());
		}
		return switch (id) {
			case BUTTON_TAB_BUILD -> page(table, PageRoutes.rootFor(PrimaryTab.BUILD));
			case BUTTON_TAB_FARMS -> page(table, PageRoutes.rootFor(PrimaryTab.FARMS));
			case BUTTON_TAB_SCHEMATICS -> page(table, PageRoutes.rootFor(PrimaryTab.SCHEMATICS));
			case BUTTON_TAB_SETTINGS -> page(table, PageRoutes.rootFor(PrimaryTab.SETTINGS));
			case BUTTON_MATERIALS, BUTTON_SWAP_BACK, BUTTON_SWAP_PRESETS_BACK -> page(table, PAGE_MATERIALS);
			case BUTTON_SWAP_PRESETS -> page(table, PAGE_SWAP_PRESETS);
			case BUTTON_MATERIALS_BACK, BUTTON_BACK, BUTTON_FARM_INFO_BACK -> page(table, PAGE_WORK);
			case BUTTON_FARM_INFO -> page(table, PAGE_FARM_INFO);
			case BUTTON_MENU, BUTTON_CATEGORY_BACK -> page(table, PAGE_SELECT);
			case BUTTON_SCHEMES -> page(table, PAGE_SCHEMES);
			case BUTTON_SCHEMES_HELP -> page(table, PAGE_SCHEMES_HELP);
			case BUTTON_SCHEMES_HELP_BACK -> page(table, PAGE_SCHEMES);
			case BUTTON_SPEED_BACK, BUTTON_COOP_BACK -> page(table, PAGE_OPTIONS);
			case BUTTON_SPEED_OPEN -> page(table, PAGE_SPEED);
			case BUTTON_COOP_OPEN -> page(table, PAGE_COOP);
			case BUTTON_FARM_BACK -> page(table, PAGE_LOADED);
			case BUTTON_FARM_OPEN -> page(table, PAGE_FARM);
			case BUTTON_MY_FARM_INFO -> page(table, PAGE_MY_FARM_INFO);
			case BUTTON_FARM_CONTROLS -> page(table, PAGE_FARM_CONTROLS);
			case BUTTON_REQUIREMENTS -> page(table, PAGE_REQUIREMENTS);
			case BUTTON_PACE, BUTTON_PACE + 1, BUTTON_PACE + 2 -> {
				table.build().setPace(BuildPace.LEVELS[id - BUTTON_PACE]);
				yield true;
			}
			case BUTTON_BUILD -> build(table, player);
			case BUTTON_QUEUE_START -> table.startQueued(player);
			case BUTTON_QUEUE_CLEAR -> {
				table.clearQueue();
				yield true;
			}
			case BUTTON_PAUSE -> table.build().pause();
			case BUTTON_DELIVER_ALL -> table.deliverAll(player);
			case BUTTON_DELIVER_NEARBY -> table.deliverNearby(player);
			case BUTTON_RETURN_ALL -> table.returnItems(player);
			case BUTTON_PROTECT_FARMS -> toggleFarmProtection(player);
			case BUTTON_STORAGE_ALERT -> cycleStorageAlert(player);
			case BUTTON_DISCARD -> {
				table.discard(player);
				yield true;
			}
			default -> false;
		};
	}

	static DynamicRange dynamicRange(int id) {
		if (id >= BUTTON_SCHEME && id < BUTTON_SWAP_OPEN) {
			return DynamicRange.SCHEMATIC;
		}
		if (id >= BUTTON_SWAP_OPEN && id < BUTTON_SWAP_PICK) {
			return DynamicRange.SWAP_OPEN;
		}
		if (id >= BUTTON_SWAP_PICK && id < BUTTON_PACE_CUSTOM) {
			return DynamicRange.SWAP_PICK;
		}
		if (id > BUTTON_PACE_CUSTOM && id <= BUTTON_PACE_CUSTOM + BuildPace.MAX_PERCENT) {
			return DynamicRange.CUSTOM_PACE;
		}
		return DynamicRange.NONE;
	}

	enum DynamicRange {
		NONE,
		SCHEMATIC,
		SWAP_OPEN,
		SWAP_PICK,
		CUSTOM_PACE
	}

	/** The player's own "Protect My Farms" switch, stored on the server because the server enforces it. */
	private static boolean toggleFarmProtection(ServerPlayerEntity player) {
		if (!DreamTableConfig.farmProtectionEnabled()) {
			return false;
		}
		FarmPreferences preferences = FarmPreferences.of(Entities.server(player));
		return savedOrTold(player, preferences.setProtectsFarms(player.getUuid(), !preferences.protectsFarms(player.getUuid())));
	}

	/** Cycles this player's storage alert threshold (Off, 75%, 85%, 90%, 95%, 100%). */
	private static boolean cycleStorageAlert(ServerPlayerEntity player) {
		FarmPreferences preferences = FarmPreferences.of(Entities.server(player));
		int current = preferences.storageAlertThreshold(player.getUuid());
		int next = FarmPreferences.STORAGE_ALERT_STEPS[0];
		for (int index = 0; index < FarmPreferences.STORAGE_ALERT_STEPS.length; index++) {
			if (FarmPreferences.STORAGE_ALERT_STEPS[index] == current) {
				next = FarmPreferences.STORAGE_ALERT_STEPS[(index + 1) % FarmPreferences.STORAGE_ALERT_STEPS.length];
				break;
			}
		}
		return savedOrTold(player, preferences.setStorageAlertThreshold(player.getUuid(), next));
	}

	/** A switch refused for the saved-player limit is told to the player instead of doing nothing. */
	private static boolean savedOrTold(ServerPlayerEntity player, boolean saved) {
		if (!saved) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.protect_farms_full"));
		}
		return saved;
	}

	private static boolean page(TableSession table, int page) {
		table.setPage(page);
		return true;
	}

	private static boolean build(TableSession table, ServerPlayerEntity player) {
		if (table.build().canResume()) {
			return table.build().begin(player, false);
		}
		// A new build starts only where the player placed it; the client's Build sends that spot with PlaceFarmPayload.
		if (DreamTableBlockEntity.PHASE_IDLE.equals(table.getPhase()) && !table.getSelectedFarm().isEmpty() && table.hasAnchor()) {
			return table.build().begin(player, true);
		}
		return false;
	}

	private static boolean openSwap(TableSession table, ServerPlayerEntity player, int material) {
		if (!table.canSwap(material) || table.swapOptions(material).isEmpty()) {
			// The client cannot see a repair, so it may offer a swap the server refuses: say why.
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.swap_locked"));
			return false;
		}
		table.setSwapMaterial(material);
		return page(table, PAGE_SWAP);
	}

	private static boolean pickSwap(TableSession table, ServerPlayerEntity player, int option) {
		int material = table.getSwapMaterial();
		if (material < 0 || !table.setSwap(material, option, player)) {
			return false;
		}
		return page(table, PAGE_MATERIALS);
	}

	/** Opening the current farm returns to it; another farm only replaces it when nothing was started. */
	private static boolean openFarm(TableSession table, ServerPlayerEntity player, String id) {
		if (!id.equals(table.getSelectedFarm())) {
			if (table.hasProgress()) {
				return true;
			}
			table.setSelectedFarm(id, player);
		}
		return page(table, PAGE_WORK);
	}
}
