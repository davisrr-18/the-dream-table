package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.DreamTableConfig;
import com.davisr.thedreamtable.network.TableNoticePayload;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.farm.FarmStep;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.FarmAreas;
import com.davisr.thedreamtable.farm.FarmDismantler;
import com.davisr.thedreamtable.farm.FarmKey;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmOperation;
import com.davisr.thedreamtable.farm.FarmSite;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BeehiveBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;
//? if >=1.21.11 {
/*import net.minecraft.entity.SpawnReason;
*///?}

import java.util.BitSet;
import java.util.List;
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
	 * Spawns up to {@code count} of a mob inside a finished farm and takes its price from the player's inventory, free in
	 * Creative. The farm's limit counts the mobs of that kind already in it, so buying again only replaces the lost ones.
	 */
	public static void addMobs(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm, FarmMobs.Mob mob, int count) {
		if (!DreamTableConfig.addFarmMobs()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_off"));
			return;
		}
		if (farm.farm().operation() != FarmOperation.READY) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_busy"));
			return;
		}
		FarmTemplate template = checked(session, player, farm);
		if (template == null || count <= 0 || !mob.farmId().equals(FarmTemplates.baseId(template.id()))) {
			return;
		}
		ServerWorld world = farm.world();
		if (mob == FarmMobs.Mob.ZOMBIE && world.getDifficulty() == Difficulty.PEACEFUL) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_peaceful"));
			return;
		}
		FarmSite site = farm.farm().site();
		List<BlockPos> spots = FarmMobs.spots(template, mob).stream()
				.map(spot -> site.target(template, FarmStep.block(spot.getX(), spot.getY(), spot.getZ(), Blocks.AIR.getDefaultState(), null, null)))
				.toList();
		if (spots.isEmpty()) {
			return;
		}
		if (!spots.stream().allMatch(world::isChunkLoaded)) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_unloaded"));
			return;
		}
		if (mob.exclusive()) {
			for (FarmMobs.Mob other : FarmMobs.of(mob.farmId())) {
				if (other != mob && !world.getEntitiesByType(other.type(), site.footprint(template).expand(2.0), Entity::isAlive).isEmpty()) {
					TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_one_kind", other.type().getName()));
					return;
				}
			}
		}
		// Babies don't count: a working farm is full of them, and they must not keep the player from replacing the adults.
		int present = world.getEntitiesByType(mob.type(), site.footprint(template).expand(2.0),
				entity -> entity.isAlive() && !(entity instanceof LivingEntity living && living.isBaby())).size();
		if (mob == FarmMobs.Mob.BEE) {
			present += beesInNests(world, template, site);
		}
		int wanted = Math.min(count, mob.max() - present);
		if (wanted <= 0) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_full", mob.max(), mob.type().getName()));
			return;
		}
		boolean free = player.isCreative();
		int cost = wanted * mob.price();
		if (!free && held(player, mob) < cost) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_missing", cost, mob.item().getName()));
			return;
		}
		int spawned = 0;
		for (int index = 0; index < wanted; index++) {
			if (spawnMob(world, mob, spots.get((present + index) % spots.size()))) {
				spawned++;
			}
		}
		if (!free) {
			take(player, mob, spawned * mob.price());
		}
		TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.mobs_added", spawned, mob.type().getName()));
	}

	/** Bees resting in a nest are data of the block, not entities in the world, so they are counted from the nests. */
	private static int beesInNests(ServerWorld world, FarmTemplate template, FarmSite site) {
		int bees = 0;
		for (FarmStep step : template.steps()) {
			if (!step.isEntity() && step.state() != null && step.state().getBlock() instanceof BeehiveBlock
					&& world.getBlockEntity(site.target(template, step)) instanceof BeehiveBlockEntity nest) {
				bees += nest.getBeeCount();
			}
		}
		return bees;
	}

	private static boolean spawnMob(ServerWorld world, FarmMobs.Mob mob, BlockPos spot) {
		//? if <1.21.11 {
		Entity entity = mob.type().create(world);
		//?} else {
		/*Entity entity = mob.type().create(world, SpawnReason.EVENT);
		*///?}
		if (!(entity instanceof MobEntity living)) {
			return false;
		}
		living.setPosition(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
		living.setPersistent();
		if (living instanceof ZombieEntity zombie) {
			zombie.setBaby(false);
		}
		return world.spawnEntity(living);
	}

	/** How many of the price's item the player carries; renamed or otherwise changed stacks are never taken. */
	private static int held(ServerPlayerEntity player, FarmMobs.Mob mob) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory().size(); slot++) {
			ItemStack stack = player.getInventory().getStack(slot);
			if (stack.isOf(mob.item()) && MaterialLedger.plain(stack)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	private static void take(ServerPlayerEntity player, FarmMobs.Mob mob, int amount) {
		for (int slot = 0; slot < player.getInventory().size() && amount > 0; slot++) {
			ItemStack stack = player.getInventory().getStack(slot);
			if (stack.isOf(mob.item()) && MaterialLedger.plain(stack)) {
				int taken = Math.min(amount, stack.getCount());
				stack.decrement(taken);
				amount -= taken;
			}
		}
		player.getInventory().markDirty();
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
