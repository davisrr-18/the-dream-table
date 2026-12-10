package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.Nbts;
import com.davisr.thedreamtable.network.TableNoticePayload;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.block.entity.MaterialLedger;
import com.davisr.thedreamtable.farm.alert.FarmAlerts;
import com.davisr.thedreamtable.farm.schematic.BlockItems;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Takes apart a discarded, unfinished build a few blocks per tick, last step first, and hands the player back what it used.
 * Only steps the table placed itself are removed, and only while the same block is still there with the
 * direction, half and axis it was placed with ({@link BlockMatch#sameShape}). A block the player turned, replaced,
 * or built on, and everything that was already in place before the build, stays untouched.
 * Opening a door or powering a part doesn't count as a change, so those are still taken apart.
 * It works only while the player is online, since refunds go to them and their permission to break is checked.
 */
public final class FarmDismantler {
	private static final int BLOCKS_PER_TICK = 32;
	private static final int STEPS_PER_TICK = 512;

	private final UUID player;
	private final String farmId;
	private final long signature;
	private final FarmSite site;
	private final Map<Item, Item> swaps;
	private final BitSet placed;
	private final BitSet paid;
	private final BitSet faceCharged;
	/** Unique reservation for new jobs; zero keeps the reservation used by saves from before per-job keys. */
	private final long areaSpot;
	/** The table running the job, which holds its area claim and chunk. Differs from the site's table when a farm is taken down at another table. */
	private final BlockPos host;
	/** The design a Take Down runs on, saved with the job because its saved id is registered only while the farm's record exists. */
	private final @Nullable FarmTemplate layout;
	/** What a finished farm's record needs to come back with the same identity when the job leaves blocks standing; null for a discard. */
	private final @Nullable Identity identity;
	/** Steps whose blocks the player may not break, so they stay standing and the farm stays on record. */
	private final BitSet standing = new BitSet();
	private int next;
	private int removed;
	/** Whether the player was already told their inventory was full during this job. Not saved. */
	private boolean toldFull;
	/** The job waited for the player to come back online. Not saved. */
	private boolean playerAway;

	/**
	 * The owner-managed data of a finished farm, kept so its record can be restored if Take Down leaves part of it standing.
	 * {@code alerts} and {@code production} are the saved alert and production state, which releasing the record would
	 * otherwise drop with it.
	 */
	public record Identity(UUID instanceId, UUID owner, @Nullable String customName, @Nullable FarmMobs.Mob animal, @Nullable NbtCompound alerts, @Nullable NbtCompound production) {
		public Identity(UUID instanceId, UUID owner, @Nullable String customName) {
			this(instanceId, owner, customName, null, null, null);
		}

		public Identity(UUID instanceId, UUID owner, @Nullable String customName, @Nullable NbtCompound alerts) {
			this(instanceId, owner, customName, null, alerts, null);
		}

		public Identity(UUID instanceId, UUID owner, @Nullable String customName, @Nullable NbtCompound alerts, @Nullable NbtCompound production) {
			this(instanceId, owner, customName, null, alerts, production);
		}
	}

	public FarmDismantler(UUID player, String farmId, long signature, FarmSite site, Map<Item, Item> swaps, BitSet placed, BitSet paid, int buildIndex) {
		this(player, farmId, signature, site, swaps, placed, paid, new BitSet(), buildIndex);
	}

	public FarmDismantler(UUID player, String farmId, long signature, FarmSite site, Map<Item, Item> swaps, BitSet placed, BitSet paid,
			BitSet faceCharged, int buildIndex) {
		this(player, farmId, signature, site, swaps, placed, paid, faceCharged, buildIndex, areaSpot(site), site.table(), null, null);
	}

	/** Takes a finished farm down from {@code host}, with the design it was built with, refunding each paid step to the owner. */
	public FarmDismantler(UUID player, FarmTemplate layout, FarmSite site, Map<Item, Item> swaps, BitSet placed, BitSet paid,
			BlockPos host, Identity identity) {
		this(player, layout, site, swaps, placed, paid, new BitSet(), host, identity);
	}

	/** Takes a finished farm down from {@code host}, with the design it was built with, refunding each paid step to the owner. */
	public FarmDismantler(UUID player, FarmTemplate layout, FarmSite site, Map<Item, Item> swaps, BitSet placed, BitSet paid,
			BitSet faceCharged, BlockPos host, Identity identity) {
		this(player, layout.id(), layout.signature(), site, swaps, placed, paid, faceCharged, layout.steps().size(), areaSpot(site), host, layout, identity);
	}

	private FarmDismantler(UUID player, String farmId, long signature, FarmSite site, Map<Item, Item> swaps, BitSet placed, BitSet paid,
			BitSet faceCharged, int buildIndex, long areaSpot, BlockPos host, @Nullable FarmTemplate layout, @Nullable Identity identity) {
		this.identity = identity;
		this.player = player;
		this.farmId = farmId;
		this.signature = signature;
		this.site = site;
		this.swaps = swaps;
		this.placed = placed;
		this.paid = paid;
		this.faceCharged = faceCharged;
		this.areaSpot = areaSpot;
		this.host = host;
		this.layout = layout;
		this.next = buildIndex - 1;
	}

	@Nullable Identity identity() {
		return identity;
	}

	public UUID player() {
		return player;
	}

	/**
	 * What keeps a farm protected while Take Down removes it; null for a discard, which has no finished farm to guard.
	 * Built from the job, so it comes back after a restart without saving anything of its own.
	 */
	public FarmAreas.@Nullable Guard guard() {
		return identity == null || layout == null ? null : new FarmAreas.Guard(identity.instanceId(), identity.owner(), layout, site, swaps);
	}

	public FarmAreas.Key areaKey() {
		return FarmAreas.Key.dismantle(host, player, areaSpot);
	}

	private static long areaSpot(FarmSite site) {
		return (site.anchor() != null ? site.anchor() : site.table()).asLong();
	}

	/** Removes the next batch. Returns true once the job is over and can be forgotten. */
	public boolean tick(ServerWorld world) {
		FarmAreas.Guard guard = guard();
		if (guard != null) {
			// A claim saved by a world that was stopped mid-job comes back without its guard.
			FarmAreas.of(world).guard(areaKey(), guard);
		}
		FarmTemplate template = FarmTemplates.get(farmId);
		ServerPlayerEntity online = world.getServer().getPlayerManager().getPlayer(player);
		if (template == null || template.signature() != signature) {
			if (online != null) {
				TableNoticePayload.problem(online, Text.translatable("gui.the_dream_table.discard_changed"));
			}
			return true;
		}
		if (online == null || !online.isAlive()) {
			playerAway = true;
			return false;
		}
		if (playerAway) {
			playerAway = false;
			TableNoticePayload.info(online, Text.translatable("gui.the_dream_table.dismantle_continues"));
		}
		ChunkKeeper.keepTable(world, host);
		Batch batch = new Batch();
		next = Math.min(next, template.steps().size() - 1);
		try {
			for (int checked = 0; next >= 0 && checked < STEPS_PER_TICK && batch.removed < BLOCKS_PER_TICK; checked++) {
				if (!removeStep(world, online, template, next, batch)) {
					break;
				}
				next--;
			}
		} finally {
			// What was already taken out of the world reaches the player even if a later step fails.
			removed += batch.removed;
			if (batch.hand(world, online) && !toldFull) {
				toldFull = true;
				Handover.tellDropped(online);
			}
		}
		if (next >= 0) {
			return false;
		}
		if (removed > 0) {
			TableNoticePayload.info(online, Text.translatable("gui.the_dream_table.dismantled", removed));
			world.playSound(null, online.getBlockPos(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.8F, 0.8F);
		}
		if (!standing.isEmpty()) {
			online.sendMessage(Text.translatable(identity != null ? "gui.the_dream_table.dismantle_kept" : "gui.the_dream_table.dismantle_protected",
					standing.cardinality()), false);
		}
		return true;
	}

	/**
	 * Called once when the job is over, however it ended. A farm that still has blocks the job could not remove, or has
	 * not reached yet, goes back on record with its original identity and name, and only
	 * those steps as placed and paid, so it stays listed and protected instead of being orphaned.
	 */
	public void restoreRecord(ServerWorld world) {
		if (identity == null || layout == null) {
			return;
		}
		BitSet left = (BitSet) standing.clone();
		for (int index = placed.nextSetBit(0); index >= 0 && index <= next; index = placed.nextSetBit(index + 1)) {
			left.set(index);
		}
		if (left.isEmpty()) {
			return;
		}
		BitSet leftPaid = (BitSet) paid.clone();
		leftPaid.and(left);
		BitSet leftFaceCharged = (BitSet) faceCharged.clone();
		leftFaceCharged.and(left);
		FarmAreas areas = FarmAreas.of(world);
		areas.recordFinished(identity.owner(), layout, site, swaps, identity.instanceId(), identity.customName(), identity.animal(), left, leftPaid, leftFaceCharged);
		if (identity.alerts() != null) {
			areas.restoreAlerts(identity.instanceId(), FarmAlerts.read(identity.alerts()));
		}
		if (identity.production() != null) {
			areas.restoreProduction(identity.instanceId(), FarmProduction.read(identity.production()));
		}
	}

	/**
	 * Whether the player may break the blocks a Take Down would remove. Parts in unloaded chunks can't be asked and
	 * are left to the job, which tells the player about anything it still finds protected.
	 */
	public static boolean mayTakeDown(ServerWorld world, PlayerEntity player, FarmTemplate template, FarmSite site, Map<Item, Item> swaps, BitSet placed) {
		if (!player.getAbilities().allowModifyWorld) {
			return false;
		}
		for (int index = placed.nextSetBit(0); index >= 0 && index < template.steps().size(); index = placed.nextSetBit(index + 1)) {
			FarmStep step = template.steps().get(index);
			BlockPos pos = site.target(template, step);
			if (step.isEntity() || step.state() == null || !world.isChunkLoaded(pos)) {
				continue;
			}
			BlockState current = world.getBlockState(pos);
			if (BlockMatch.stillFarm(current, expected(step, swaps, site)) && !BuildPermission.canBreak(world, player, pos, current)) {
				return false;
			}
		}
		return true;
	}

	private static BlockState expected(FarmStep step, Map<Item, Item> swaps, FarmSite site) {
		return site.orient(MaterialSwaps.apply(step.state(), swaps));
	}

	/** Returns false when the step's chunk isn't loaded, so the job waits there instead of skipping it. */
	private boolean removeStep(ServerWorld world, PlayerEntity player, FarmTemplate template, int index, Batch batch) {
		FarmStep step = template.steps().get(index);
		if (!placed.get(index)) {
			return true;
		}
		if (step.isEntity()) {
			// A mob riding in a cart is left alone; only carts the table placed on their own come down.
			return step.minecart() || removeCart(world, player, template, index, batch);
		}
		if (step.state() == null) {
			return true;
		}
		BlockPos pos = site.target(template, step);
		ChunkKeeper.keepSpot(world, pos);
		if (!world.isChunkLoaded(pos)) {
			return false;
		}
		BlockState current = world.getBlockState(pos);
		BlockState expected = expected(step, swaps, site);
		if (!BlockMatch.stillFarm(current, expected)) {
			return true;
		}
		// Remove both halves of a bed, door, or two-tall plant in the same batch before settle() sends neighbor updates.
		int partner = findPartner(template, site, placed, index, pos, expected);
		if (partner >= 0) {
			FarmStep partnerStep = template.steps().get(partner);
			BlockPos partnerPos = site.target(template, partnerStep);
			ChunkKeeper.keepSpot(world, partnerPos);
			if (!world.isChunkLoaded(partnerPos)) {
				return false;
			}
			BlockState partnerExpected = expected(partnerStep, swaps, site);
			BlockState partnerCurrent = world.getBlockState(partnerPos);
			if (BlockMatch.stillFarm(partnerCurrent, partnerExpected)) {
				if (!BuildPermission.canBreak(world, player, pos, current)
						|| !BuildPermission.canBreak(world, player, partnerPos, partnerCurrent)) {
					standing.set(index);
					standing.set(partner);
					return true;
				}
				breakBlock(world, step, index, pos, expected, current, batch);
				breakBlock(world, partnerStep, partner, partnerPos, partnerExpected, partnerCurrent, batch);
				// Removed ahead of its turn: a record restored mid-job must not list it as standing.
				placed.clear(partner);
				return true;
			}
		}
		if (!BuildPermission.canBreak(world, player, pos, current)) {
			standing.set(index);
			return true;
		}
		breakBlock(world, step, index, pos, expected, current, batch);
		return true;
	}

	static int findPartner(FarmTemplate template, FarmSite site, BitSet placed, int index, BlockPos pos, BlockState expected) {
		int bed = findBedPartner(template, site, placed, index, pos, expected);
		if (bed >= 0) {
			return bed;
		}
		if (!expected.contains(Properties.DOUBLE_BLOCK_HALF)) {
			return -1;
		}
		Direction towardsOther = expected.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER
				? Direction.UP
				: Direction.DOWN;
		return findPlacedStepAt(template, site, placed, index, pos.offset(towardsOther));
	}

	static int findBedPartner(FarmTemplate template, FarmSite site, BitSet placed, int index, BlockPos pos, BlockState expected) {
		if (!(expected.getBlock() instanceof BedBlock)
				|| !expected.contains(BedBlock.FACING)
				|| !expected.contains(BedBlock.PART)) {
			return -1;
		}
		Direction towardsOther = expected.get(BedBlock.PART) == BedPart.FOOT
				? expected.get(BedBlock.FACING)
				: expected.get(BedBlock.FACING).getOpposite();
		return findPlacedStepAt(template, site, placed, index, pos.offset(towardsOther));
	}

	private static int findPlacedStepAt(FarmTemplate template, FarmSite site, BitSet placed, int index, BlockPos otherPos) {
		List<FarmStep> steps = template.steps();
		for (int i = 0; i < steps.size(); i++) {
			if (i == index || !placed.get(i)) {
				continue;
			}
			FarmStep candidate = steps.get(i);
			if (candidate.isEntity() || candidate.state() == null) {
				continue;
			}
			if (site.target(template, candidate).equals(otherPos)) {
				return i;
			}
		}
		return -1;
	}

	private void breakBlock(ServerWorld world, FarmStep step, int index, BlockPos pos,
			BlockState expected, BlockState current, Batch batch) {
		if (!current.getFluidState().isEmpty()) {
			batch.liquids.add(pos);
		}
		// Contents are copied and the inventory emptied before the block goes, and the batch hands them over even if this step fails,
		// so a retry finds the inventory already empty. The refund and the count are recorded exactly when the block is gone:
		// a step that throws while the block still stands is retried whole, one that throws after removing it is not repeated.
		takeContents(world, pos, batch.contents);
		batch.cleared.add(pos);
		boolean gone = false;
		try {
			world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
			gone = true;
		} finally {
			if (gone || !BlockMatch.stillFarm(world.getBlockState(pos), expected)) {
				boolean first = batch.removed == 0;
				batch.removed++;
				// Water, and lava or powder snow placed since they too hand back their empty bucket, refund nothing; see FarmSpawns.recordsAsPaid.
				if (FarmSpawns.refundsOnTakeDown(step.item(), paid.get(index))) {
					batch.refunds.computeIfAbsent(refundTo(), ignored -> new LinkedHashMap<>())
							.merge(swaps.getOrDefault(step.item(), step.item()), refundUnits(step, current, faceCharged.get(index)), Integer::sum);
				}
				if (first) {
					world.spawnParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.25, 0.25, 0.25, 0.01);
				}
			}
		}
	}

	/**
	 * Removes one minecart for this step: of its type, the nearest to its spot inside the farm, since carts on rails move.
	 * Other entities stay. Returns false while part of the farm isn't loaded.
	 */
	private boolean removeCart(ServerWorld world, PlayerEntity player, FarmTemplate template, int index, Batch batch) {
		FarmStep step = template.steps().get(index);
		Box area = site.footprint(template);
		for (int x = (int) area.minX >> 4; x <= ((int) area.maxX - 1) >> 4; x++) {
			for (int z = (int) area.minZ >> 4; z <= ((int) area.maxZ - 1) >> 4; z++) {
				BlockPos spot = new BlockPos(x << 4, (int) area.minY, z << 4);
				ChunkKeeper.keepSpot(world, spot);
				// Entities load after the blocks: without both, a cart still on its way would count as gone.
				if (!world.isChunkLoaded(spot) || !world.isChunkLoaded(ChunkPos.toLong(x, z))) {
					return false;
				}
			}
		}
		Vec3d from = site.target(template, step).toCenterPos();
		List<Entity> carts = new ArrayList<>(world.getEntitiesByType(step.entity(), area.expand(0.5),
				entity -> entity.isAlive() && entity instanceof AbstractMinecartEntity));
		Entity cart = carts.stream().min(Comparator.comparingDouble(entity -> entity.squaredDistanceTo(from))).orElse(null);
		if (cart == null) {
			return true;
		}
		BlockPos at = cart.getBlockPos();
		if (!BuildPermission.canBreak(world, player, at, world.getBlockState(at))) {
			standing.set(index);
			return true;
		}
		// Emptied before it goes: a discarded storage cart would otherwise scatter its items on the ground.
		if (cart instanceof Inventory inventory) {
			takeContents(inventory, batch.contents);
		}
		cart.discard();
		batch.removed++;
		if (FarmSpawns.refundsOnTakeDown(step.item(), paid.get(index))) {
			batch.refunds.computeIfAbsent(refundTo(), ignored -> new LinkedHashMap<>()).merge(step.item(), 1, Integer::sum);
		}
		return true;
	}

	static int refundUnits(FarmStep step, BlockState current) {
		return refundUnits(step, current, true);
	}

	static int refundUnits(FarmStep step, BlockState current, boolean faceCharged) {
		int units = Math.min(step.units(), BlockItems.units(current));
		if (!faceCharged && step.state() != null && BlockItems.isFaceBlock(step.state())) {
			return Math.min(1, units);
		}
		return units;
	}

	/** Who gets the refund of a step: the owner of a finished farm, else the player discarding it. */
	private UUID refundTo() {
		return identity != null ? identity.owner() : player;
	}

	/** What one tick removed, handed to the player together at the end of the tick. */
	private static final class Batch {
		private final Map<UUID, Map<Item, Integer>> refunds = new LinkedHashMap<>();
		private final List<ItemStack> contents = new ArrayList<>();
		private final List<BlockPos> liquids = new ArrayList<>();
		private final List<BlockPos> cleared = new ArrayList<>();
		private int removed;

		/** Returns true when the job player's inventory was full and something was dropped at their feet. */
		private boolean hand(ServerWorld world, ServerPlayerEntity player) {
			drain(world, liquids);
			settle(world, cleared);
			boolean dropped = false;
			for (Map.Entry<UUID, Map<Item, Integer>> owed : refunds.entrySet()) {
				dropped |= refund(world, player, owed.getKey(), owed.getValue());
			}
			for (ItemStack stack : contents) {
				dropped |= Handover.give(player, stack);
			}
			return dropped;
		}
	}

	/** Ticks between the "refund received" lines the owner gets while a Take Down keeps refunding them from another player's session. */
	private static final long TELL_EVERY_TICKS = 200;
	private static final Map<UUID, Long> LAST_TOLD = new HashMap<>();

	/** True at most once per {@link #TELL_EVERY_TICKS} for a player, so a long Take Down doesn't flood their chat. */
	private static boolean mayTell(ServerPlayerEntity player, long now) {
		if (LAST_TOLD.size() > 256) {
			LAST_TOLD.values().removeIf(last -> now - last >= TELL_EVERY_TICKS);
		}
		Long last = LAST_TOLD.get(player.getUuid());
		if (last != null && now >= last && now - last < TELL_EVERY_TICKS) {
			return false;
		}
		LAST_TOLD.put(player.getUuid(), now);
		return true;
	}

	/**
	 * Hands the owner their refund: the job player directly, and an owner who is online right away. An owner who is away
	 * is owed it ({@link PendingRefunds}). If that cannot be kept, the job player gets it.
	 * Returns true when the job player's inventory was full.
	 */
	private static boolean refund(ServerWorld world, ServerPlayerEntity jobPlayer, UUID owner, Map<Item, Integer> items) {
		boolean dropped = false;
		ServerPlayerEntity target = owner.equals(jobPlayer.getUuid()) ? jobPlayer : world.getServer().getPlayerManager().getPlayer(owner);
		if (target != null && target.isAlive()) {
			boolean full = false;
			for (Map.Entry<Item, Integer> item : items.entrySet()) {
				full |= Handover.giveAll(target, item.getKey(), item.getValue());
			}
			if (target == jobPlayer) {
				return full;
			}
			if (mayTell(target, world.getTime())) {
				target.sendMessage(Text.translatable("gui.the_dream_table.refund_paid"), false);
				if (full) {
					Handover.tellDropped(target);
				}
			}
			return false;
		}
		PendingRefunds pending = PendingRefunds.of(world.getServer());
		for (Map.Entry<Item, Integer> item : items.entrySet()) {
			if (!pending.add(owner, item.getKey(), item.getValue())) {
				dropped |= Handover.giveAll(jobPlayer, item.getKey(), item.getValue());
			}
		}
		return dropped;
	}

	/**
	 * Removal itself skips neighbor updates, so whatever leaned on a removed block, like cane or bamboo that grew,
	 * crops planted on farmland, torches, redstone or an extended piston's head, would float. Once a batch is out,
	 * its neighbors are told, and what lost its support drops as items, as it would when mined by hand.
	 */
	static void settle(ServerWorld world, List<BlockPos> cleared) {
		BlockState air = Blocks.AIR.getDefaultState();
		for (BlockPos pos : cleared) {
			air.updateNeighbors(world, pos, Block.NOTIFY_ALL);
			world.updateNeighbors(pos, Blocks.AIR);
		}
	}

	/**
	 * Removal skips neighbor updates, so liquid that already flowed out of a removed source would stay frozen.
	 * Only the liquid touching those spots gets a tick; it then drains on its own, like picking up a source with a bucket.
	 */
	static void drain(ServerWorld world, List<BlockPos> liquids) {
		for (BlockPos pos : liquids) {
			for (Direction side : Direction.values()) {
				BlockPos next = pos.offset(side);
				FluidState fluid = world.getFluidState(next);
				if (!fluid.isEmpty()) {
					world.scheduleFluidTick(next, fluid.getFluid(), fluid.getFluid().getTickRate(world));
				}
			}
		}
	}

	/** Empties a chest, hopper or similar first, so its items go to the player instead of spilling. */
	private static void takeContents(ServerWorld world, BlockPos pos, List<ItemStack> contents) {
		if (world.getBlockEntity(pos) instanceof Inventory inventory) {
			takeContents(inventory, contents);
		}
	}

	private static void takeContents(Inventory inventory, List<ItemStack> contents) {
		// Copied in full before anything is emptied, so a failure while reading leaves both sides as they were.
		List<ItemStack> taken = new ArrayList<>();
		for (int slot = 0; slot < inventory.size(); slot++) {
			ItemStack stack = inventory.getStack(slot);
			if (!stack.isEmpty()) {
				taken.add(stack.copy());
			}
		}
		contents.addAll(taken);
		inventory.clear();
	}

	public void write(NbtCompound nbt) {
		Nbts.putUuid(nbt, "Player", player);
		nbt.putString("Farm", farmId);
		nbt.putLong("FarmSignature", signature);
		NbtCompound where = new NbtCompound();
		site.write(where);
		nbt.put("Site", where);
		MaterialLedger.writeSwaps(nbt, swaps);
		nbt.putLongArray("PlacedSteps", placed.toLongArray());
		nbt.putLongArray("PaidSteps", paid.toLongArray());
		if (!faceCharged.isEmpty()) {
			nbt.putLongArray("FaceChargedSteps", faceCharged.toLongArray());
		}
		nbt.putInt("Next", next);
		nbt.putInt("Removed", removed);
		nbt.putLong("AreaSpot", areaSpot);
		nbt.putLong("Host", host.asLong());
		if (layout != null) {
			nbt.put("Layout", TemplateCodec.encode(layout, true));
		}
		nbt.putLongArray("Standing", standing.toLongArray());
		if (identity != null) {
			Nbts.putUuid(nbt, "Instance", identity.instanceId());
			Nbts.putUuid(nbt, "Owner", identity.owner());
			if (identity.customName() != null) {
				nbt.putString("CustomName", identity.customName());
			}
			if (identity.animal() != null) {
				nbt.putString("Animal", FarmMobs.animalKey(identity.animal()));
			}
			if (identity.alerts() != null) {
				nbt.put("Alerts", identity.alerts().copy());
			}
			if (identity.production() != null) {
				nbt.put("Production", identity.production().copy());
			}
		}
	}

	/** A saved job, or null when it is unreadable; a job that can't be read doesn't take the table's other data with it, and its table keeps the saved data unchanged. */
	public static @Nullable FarmDismantler read(NbtCompound nbt) {
		try {
			return readJob(nbt);
		} catch (RuntimeException corrupt) {
			TheDreamTableMod.LOGGER.error("Unreadable Take Down job; its saved data is kept unchanged", corrupt);
			return null;
		}
	}

	/** The area claim a saved job holds, read without its layout, so the claim of a job that can't be read is still freed. Null when even that is unreadable. */
	public static FarmAreas.@Nullable Key claimOf(NbtCompound nbt) {
		try {
			if (!Nbts.containsUuid(nbt, "Player")) {
				return null;
			}
			long areaSpot = Nbts.hasLong(nbt, "AreaSpot") ? Nbts.getLong(nbt, "AreaSpot") : 0L;
			BlockPos host = Nbts.hasLong(nbt, "Host") ? BlockPos.fromLong(Nbts.getLong(nbt, "Host")) : FarmSite.read(Nbts.getCompound(nbt, "Site")).table();
			return FarmAreas.Key.dismantle(host, Nbts.getUuid(nbt, "Player"), areaSpot);
		} catch (RuntimeException unreadable) {
			return null;
		}
	}

	private static @Nullable FarmDismantler readJob(NbtCompound nbt) {
		if (!Nbts.containsUuid(nbt, "Player")) {
			return null;
		}
		long areaSpot = Nbts.hasLong(nbt, "AreaSpot") ? Nbts.getLong(nbt, "AreaSpot") : 0L;
		String farmId = Nbts.getString(nbt, "Farm");
		FarmSite site = FarmSite.read(Nbts.getCompound(nbt, "Site"));
		FarmTemplate layout = null;
		if (Nbts.hasCompound(nbt, "Layout")) {
			layout = TemplateCodec.decode(farmId, Nbts.getCompound(nbt, "Layout"));
			FarmTemplates.keepSaved(layout);
		}
		BlockPos host = Nbts.hasLong(nbt, "Host") ? BlockPos.fromLong(Nbts.getLong(nbt, "Host")) : site.table();
		Identity identity = null;
		if (Nbts.containsUuid(nbt, "Instance") && Nbts.containsUuid(nbt, "Owner")) {
			String name = Nbts.hasString(nbt, "CustomName") ? Nbts.getString(nbt, "CustomName") : null;
			FarmMobs.Mob animal = Nbts.hasString(nbt, "Animal") ? FarmMobs.animalOf(Nbts.getString(nbt, "Animal")) : null;
			identity = new Identity(Nbts.getUuid(nbt, "Instance"), Nbts.getUuid(nbt, "Owner"), name, animal,
					Nbts.hasCompound(nbt, "Alerts") ? Nbts.getCompound(nbt, "Alerts") : null,
					Nbts.hasCompound(nbt, "Production") ? Nbts.getCompound(nbt, "Production") : null);
		}
		// Collaborator, invite and payer data saved by earlier versions is not read and is dropped on the next save.
		FarmDismantler job = new FarmDismantler(Nbts.getUuid(nbt, "Player"), farmId, Nbts.getLong(nbt, "FarmSignature"), site, MaterialLedger.readSwaps(nbt),
				BitSet.valueOf(Nbts.longs(nbt, "PlacedSteps")), BitSet.valueOf(Nbts.longs(nbt, "PaidSteps")),
				BitSet.valueOf(Nbts.longs(nbt, "FaceChargedSteps")), Nbts.getInt(nbt, "Next") + 1, areaSpot, host, layout, identity);
		job.removed = Nbts.getInt(nbt, "Removed");
		job.standing.or(BitSet.valueOf(Nbts.longs(nbt, "Standing")));
		return job;
	}
}
