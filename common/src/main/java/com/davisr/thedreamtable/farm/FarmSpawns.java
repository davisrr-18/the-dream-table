package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.block.entity.TableSession;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.entity.SpawnReason;
*///?}
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Mobs and minecarts the builder places, and the empty bucket it hands back after pouring water. */
final class FarmSpawns {
	/** Two blocks catches boats or minecarts that drifted or rolled past the farm's edge without reaching far into neighbors. */
	static final double ENTITY_SEARCH_MARGIN = 2.0;

	enum Result {
		PLACED, PRESENT, BLOCKED, FAILED, UNLOADED
	}

	record EntitySurvey(Map<Integer, Result> byStep, BlockPos unloadedSpot) {
		static final EntitySurvey EMPTY = new EntitySurvey(Map.of(), null);

		Result ofStep(int index) {
			return byStep.getOrDefault(index, Result.FAILED);
		}
	}

	record LoadedEntity<T>(T ref, EntityType<?> type, Vec3d pos, T vehicle, int vehiclePassengers,
			@Nullable BlockPos attachedPos, @Nullable Direction facing, @Nullable String variant) {
		LoadedEntity(T ref, EntityType<?> type, Vec3d pos, T vehicle, int vehiclePassengers) {
			this(ref, type, pos, vehicle, vehiclePassengers, null, null, null);
		}
	}

	interface PairingOperations<T> {
		T createPassenger();

		T createCart();

		boolean spawn(T entity);

		boolean mount(T passenger, T cart);

		void discard(T entity);
	}

	private FarmSpawns() {
	}

	static Result spawn(ServerWorld world, FarmTemplate template, FarmSite site, BlockPos pos, FarmStep step) {
		if (!step.minecart()) {
			Entity entity = createPassenger(world, template, site, pos, step);
			return entity != null && world.spawnEntity(entity) ? Result.PLACED : Result.FAILED;
		}
		Pairing pairing = pairing(world, pos, step);
		return spawnMinecart(pairing.action(), pairing.passenger(), pairing.cart(), new PairingOperations<>() {
			@Override
			public Entity createPassenger() {
				return FarmSpawns.createPassenger(world, template, site, pos, step);
			}

			@Override
			public Entity createCart() {
				//? if <1.21.11 {
				Entity cart = EntityType.MINECART.create(world);
				//?} else {
				/*Entity cart = EntityType.MINECART.create(world, SpawnReason.EVENT);
				*///?}
				if (cart != null) {
					cart.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
				}
				return cart;
			}

			@Override
			public boolean spawn(Entity entity) {
				return world.spawnEntity(entity);
			}

			@Override
			public boolean mount(Entity passenger, Entity cart) {
				//? if <1.21.11 {
				return passenger.startRiding(cart, true);
				//?} else {
				/*return passenger.startRiding(cart, true, false);
				*///?}
			}

			@Override
			public void discard(Entity entity) {
				entity.discard();
			}
		});
	}

	/**
	 * Reports whether an entity step is complete, repairable, or blocked. Only each entity's own position counts, not
	 * its width, so one in the next cell doesn't satisfy or block this step.
	 */
	static Result status(ServerWorld world, FarmTemplate template, FarmSite site, BlockPos pos, FarmStep step) {
		if (step.minecart()) {
			return switch (pairing(world, pos, step).action()) {
				case COMPLETE -> Result.PRESENT;
				case BLOCKED -> Result.BLOCKED;
				default -> Result.FAILED;
			};
		}
		if (HangingEntities.isHanging(step.entity())) {
			BlockPos attach = HangingEntities.attachPos(world, template, site, step);
			Direction expectedFacing = step.entityFacing() == null ? null : site.orient(step.entityFacing());
			String expectedVariant = HangingEntities.resolvedVariantId(world, step);
			Box search = new Box(attach).expand(step.entity() == EntityType.PAINTING ? 4.0 : 0.5);
			for (Entity entity : world.getEntitiesByType(step.entity(), search, Entity::isAlive)) {
				BlockPos spot = HangingEntities.attachedPosOf(entity);
				if (spot != null && HangingEntities.matches(attach, expectedFacing, expectedVariant,
						spot, HangingEntities.facingOf(entity), HangingEntities.variantOf(entity))) {
					return Result.PRESENT;
				}
			}
			return Result.FAILED;
		}
		return passengers(world, pos, step).isEmpty() ? Result.FAILED : Result.PRESENT;
	}

	/**
	 * Surveys every paid entity step of a farm in one world query for Repair and presence checks:
	 * matches each step at its own spot first, then matches remaining steps one-to-one with
	 * remaining loaded entities inside the grown footprint.
	 */
	static EntitySurvey survey(ServerWorld world, FarmTemplate template, FarmSite site) {
		List<PaidEntityStep> rawSteps = paidEntitySteps(template, site);
		if (rawSteps.isEmpty()) {
			return EntitySurvey.EMPTY;
		}
		List<PaidEntityStep> steps = new ArrayList<>(rawSteps.size());
		for (PaidEntityStep entry : rawSteps) {
			if (HangingEntities.isHanging(entry.step().entity())) {
				BlockPos attach = HangingEntities.attachPos(world, template, site, entry.step());
				Direction expectedFacing = entry.step().entityFacing() == null ? null : site.orient(entry.step().entityFacing());
				String expectedVariant = HangingEntities.resolvedVariantId(world, entry.step());
				steps.add(new PaidEntityStep(entry.index(), entry.pos(), entry.step(), entry.duplicates(), attach, expectedFacing, expectedVariant));
			} else {
				steps.add(entry);
			}
		}
		Box searchBox = site.footprint(template).expand(ENTITY_SEARCH_MARGIN);
		BlockPos unloadedBoxSpot = firstUnloadedChunkSpot(searchBox,
				chunk -> world.isChunkLoaded(chunk.x, chunk.z) && world.isChunkLoaded(chunk.toLong()));
		List<Entity> raw = world.getOtherEntities(null, searchBox, Entity::isAlive);
		List<LoadedEntity<Entity>> loaded = new ArrayList<>(raw.size());
		for (Entity entity : raw) {
			Entity vehicle = entity.getVehicle();
			int vehiclePassengers = vehicle == null ? 0 : vehicle.getPassengerList().size();
			loaded.add(new LoadedEntity<>(entity, entity.getType(), Entities.pos(entity), vehicle, vehiclePassengers,
					HangingEntities.attachedPosOf(entity), HangingEntities.facingOf(entity), HangingEntities.variantOf(entity)));
		}
		return surveyEntities(steps, searchBox,
				pos -> world.isChunkLoaded(pos) && world.isChunkLoaded(ChunkPos.toLong(pos.getX() >> 4, pos.getZ() >> 4)),
				unloadedBoxSpot, loaded);
	}

	static <T> EntitySurvey surveyEntities(List<PaidEntityStep> steps, Box searchBox,
			Predicate<BlockPos> entityChunkLoaded, BlockPos unloadedBoxSpot, List<LoadedEntity<T>> loaded) {
		if (steps.isEmpty()) {
			return EntitySurvey.EMPTY;
		}
		Map<Integer, Result> results = new HashMap<>();
		Set<T> claimed = new HashSet<>();
		List<PaidEntityStep> remaining = new ArrayList<>();
		BlockPos firstUnloaded = null;

		for (PaidEntityStep entry : steps) {
			if (!entityChunkLoaded.test(entry.pos()) || !entityChunkLoaded.test(entry.attachPos())) {
				results.put(entry.index(), Result.UNLOADED);
				if (firstUnloaded == null) {
					firstUnloaded = entry.pos();
				}
				continue;
			}
			Result own = matchAtSpot(entry, loaded, claimed);
			if (own == Result.PRESENT || own == Result.BLOCKED) {
				results.put(entry.index(), own);
			} else {
				remaining.add(entry);
			}
		}

		for (PaidEntityStep entry : remaining) {
			if (stationary(entry.step().entity())) {
				results.put(entry.index(), Result.FAILED);
				continue;
			}
			if (matchMoved(entry.step(), searchBox, loaded, claimed)) {
				results.put(entry.index(), Result.PRESENT);
			} else if (unloadedBoxSpot != null) {
				results.put(entry.index(), Result.UNLOADED);
				if (firstUnloaded == null) {
					firstUnloaded = unloadedBoxSpot;
				}
			} else {
				results.put(entry.index(), Result.FAILED);
			}
		}

		for (PaidEntityStep entry : steps) {
			Result primary = results.get(entry.index());
			for (int duplicate : entry.duplicates()) {
				results.put(duplicate, primary);
			}
		}
		return new EntitySurvey(results, firstUnloaded);
	}

	private static <T> Result matchAtSpot(PaidEntityStep entry, List<LoadedEntity<T>> loaded, Set<T> claimed) {
		BlockPos pos = entry.pos();
		FarmStep step = entry.step();
		if (HangingEntities.isHanging(step.entity())) {
			for (LoadedEntity<T> entity : loaded) {
				if (entity.type() != step.entity()) {
					continue;
				}
				BlockPos spot = entity.attachedPos() != null ? entity.attachedPos() : BlockPos.ofFloored(entity.pos());
				if (HangingEntities.matches(entry.attachPos(), entry.expectedFacing(), entry.expectedVariant(),
						spot, entity.facing(), entity.variant()) && claimed.add(entity.ref())) {
					return Result.PRESENT;
				}
			}
			return Result.FAILED;
		}
		List<LoadedEntity<T>> passengers = new ArrayList<>();
		for (LoadedEntity<T> entity : loaded) {
			if (entity.type() == step.entity() && BlockPos.ofFloored(entity.pos()).equals(pos)) {
				passengers.add(entity);
			}
		}
		if (!step.minecart()) {
			for (LoadedEntity<T> passenger : passengers) {
				if (claimed.add(passenger.ref())) {
					return Result.PRESENT;
				}
			}
			return Result.FAILED;
		}
		List<LoadedEntity<T>> carts = new ArrayList<>();
		for (LoadedEntity<T> entity : loaded) {
			if (entity.type() == EntityType.MINECART && BlockPos.ofFloored(entity.pos()).equals(pos)) {
				carts.add(entity);
			}
		}
		int freePassengers = (int) passengers.stream().filter(p -> p.vehicle() == null).count();
		int emptyCarts = (int) carts.stream().filter(c -> loaded.stream().noneMatch(e -> e.vehicle() == c.ref())).count();
		LoadedEntity<T> intactPassenger = null;
		LoadedEntity<T> intactCart = null;
		int intactPairs = 0;
		for (LoadedEntity<T> passenger : passengers) {
			for (LoadedEntity<T> cart : carts) {
				if (passenger.vehicle() == cart.ref() && passenger.vehiclePassengers() == 1) {
					intactPairs++;
					if (intactPassenger == null && !claimed.contains(passenger.ref()) && !claimed.contains(cart.ref())) {
						intactPassenger = passenger;
						intactCart = cart;
					}
				}
			}
		}
		MinecartPairing.Action action = MinecartPairing.decide(new MinecartPairing.Snapshot(
				passengers.size(), freePassengers, carts.size(), emptyCarts, intactPairs));
		if (action == MinecartPairing.Action.BLOCKED) {
			return Result.BLOCKED;
		}
		if (action == MinecartPairing.Action.COMPLETE && intactPassenger != null) {
			claimed.add(intactPassenger.ref());
			claimed.add(intactCart.ref());
			return Result.PRESENT;
		}
		return Result.FAILED;
	}

	private static <T> boolean matchMoved(FarmStep step, Box searchBox, List<LoadedEntity<T>> loaded, Set<T> claimed) {
		if (!step.minecart()) {
			for (LoadedEntity<T> entity : loaded) {
				if (entity.type() == step.entity() && searchBox.contains(entity.pos()) && claimed.add(entity.ref())) {
					return true;
				}
			}
			return false;
		}
		for (LoadedEntity<T> passenger : loaded) {
			if (passenger.type() != step.entity()
					|| passenger.vehicle() == null
					|| passenger.vehiclePassengers() != 1
					|| !searchBox.contains(passenger.pos())
					|| claimed.contains(passenger.ref())
					|| claimed.contains(passenger.vehicle())) {
				continue;
			}
			for (LoadedEntity<T> cart : loaded) {
				if (cart.ref() == passenger.vehicle() && cart.type() == EntityType.MINECART) {
					claimed.add(passenger.ref());
					claimed.add(cart.ref());
					return true;
				}
			}
		}
		return false;
	}

	private static boolean stationary(EntityType<?> type) {
		return type == EntityType.ITEM_FRAME
				|| type == EntityType.GLOW_ITEM_FRAME
				|| type == EntityType.PAINTING
				|| type == EntityType.ARMOR_STAND;
	}

	static void keepSearchChunks(ServerWorld world, FarmTemplate template, FarmSite site) {
		Box box = site.footprint(template).expand(ENTITY_SEARCH_MARGIN);
		int minChunkX = MathHelper.floor(box.minX) >> 4;
		int maxChunkX = MathHelper.floor(box.maxX - 1.0E-6) >> 4;
		int minChunkZ = MathHelper.floor(box.minZ) >> 4;
		int maxChunkZ = MathHelper.floor(box.maxZ - 1.0E-6) >> 4;
		int y = MathHelper.floor(box.minY);
		for (int cx = minChunkX; cx <= maxChunkX; cx++) {
			for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
				ChunkKeeper.keepSpot(world, new BlockPos((cx << 4) + 8, y, (cz << 4) + 8));
			}
		}
	}

	private static BlockPos firstUnloadedChunkSpot(Box box, Predicate<ChunkPos> loaded) {
		int minChunkX = MathHelper.floor(box.minX) >> 4;
		int maxChunkX = MathHelper.floor(box.maxX - 1.0E-6) >> 4;
		int minChunkZ = MathHelper.floor(box.minZ) >> 4;
		int maxChunkZ = MathHelper.floor(box.maxZ - 1.0E-6) >> 4;
		int y = MathHelper.floor(box.minY);
		for (int cx = minChunkX; cx <= maxChunkX; cx++) {
			for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
				if (!loaded.test(new ChunkPos(cx, cz))) {
					return new BlockPos((cx << 4) + 8, y, (cz << 4) + 8);
				}
			}
		}
		return null;
	}

	static List<PaidEntityStep> paidEntitySteps(FarmTemplate template, FarmSite site) {
		List<PaidEntityStep> result = new ArrayList<>();
		Map<EntitySpot, PaidEntityStep> seen = new HashMap<>();
		var growth = FarmGrowth.growth(template);
		List<FarmStep> steps = template.steps();
		for (int i = 0; i < steps.size(); i++) {
			if (growth.get(i)) {
				continue;
			}
			FarmStep step = steps.get(i);
			if (!step.isEntity() || step.item() == null) {
				continue;
			}
			BlockPos pos = site.target(template, step);
			EntitySpot spot = new EntitySpot(pos, step.entity(), step.entityFacing());
			PaidEntityStep existing = seen.get(spot);
			if (existing != null) {
				existing.duplicates().add(i);
			} else {
				PaidEntityStep entry = new PaidEntityStep(i, pos, step, new ArrayList<>());
				seen.put(spot, entry);
				result.add(entry);
			}
		}
		return result;
	}

	record PaidEntityStep(int index, BlockPos pos, FarmStep step, List<Integer> duplicates,
			BlockPos attachPos, @Nullable Direction expectedFacing, @Nullable String expectedVariant) {
		PaidEntityStep(int index, BlockPos pos, FarmStep step, List<Integer> duplicates) {
			this(index, pos, step, duplicates, pos, null, step.entityVariant());
		}
	}

	private record EntitySpot(BlockPos pos, EntityType<?> type, @Nullable Direction facing) {
	}

	static <T> Result spawnMinecart(MinecartPairing.Action action, T existingPassenger, T existingCart, PairingOperations<T> operations) {
		if (action == MinecartPairing.Action.COMPLETE) {
			return Result.PRESENT;
		}
		if (action == MinecartPairing.Action.BLOCKED) {
			return Result.BLOCKED;
		}

		T createdPassenger = null;
		T createdCart = null;
		T passenger = existingPassenger;
		T cart = existingCart;
		if (action == MinecartPairing.Action.CREATE_PASSENGER_FOR_CART || action == MinecartPairing.Action.CREATE_PAIR) {
			createdPassenger = operations.createPassenger();
			passenger = createdPassenger;
		}
		if (action == MinecartPairing.Action.CREATE_CART_FOR_PASSENGER || action == MinecartPairing.Action.CREATE_PAIR) {
			createdCart = operations.createCart();
			cart = createdCart;
		}
		if (passenger == null || cart == null
				|| (createdCart != null && !operations.spawn(createdCart))
				|| (createdPassenger != null && !operations.spawn(createdPassenger))
				|| !operations.mount(passenger, cart)) {
			if (createdCart != null) {
				operations.discard(createdCart);
			}
			if (createdPassenger != null) {
				operations.discard(createdPassenger);
			}
			return Result.FAILED;
		}
		return Result.PLACED;
	}

	private static Pairing pairing(ServerWorld world, BlockPos pos, FarmStep step) {
		List<Entity> passengers = passengers(world, pos, step);
		Box search = new Box(pos).expand(0.5);
		List<MinecartEntity> broadCarts = new ArrayList<>(world.getEntitiesByType(EntityType.MINECART, search, Entity::isAlive));
		List<MinecartEntity> carts = MinecartPairing.inCell(pos, broadCarts, Entities::pos);
		int freePassengers = (int) passengers.stream().filter(passenger -> !passenger.hasVehicle()).count();
		int emptyCarts = (int) carts.stream().filter(cart -> !cart.hasPassengers()).count();
		int intactPairs = (int) passengers.stream().filter(passenger -> carts.stream().anyMatch(cart ->
				passenger.getVehicle() == cart && cart.getPassengerList().size() == 1)).count();
		MinecartPairing.Action action = MinecartPairing.decide(new MinecartPairing.Snapshot(
				passengers.size(), freePassengers, carts.size(), emptyCarts, intactPairs));
		//? if <1.21 {
		/*Entity passenger = action == MinecartPairing.Action.CREATE_CART_FOR_PASSENGER ? passengers.get(0) : null;
		Entity cart = action == MinecartPairing.Action.CREATE_PASSENGER_FOR_CART ? carts.get(0) : null;
		*///?} else {
		Entity passenger = action == MinecartPairing.Action.CREATE_CART_FOR_PASSENGER ? passengers.getFirst() : null;
		Entity cart = action == MinecartPairing.Action.CREATE_PASSENGER_FOR_CART ? carts.getFirst() : null;
		//?}
		return new Pairing(action, passenger, cart);
	}

	private static List<Entity> passengers(ServerWorld world, BlockPos pos, FarmStep step) {
		Box search = new Box(pos).expand(0.5);
		List<Entity> broad = new ArrayList<>(world.getEntitiesByType(step.entity(), search, Entity::isAlive));
		return MinecartPairing.inCell(pos, broad, Entities::pos);
	}

	private static Entity createPassenger(ServerWorld world, FarmTemplate template, FarmSite site, BlockPos pos, FarmStep step) {
		Entity hanging = HangingEntities.create(world, template, site, step);
		if (hanging != null) {
			return hanging;
		}
		//? if <1.21.11 {
		Entity passenger = step.entity().create(world);
		//?} else {
		/*Entity passenger = step.entity().create(world, SpawnReason.EVENT);
		*///?}
		if (passenger == null) {
			return null;
		}
		double y = pos.getY() + (step.entity() == EntityType.HOPPER_MINECART || step.minecart() ? 0.0625 : 0.0);
		passenger.setPosition(pos.getX() + 0.5, y, pos.getZ() + 0.5);
		if (passenger instanceof MobEntity mob) {
			mob.setPersistent();
			mob.setAiDisabled(step.noAi());
		}
		return passenger;
	}

	private record Pairing(MinecartPairing.Action action, Entity passenger, Entity cart) {
	}

	/** Buckets that pour out their fluid when placed and leave an empty bucket behind. */
	public static boolean leavesEmptyBucket(Item item) {
		return item == Items.WATER_BUCKET || item == Items.LAVA_BUCKET || item == Items.POWDER_SNOW_BUCKET;
	}

	/**
	 * Whether a placed step is recorded as paid. A bucket that was handed back empty cost nothing lasting, so it is recorded
	 * as unpaid and Take Down refunds nothing for it. Before the empty bucket was returned for lava and powder snow, those
	 * steps were recorded as paid because the bucket was consumed, and they keep their refund. The flag is per step, so a
	 * record that mixes old and new steps never refunds a bucket that already came back.
	 */
	public static boolean recordsAsPaid(Item item, boolean paid) {
		return paid && !(item != null && leavesEmptyBucket(item));
	}

	/** Whether Take Down hands back this recorded step's item. Water is skipped because it always returned its bucket, even in records that mark it paid. */
	public static boolean refundsOnTakeDown(Item item, boolean paid) {
		return paid && item != null && item != Items.WATER_BUCKET;
	}

	static void returnBucket(ServerWorld world, TableSession table) {
		ItemStack bucket = new ItemStack(Items.BUCKET);
		ServerPlayerEntity player = table.getOwner() == null ? null : world.getServer().getPlayerManager().getPlayer(table.getOwner());
		if (player != null && player.isAlive()) {
			if (table.build().shouldNotifyDropped(Handover.give(player, bucket))) {
				Handover.tellDropped(player);
			}
			return;
		}
		BlockPos pos = table.getPos();
		ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, bucket);
	}
}
