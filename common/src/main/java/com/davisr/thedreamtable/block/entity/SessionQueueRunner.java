package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.Nbts;
import com.davisr.thedreamtable.farm.FarmBuilder;
import com.davisr.thedreamtable.farm.FarmGeometry;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.MaterialSwaps;
import com.davisr.thedreamtable.network.TableNoticePayload;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.davisr.thedreamtable.block.entity.DreamTableBlockEntity.*;

/** Starts a session's queued farms one after another: when the active one is done, or when the player asks. See {@link SessionQueue}. */
final class SessionQueueRunner {
	private final TableSession session;
	private final SessionQueue queue;
	private final BuildProgress progress;
	private final SessionAreas areas;
	private final MaterialDesk desk;

	SessionQueueRunner(TableSession session, SessionQueue queue, BuildProgress progress, SessionAreas areas, MaterialDesk desk) {
		this.session = session;
		this.queue = queue;
		this.progress = progress;
		this.areas = areas;
		this.desk = desk;
	}

	/** After the build's own tick, which records a finished farm, and never from finish() itself. */
	void tick(ServerWorld world) {
		ServerPlayerEntity queued = queue.isEmpty() ? null : session.onlineOwner(world);
		if (SessionQueue.shouldStartNext(progress.is(PHASE_DONE), areas.finishedRecorded(), queue.isEmpty(), queued != null, progress.repair())) {
			startNext(queued);
		}
	}

	/**
	 * The Build queue button: starts the first queued farm of a queue nobody started. Only from a finished farm or an idle session with
	 * nothing delivered or placed, so no project in progress is replaced.
	 */
	boolean startQueued(ServerPlayerEntity starter) {
		if (queue.isEmpty()) {
			return false;
		}
		boolean free = progress.is(PHASE_IDLE) && !session.hasProgress() || progress.is(PHASE_DONE) && areas.finishedRecorded();
		if (!free) {
			TableNoticePayload.problem(starter, Text.translatable("gui.the_dream_table.farm_busy"));
			return false;
		}
		startNext(starter);
		if (!session.getSelectedFarm().isEmpty()) {
			session.setPage(DreamTableScreenHandler.PAGE_WORK);
		}
		return true;
	}

	/**
	 * Takes the first queued farm up: it becomes the selected farm with its swaps and spot, any leftover of the finished one handed back
	 * by {@link TableSession#setSelectedFarm}, and the build starts there when the spot is usable from this table. An entry that can't be
	 * read is skipped with a message; a spot that is out of this world or reach stays aimed for the player to move.
	 */
	boolean startNext(ServerPlayerEntity owner) {
		if (!(session.table().getWorld() instanceof ServerWorld world)) {
			return false;
		}
		boolean started = false;
		NbtCompound entry;
		while ((entry = queue.pop()) != null) {
			String farm = Nbts.getString(entry, "SelectedFarm");
			FarmTemplate template = FarmTemplates.get(farm);
			AimedSpot spot = Nbts.hasCompound(entry, "Aim") ? AimedSpot.fromNbt(Nbts.getCompound(entry, "Aim")) : null;
			if (template == null || spot == null) {
				tellRefused(owner, Text.translatable("gui.the_dream_table.queue_skipped"));
				continue;
			}
			Text name = SessionQueue.name(farm);
			session.setSelectedFarm(farm, owner);
			desk.restoreSwaps(usableSwaps(template, MaterialLedger.readSwaps(entry)));
			session.rememberAim(spot.dimension(), spot.anchor(), spot.facing(), spot.mirrored());
			boolean sameWorld = world.getRegistryKey().getValue().equals(spot.dimension());
			if (!AimedSpot.usableHere(sameWorld, FarmGeometry.withinReach(session.getPos(), spot.anchor()))) {
				tellRefused(owner, Text.translatable("gui.the_dream_table.queue_unusable", name));
				break;
			}
			session.setPlacement(spot.anchor(), spot.facing(), spot.mirrored());
			// Asked here too, so the refusal goes to chat with its reason, which begin() only shows on the HUD.
			String problem = areas.problemAt(world, owner, FarmBuilder.site(session), template, null);
			if (problem != null) {
				session.clearPlacement();
				tellRefused(owner, Text.translatable("gui.the_dream_table.queue_refused", name, Text.translatable(problem)));
				break;
			}
			started = session.build().begin(owner, true);
			if (started) {
				TableNoticePayload.info(owner, Text.translatable("gui.the_dream_table.queue_started", name, queue.size()));
			} else {
				session.clearPlacement();
				tellRefused(owner, Text.translatable("gui.the_dream_table.queue_failed", name));
			}
			break;
		}
		session.sync();
		return started;
	}

	/** A queued farm that did not start: the HUD notice, and chat, since the player may not be looking at the table when it happens. */
	private static void tellRefused(ServerPlayerEntity owner, Text text) {
		TableNoticePayload.problem(owner, text);
		owner.sendMessage(text, false);
	}

	/** The queued swaps this farm can still use: its own materials, swapped for a block it offers. A saved or edited entry can name anything. */
	private static Map<Item, Item> usableSwaps(FarmTemplate template, Map<Item, Item> saved) {
		Map<Item, Item> usable = new LinkedHashMap<>();
		saved.forEach((original, swapped) -> {
			if (swapped != original && MaterialSwaps.options(template, original).contains(swapped)) {
				usable.put(original, swapped);
			}
		});
		return usable;
	}
}
