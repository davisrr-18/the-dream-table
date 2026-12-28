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
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Difficulty;
//? if >=1.21.11 {
/*import net.minecraft.entity.SpawnReason;
*///?}

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Repairing and taking down a player's finished farm from My Farms, at the table they are using.
 * Both use the design the farm was built with, saved with it, not the current one.
 * A repair is a new build of the same farm at the same spot, facing and swaps: blocks still in place are skipped,
 * so only the missing ones are placed and paid for, and a spot where the player put another block is left as it is. Taking down removes the blocks the table
 * placed that still match the farm and hands back the ones it was paid for, a few per tick like any other take-apart.
 */
public final class FarmCare {
	private static final double COUNT_MARGIN = 2.0;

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
				new FarmDismantler.Identity(farm.farm().instanceId(), farm.farm().ownerUuid(), farm.farm().customName(), farm.farm().animal(), alerts, production));
		areas.release(farm.farm().key());
		// The claim keeps guarding the farm: it is released above, and a dismantling farm must stay protected too.
		areas.claim(job.areaKey(), site.footprint(template), job.guard());
		session.table().startDismantling(job);
		TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.taking_down"));
		return true;
	}

	/**
	 * Sets the animal of a finished Animal Farm. Refused for another farm, for a non-animal mob, while the farm is busy
	 * or unloaded, or while any animal of another kind is alive inside the farm.
	 */
	public static boolean setAnimal(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm, FarmMobs.Mob mob) {
		if (farm.farm().operation() != FarmOperation.READY) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_busy"));
			return false;
		}
		FarmTemplate template = checked(session, player, farm);
		if (template == null || !FarmMobs.isAnimalChoice(template.id(), mob)) {
			return false;
		}
		ServerWorld world = farm.world();
		FarmSite site = farm.farm().site();
		List<BlockPos> spots = worldSpots(template, site, mob);
		if (spots.isEmpty()) {
			return false;
		}
		if (!mobsLoaded(world, template, site)) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_unloaded"));
			return false;
		}
		FarmMobs.Mob blocker = FarmMobs.otherAnimalPresent(mob, presentKinds(world, template, site, farm.farm().instanceId(), mob.farmId()));
		if (blocker != null) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_one_kind", blocker.type().getName()));
			return false;
		}
		return FarmAreas.of(world).setAnimal(farm.farm().instanceId(), mob);
	}

	/**
	 * Spawns up to {@code count} of a mob inside a finished farm and takes its price from the player's inventory, free in
	 * Creative. The farm's limit counts the mobs of that kind already in it, so buying again only replaces the lost ones.
	 */
	public static boolean addMobs(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm, FarmMobs.Mob mob, int count) {
		if (!DreamTableConfig.addFarmMobs()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_off"));
			return false;
		}
		if (farm.farm().operation() != FarmOperation.READY) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_busy"));
			return false;
		}
		FarmTemplate template = checked(session, player, farm);
		if (template == null || count <= 0 || !mob.farmId().equals(FarmTemplates.baseId(template.id()))
				|| !FarmMobs.allowedForChoice(mob, farm.farm().animal())) {
			return false;
		}
		ServerWorld world = farm.world();
		if (mob == FarmMobs.Mob.ZOMBIE && world.getDifficulty() == Difficulty.PEACEFUL) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_peaceful"));
			return false;
		}
		FarmSite site = farm.farm().site();
		List<BlockPos> spots = worldSpots(template, site, mob);
		if (spots.isEmpty()) {
			return false;
		}
		if (!mobsLoaded(world, template, site)) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_unloaded"));
			return false;
		}
		UUID self = farm.farm().instanceId();
		if (mob.exclusive()) {
			FarmMobs.Mob blocker = FarmMobs.otherAnimalPresent(mob, presentKinds(world, template, site, self, mob.farmId()));
			if (blocker != null) {
				TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_one_kind", blocker.type().getName()));
				return false;
			}
		}
		int present = countMobs(world, template, site, self, mob);
		int wanted = Math.min(count, mob.max() - present);
		if (wanted <= 0) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_full", mob.max(), mob.type().getName()));
			return false;
		}
		boolean free = player.isCreative();
		int cost = wanted * mob.price();
		if (!free && held(player, mob.item()) < cost) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_missing", cost, mob.item().getName()));
			return false;
		}
		List<BlockPos> targets = mob.onePerSpot() ? unoccupiedSpots(world, template, site, self, mob, spots) : List.of();
		int spawned = 0;
		for (int index = 0; index < wanted; index++) {
			BlockPos spot = index < targets.size() ? targets.get(index) : spots.get((present + index) % spots.size());
			if (spawnMob(world, mob, spot)) {
				spawned++;
			}
		}
		if (!free) {
			take(player, mob.item(), spawned * mob.price());
		}
		if (spawned > 0 && mob.exclusive() && farm.farm().animal() == null) {
			FarmAreas.of(world).setAnimal(farm.farm().instanceId(), mob);
		}
		TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.mobs_added", spawned, mob.type().getName()));
		return spawned > 0;
	}

	/**
	 * Puts up to {@code count} ready adults of {@code mob} inside the farm into love mode, always an even number, taking
	 * {@link FarmMobs#FOOD_PER_ANIMAL} food items per animal (free in Creative).
	 */
	public static boolean feed(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm, FarmMobs.Mob mob, int count) {
		if (!DreamTableConfig.addFarmMobs()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_off"));
			return false;
		}
		if (farm.farm().operation() != FarmOperation.READY) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_busy"));
			return false;
		}
		FarmTemplate template = checked(session, player, farm);
		if (template == null || count <= 0 || count % 2 != 0 || !mob.canFeed() || !mob.farmId().equals(FarmTemplates.baseId(template.id()))
				|| !FarmMobs.allowedForChoice(mob, farm.farm().animal())) {
			return false;
		}
		ServerWorld world = farm.world();
		FarmSite site = farm.farm().site();
		List<BlockPos> spots = worldSpots(template, site, mob);
		if (spots.isEmpty()) {
			return false;
		}
		if (!mobsLoaded(world, template, site)) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_unloaded"));
			return false;
		}
		UUID self = farm.farm().instanceId();
		List<AnimalEntity> ready = readyToFeed(world, template, site, self, mob);
		// The Chicken Farm doesn't need breeding to run, so feeding never takes its flock past the limit (and the lag).
		int room = mob == FarmMobs.Mob.CHICKEN ? mob.max() - flock(world, template, site, self, mob) : Integer.MAX_VALUE;
		if (room <= 0) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.feed_full", mob.max(), mob.type().getName()));
			return false;
		}
		int toFeed = FarmMobs.feedable(count, ready.size(), room);
		if (toFeed < 2) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.feed_none_ready", mob.type().getName()));
			return false;
		}
		boolean free = player.isCreative();
		int cost = toFeed * FarmMobs.FOOD_PER_ANIMAL;
		if (!free && held(player, mob.food()) < cost) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_missing", cost, mob.food().getName()));
			return false;
		}
		for (int index = 0; index < toFeed; index++) {
			ready.get(index).lovePlayer(player);
		}
		if (!free) {
			take(player, mob.food(), cost);
		}
		if (mob.exclusive() && farm.farm().animal() == null
				&& FarmMobs.canChooseAnimal(template.id(), mob, presentKinds(world, template, site, self, mob.farmId()))) {
			FarmAreas.of(world).setAnimal(self, mob);
		}
		TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.mobs_fed", toFeed, mob.type().getName()));
		return true;
	}

	/** Whether every chunk the counting box touches has both its blocks and its entities loaded. */
	public static boolean mobsLoaded(ServerWorld world, FarmTemplate template, FarmSite site) {
		return chunksLoaded(countingBox(template, site),
				(cx, cz) -> world.isChunkLoaded(cx, cz) && world.isChunkLoaded(ChunkPos.toLong(cx, cz)));
	}

	static boolean chunksLoaded(Box box, BiPredicate<Integer, Integer> loaded) {
		int minChunkX = MathHelper.floor(box.minX) >> 4;
		int maxChunkX = MathHelper.floor(box.maxX - 1.0E-6) >> 4;
		int minChunkZ = MathHelper.floor(box.minZ) >> 4;
		int maxChunkZ = MathHelper.floor(box.maxZ - 1.0E-6) >> 4;
		for (int cx = minChunkX; cx <= maxChunkX; cx++) {
			for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
				if (!loaded.test(cx, cz)) {
					return false;
				}
			}
		}
		return true;
	}

	/**
	 * Mobs of {@code mob} counted toward the farm's limit: for chickens, the whole flock above the hopper floor (babies
	 * and babies on the way included); otherwise adults, with bees resting in nests added.
	 */
	public static int countMobs(ServerWorld world, FarmTemplate template, FarmSite site, UUID self, FarmMobs.Mob mob) {
		if (mob == FarmMobs.Mob.CHICKEN) {
			return flock(world, template, site, self, mob);
		}
		int present = mobsInFarm(world, template, site, self, mob,
				entity -> !(entity instanceof LivingEntity living && living.isBaby())).size();
		if (mob == FarmMobs.Mob.BEE) {
			present += beesInNests(world, template, site);
		}
		return present;
	}

	/**
	 * The animals living where the farm keeps them, babies and the babies on the way included. Only from the height they
	 * are put at upward: the chicks hatched from the farm's eggs are below, waiting for the lava, and are not part of it.
	 */
	private static int flock(ServerWorld world, FarmTemplate template, FarmSite site, UUID self, FarmMobs.Mob mob) {
		double floor = worldSpots(template, site, mob).stream().mapToInt(BlockPos::getY).min().orElse(0) - 0.5;
		List<? extends Entity> living = mobsInFarm(world, template, site, self, mob, entity -> entity.getY() >= floor);
		long inLove = living.stream().filter(entity -> entity instanceof AnimalEntity animal && animal.isInLove()).count();
		return flockSize(living.size(), inLove);
	}

	static int flockSize(int living, long inLove) {
		return living + (int) (inLove / 2);
	}

	/** Adults of {@code mob} inside the farm's box that can breed right now (adult, breeding age 0, not in love). */
	public static List<AnimalEntity> readyToFeed(ServerWorld world, FarmTemplate template, FarmSite site, UUID self, FarmMobs.Mob mob) {
		if (!mob.canFeed()) {
			return List.of();
		}
		return mobsInFarm(world, template, site, self, mob, FarmCare::canFeed).stream()
				.map(AnimalEntity.class::cast)
				.toList();
	}

	/** Alive mobs of {@code mob} inside this farm's counting box, skipping any standing inside another finished farm. */
	public static List<? extends Entity> mobsInFarm(ServerWorld world, FarmTemplate template, FarmSite site, UUID self, FarmMobs.Mob mob,
			Predicate<Entity> extra) {
		FarmAreas areas = FarmAreas.of(world);
		return world.getEntitiesByType(mob.type(), countingBox(template, site),
				entity -> entity.isAlive() && !areas.inOtherFinished(entity.getBlockPos(), self) && extra.test(entity));
	}

	/** Stall spots without an alive mob of {@code mob}'s type already standing in them. */
	static List<BlockPos> unoccupiedSpots(ServerWorld world, FarmTemplate template, FarmSite site, UUID self, FarmMobs.Mob mob, List<BlockPos> spots) {
		List<? extends Entity> existing = mobsInFarm(world, template, site, self, mob, entity -> true);
		List<BlockPos> free = new ArrayList<>();
		for (BlockPos spot : spots) {
			double cx = spot.getX() + 0.5;
			double cz = spot.getZ() + 0.5;
			boolean occupied = existing.stream().anyMatch(entity ->
					Math.abs(entity.getX() - cx) < 0.75 && Math.abs(entity.getZ() - cz) < 0.75
							&& entity.getY() >= spot.getY() - 0.5 && entity.getY() <= spot.getY() + 1.5);
			if (!occupied) {
				free.add(spot);
			}
		}
		return free;
	}

	private static List<FarmMobs.Mob> presentKinds(ServerWorld world, FarmTemplate template, FarmSite site, UUID self, String farmId) {
		List<FarmMobs.Mob> present = new ArrayList<>();
		for (FarmMobs.Mob candidate : FarmMobs.of(farmId)) {
			if (!mobsInFarm(world, template, site, self, candidate, entity -> true).isEmpty()) {
				present.add(candidate);
			}
		}
		return present;
	}

	private static Box countingBox(FarmTemplate template, FarmSite site) {
		return site.footprint(template).expand(COUNT_MARGIN);
	}

	private static boolean canFeed(Entity entity) {
		return entity instanceof AnimalEntity animal && animal.isAlive() && !animal.isBaby()
				&& animal.getBreedingAge() == 0 && !animal.isInLove();
	}

	private static List<BlockPos> worldSpots(FarmTemplate template, FarmSite site, FarmMobs.Mob mob) {
		return FarmMobs.spots(template, mob).stream()
				.map(spot -> site.target(template, FarmStep.block(spot.getX(), spot.getY(), spot.getZ(), Blocks.AIR.getDefaultState(), null, null)))
				.toList();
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

	/** How many of {@code item} the player carries; renamed or otherwise changed stacks are never taken. */
	public static int held(ServerPlayerEntity player, Item item) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory().size(); slot++) {
			ItemStack stack = player.getInventory().getStack(slot);
			if (stack.isOf(item) && MaterialLedger.plain(stack)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	public static void take(ServerPlayerEntity player, Item item, int amount) {
		for (int slot = 0; slot < player.getInventory().size() && amount > 0; slot++) {
			ItemStack stack = player.getInventory().getStack(slot);
			if (stack.isOf(item) && MaterialLedger.plain(stack)) {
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
	public static FarmTemplate checked(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm) {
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
