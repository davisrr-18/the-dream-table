package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.network.TableNoticePayload;
import com.davisr.thedreamtable.farm.FarmAreas;
import com.davisr.thedreamtable.farm.FarmDismantler;
import com.davisr.thedreamtable.farm.FarmKey;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmOperation;
import com.davisr.thedreamtable.farm.FarmSite;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

import java.util.BitSet;
import java.util.UUID;

/**
 * Repairing and taking down a player's finished farm from My Farms, at the table they are using.
 * Both use the design the farm was built with, saved with it, not the current one.
 * A repair is a new build of the same farm at the same spot, facing and swaps: blocks still in place are skipped,
 * so only the missing ones are placed and paid for, and a spot where the player put another block is left as it is. Taking down removes the blocks the table
 * placed that still match the farm and hands back the ones it was paid for, a few per tick like any other take-apart.
 */
public final class FarmCare {
	private FarmCare() {
	}

	public static boolean repair(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm) {
		FarmTemplate template = checked(session, player, farm);
		if (template == null) {
			return false;
		}
		FarmSite site = farm.farm().site();
		if (site.anchor() == null) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_unsupported"));
			return false;
		}
		if (session.hasProgress() || session.isBusy()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_busy"));
			return false;
		}
		FarmAreas.Presence presence = FarmAreas.presence(farm.world(), template, site, farm.farm().swaps());
		if (!presence.unloaded() && presence.missing() == 0 && presence.needs().isEmpty()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_nothing"));
			return false;
		}
		ServerWorld world = farm.world();
		// Everything that can refuse is asked before the session or the lease changes, so a refused Repair leaves the player's
		// selection, placement and swaps alone. Choosing the farm would hand back the delivered materials.
		String problem = session.repairProblem(world, player, template, site, farm.farm().instanceId());
		if (problem != null) {
			TableNoticePayload.problem(player, Text.translatable(problem));
			return false;
		}
		FarmAreas areas = FarmAreas.of(world);
		UUID operationId = UUID.randomUUID();
		if (areas.beginRepair(farm.farm().instanceId(), player.getUuid(), session.getPos(), operationId).isEmpty()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_busy"));
			return false;
		}
		session.setSelectedFarm(template.id(), player);
		session.restoreSwaps(farm.farm().swaps());
		session.setPlacement(site.anchor(), site.facing(), site.mirrored());
		RepairContext context = new RepairContext(FarmKey.of(world, farm.farm().instanceId()), farm.farm().ownerUuid(), player.getUuid(), operationId);
		if (!session.build().beginRepair(player, context)) {
			areas.failRepair(farm.farm().instanceId(), operationId);
			return false;
		}
		session.setPage(DreamTableScreenHandler.PAGE_WORK);
		TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.repairing"));
		return true;
	}

	public static boolean takeDown(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm) {
		if (farm.farm().operation() != FarmOperation.READY) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_busy"));
			return false;
		}
		FarmTemplate template = checked(session, player, farm);
		if (template == null) {
			return false;
		}
		FarmSite site = farm.farm().site();
		BitSet placed = (BitSet) farm.farm().placed().clone();
		// Refused before the record is released: a farm that can't be taken apart must stay listed and protected.
		if (!FarmDismantler.mayTakeDown(farm.world(), player, template, site, farm.farm().swaps(), placed)) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.take_down_denied"));
			return false;
		}
		// The job and its area claim belong to this table, which ticks and keeps them, not to the table the farm came from.
		FarmAreas areas = FarmAreas.of(farm.world());
		// Snapshot before the record is released: releasing drops its alert state, which a partial Take Down brings back.
		NbtCompound alerts = areas.alerts(farm.farm().instanceId()).map(saved -> saved.write(new NbtCompound())).orElse(null);
		NbtCompound production = areas.production(farm.farm().instanceId()).map(saved -> saved.write(new NbtCompound())).orElse(null);
		FarmDismantler job = new FarmDismantler(player.getUuid(), template, site, farm.farm().swaps(), placed, farm.farm().paid(),
				farm.farm().faceCharged(), session.table().getPos(),
				new FarmDismantler.Identity(farm.farm().instanceId(), farm.farm().ownerUuid(), farm.farm().customName(), alerts, production));
		areas.release(farm.farm().key());
		// The claim keeps guarding the farm: it is released above, and a dismantling farm must stay protected too.
		areas.claim(job.areaKey(), site.footprint(template), job.guard());
		session.table().startDismantling(job);
		TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.taking_down"));
		return true;
	}

	/**
	 * The design the farm was built with, saved with it, when it is in this table's dimension; otherwise null, after
	 * telling the player. Repairs and take-aparts always use it, so an update that changes the farm doesn't matter.
	 */
	private static FarmTemplate checked(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm) {
		if (session.table().getWorld() != farm.world()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.other_dimension"));
			return null;
		}
		FarmTemplate template = farm.farm().layout();
		if (template == null) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.farm_design_lost"));
		}
		return template;
	}
}
