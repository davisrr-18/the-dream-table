package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.FarmListing;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.network.FarmDetailsPayload;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

/** The texts of a finished farm's page, made from the farm and its details; pure, so the tests read them without a screen. */
final class FarmTexts {
	/** Observed minutes before the production line shows a rate instead of "measuring". */
	static final int PRODUCTION_MINUTES = 10;

	private FarmTexts() {
	}

	/** Operating state, Keep Loaded state, and distance or dimension for the selected farm. */
	static Text summaryText(FarmLoader.Entry farm, FarmListing.Viewer viewer) {
		Text state = farm.available() ? LoadedFarmsPage.state(farm) : Text.translatable(FarmTemplates.isImported(farm.farmId())
				? "gui.the_dream_table.farm_file_missing" : "gui.the_dream_table.farm_removed");
		Text loadedState = Text.translatable(farm.loaded() ? "gui.the_dream_table.kept_loaded" : "gui.the_dream_table.not_kept_loaded");
		int away = FarmListing.blocksAway(farm, viewer);
		Text location = away >= 0 ? Text.translatable("gui.the_dream_table.blocks_away", away) : LoadedFarmsPage.dimension(farm.dimension());
		Text operating = Text.translatable("gui.the_dream_table.joined", loadedState, location);
		Text summary = Text.translatable("gui.the_dream_table.joined", state, operating);
		return farm.owned() ? summary : Text.translatable("gui.the_dream_table.joined",
				Text.translatable("gui.the_dream_table.shared_by", farm.ownerName()), summary);
	}

	static Text storageText(FarmDetailsPayload details) {
		if (details == null) {
			return Text.translatable("gui.the_dream_table.loaded_waiting");
		}
		if (!details.loaded()) {
			return Text.translatable("gui.the_dream_table.storage_unloaded");
		}
		if (details.containers() == 0) {
			return Text.translatable("gui.the_dream_table.storage_none");
		}
		int percent = details.capacity() == 0 ? 0 : details.stored() * 100 / details.capacity();
		return Text.translatable("gui.the_dream_table.storage_use", details.stored(), details.capacity(), percent);
	}

	static Text infoText(FarmDetailsPayload details) {
		return details.containers() > 0
				? Text.translatable("gui.the_dream_table.farm_info", details.blocks(), details.containers())
				: Text.translatable("gui.the_dream_table.farm_size", details.blocks());
	}

	/** Null when the farm has no readable storage to measure; otherwise says it is still measuring, found nothing, or heads the list. */
	static Text productionText(FarmDetailsPayload details) {
		if (details == null || !details.loaded() || details.containers() == 0) {
			return null;
		}
		if (details.productionMinutes() < PRODUCTION_MINUTES) {
			return Text.translatable("gui.the_dream_table.production_measuring", details.productionMinutes(), PRODUCTION_MINUTES);
		}
		return Text.translatable(details.production().isEmpty() ? "gui.the_dream_table.production_none" : "gui.the_dream_table.production_title");
	}

	/** The items to draw under the production line: none while it is measuring. */
	static List<String> productionItems(FarmDetailsPayload details) {
		return details == null || details.productionMinutes() < PRODUCTION_MINUTES || productionText(details) == null ? List.of() : details.production();
	}

	static Text condition(FarmDetailsPayload details) {
		if (details.missing() == FarmLoader.UNKNOWN) {
			return Text.translatable("gui.the_dream_table.condition_unloaded");
		}
		if (details.missing() > 0 && details.changed() > 0) {
			return Text.translatable("gui.the_dream_table.condition_both", details.missing(), details.changed());
		}
		if (details.missing() > 0) {
			return Text.translatable("gui.the_dream_table.condition_missing", details.missing());
		}
		if (details.changed() > 0) {
			return Text.translatable("gui.the_dream_table.condition_changed", details.changed());
		}
		return Text.translatable("gui.the_dream_table.condition_whole");
	}

	/** Names the farm and where it is, so the second click can't hit the wrong one. */
	static Text takeDownWarning(FarmLoader.Entry farm) {
		return Text.translatable("gui.the_dream_table.take_down_warning", LoadedFarmsPage.name(farm), farm.where().getX(), farm.where().getY(), farm.where().getZ());
	}

	/** "64", "1.2k": short enough to sit under a 16 pixel icon. */
	static String shortCount(int count) {
		return count < 1000 ? Integer.toString(count) : count < 10000 ? String.format(Locale.ROOT, "%.1fk", count / 1000.0) : count / 1000 + "k";
	}

	/** Why Keep Loaded can't be changed, or null when it can. */
	static Text keepLoadedReason(int limit, boolean loaded, boolean ownerQuotaFull) {
		return keepLoadedReason(limit, loaded, ownerQuotaFull, true);
	}

	static Text keepLoadedReason(int limit, boolean loaded, boolean ownerQuotaFull, boolean owned) {
		if (!owned) {
			return Text.translatable("gui.the_dream_table.reason_owner_only");
		}
		if (limit <= 0) {
			return Text.translatable("gui.the_dream_table.reason_keep_loaded_server");
		}
		return !loaded && ownerQuotaFull ? Text.translatable("gui.the_dream_table.loaded_full", limit) : null;
	}

	/** Why Repair is off, or null when it can be used: not while the table is busy, not for a whole farm. */
	static Text repairReason(boolean tableBusy, int missing) {
		return repairReason(tableBusy, missing, false);
	}

	static Text repairReason(boolean tableBusy, int missing, boolean hasNeeds) {
		if (tableBusy) {
			return Text.translatable("gui.the_dream_table.repair_busy");
		}
		return missing == 0 && !hasNeeds ? Text.translatable("gui.the_dream_table.reason_repair_whole") : null;
	}

	/** {@code limit} is the server's Keep Loaded limit; {@code canLoad} whether this farm could be switched on. */
	static Text loadedLabel(FarmLoader.Entry farm, int limit, boolean canLoad) {
		if (farm.loaded()) {
			return Text.translatable("gui.the_dream_table.keep_loaded_on");
		}
		if (limit <= 0) {
			return Text.translatable("gui.the_dream_table.keep_loaded_disabled");
		}
		return Text.translatable(canLoad ? "gui.the_dream_table.keep_loaded_off" : "gui.the_dream_table.keep_loaded_limit");
	}

	/** "Repair · 12 missing", "Nothing To Repair" when the farm is whole, or just "Repair" while part of it is unloaded or only entities are needed. */
	static Text repairLabel(FarmLoader.Entry farm) {
		return repairLabel(farm, false);
	}

	static Text repairLabel(FarmLoader.Entry farm, boolean hasNeeds) {
		if (farm.missing() == 0) {
			return Text.translatable(hasNeeds ? "gui.the_dream_table.repair" : "gui.the_dream_table.repair_none");
		}
		if (farm.missing() == FarmLoader.UNKNOWN) {
			return Text.translatable("gui.the_dream_table.repair");
		}
		return Text.translatable("gui.the_dream_table.repair_missing", farm.missing());
	}
}
