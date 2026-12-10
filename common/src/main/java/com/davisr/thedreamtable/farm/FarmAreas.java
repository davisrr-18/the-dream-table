package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.Nbts;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.block.entity.MaterialLedger;
import com.davisr.thedreamtable.farm.alert.FarmAlerts;
import com.davisr.thedreamtable.farm.alert.FarmAlertType;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.world.PersistentStateType;
*///?}
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * The areas of every farm in a world, across all tables: farms being built, farms being taken apart, and finished farms.
 * A new farm can't overlap any of them, and a build never clears blocks inside another one.
 * Build and take-apart areas go away with their table. A finished farm stands on its own, so its area stays even
 * without the table, until less than half of its blocks are left, which is checked when a new farm asks to overlap it.
 */
public final class FarmAreas extends PersistentState {
	static final String STATE_KEY = "the_dream_table_farm_areas";
	//? if <1.21 {
	//?} elif 1.21.1 {
	private static final Type<FarmAreas> TYPE = new Type<>(FarmAreas::new, FarmAreas::read, null);
	//?} else {
	/*static final PersistentStateType<FarmAreas> TYPE = SavedState.type(STATE_KEY, FarmAreas::new, nbt -> read(nbt, null), state -> state.writeNbt(new NbtCompound(), null));
	*///?}
	private final Map<Key, Area> areas = new LinkedHashMap<>();
	private final Map<UUID, RepairLease> repairLeases = new LinkedHashMap<>();
	private final Map<UUID, FarmAlerts> alerts = new LinkedHashMap<>();
	private final Map<UUID, FarmProduction> production = new LinkedHashMap<>();
	/** Where each finished farm's record is, found without scanning the areas. Rebuilt on demand after the set of records changes. */
	private @Nullable Map<UUID, Key> byInstance;
	/** The saved form of each design, since a finished farm's design never changes and encoding it is the costly part of a save. */
	private static final IdentityCache<FarmTemplate, NbtCompound> ENCODED_LAYOUTS = new IdentityCache<>();
	/**
	 * Records that could not be read, kept as they were saved and written back unchanged, so a farm is not
	 * lost for good to a bug or a missing mod: a later version that can read them gets them back.
	 */
	private final List<NbtCompound> unreadable = new ArrayList<>();

	public enum Kind {
		BUILD, DISMANTLE, FINISHED
	}

	/** What a new farm would run into. */
	public enum Conflict {
		NONE, ACTIVE, FINISHED
	}

	/** One player's farm at one table. Finished farms are also told apart by where they stand, since one table can leave many. */
	public record Key(long table, UUID player, Kind kind, long spot) {
		public static Key build(BlockPos table, UUID player) {
			return new Key(table.asLong(), player, Kind.BUILD, 0L);
		}

		public static Key dismantle(BlockPos table, UUID player, long spot) {
			return new Key(table.asLong(), player, Kind.DISMANTLE, spot);
		}

		static Key finished(UUID player, FarmSite site) {
			BlockPos origin = site.anchor() != null ? site.anchor() : site.table();
			//? if <1.21.11 {
			return new Key(site.table().asLong(), player, Kind.FINISHED, origin.asLong() * 4 + site.facing().getHorizontal());
			//?} else {
			/*return new Key(site.table().asLong(), player, Kind.FINISHED, origin.asLong() * 4 + site.facing().getHorizontalQuarterTurns());
			*///?}
		}
	}

	/**
	 * A finished farm remembers what it built: the farm, the exact design ({@code layout}, kept under a saved id so it
	 * outlives updates that change or remove the farm), the spot, swaps, and when it was finished. The layout is null
	 * only for farms finished by an older version whose design has changed since. {@code placed} and {@code paid} are the
	 * steps the table placed itself and the ones that used delivered items, so Take Down removes and refunds only those;
	 * records saved before they existed have every step set.
	 */
	private record Built(UUID instanceId, String farmId, long signature, FarmSite site, Map<Item, Item> swaps,
			@Nullable String customName, @Nullable FarmMobs.Mob animal, long finishedAt, @Nullable FarmTemplate layout, BitSet placed, BitSet paid,
			BitSet faceCharged) {
	}

	/**
	 * A player's finished farm, for the My Farms list. {@code id} tells it apart from their other farms in this world;
	 * the rest is what repairing or taking it down needs.
	 */
	public record Finished(String id, Key key, UUID instanceId, UUID ownerUuid, String farmId, long signature, FarmSite site, Map<Item, Item> swaps,
			@Nullable String customName, @Nullable FarmMobs.Mob animal, BlockPos where, Box box, long finishedAt, @Nullable FarmTemplate layout, FarmOperation operation,
			@Nullable RepairLease repairLease, BitSet placed, BitSet paid, BitSet faceCharged) {
	}

	/**
	 * {@code guard} is only set on a Take Down's claim: it keeps "Protect My Farms" guarding the farm while its job runs. It is
	 * not saved; the job puts it back after a restart ({@link #guard}).
	 */
	private record Area(Box box, @Nullable Built built, @Nullable Guard guard) {
		Area(Box box, @Nullable Built built) {
			this(box, built, null);
		}
	}

	public static FarmAreas of(ServerWorld world) {
		//? if <1.21 {
		/*return world.getPersistentStateManager().getOrCreate(nbt -> read(nbt, null), FarmAreas::new, STATE_KEY);
		*///?} elif 1.21.1 {
		return world.getPersistentStateManager().getOrCreate(TYPE, STATE_KEY);
		//?} else {
		/*return world.getPersistentStateManager().getOrCreate(TYPE);
		*///?}
	}

	public void claim(Key key, Box box) {
		claim(key, box, null);
	}

	/** Claims a box, with the guard that keeps a farm being taken down protected. */
	public void claim(Key key, Box box, @Nullable Guard guard) {
		Area area = new Area(box, null, guard);
		Area previous = areas.put(key, area);
		if (!area.equals(previous)) {
			if (previous != null && previous.built() != null) {
				byInstance = null;
			}
			markDirty();
		}
	}

	/**
	 * Puts back the guard of a running Take Down whose claim was saved without it, as after a restart. Does nothing when the
	 * claim is gone or already guards. Not saved, so the claim is not marked dirty.
	 */
	public void guard(Key key, Guard guard) {
		Area area = areas.get(key);
		if (area != null && area.built() == null && area.guard() == null) {
			areas.put(key, new Area(area.box(), null, guard));
		}
	}

	/** Keeps a finished farm's area after its build key is released. Recording the same farm twice changes nothing. */
	public void recordFinished(UUID player, FarmTemplate template, FarmSite site, Map<Item, Item> swaps) {
		recordFinished(player, template, site, swaps, UUID.randomUUID(), null);
	}

	/** Records a farm whose placed and paid steps are unknown: every step counts as both. */
	public void recordFinished(UUID player, FarmTemplate template, FarmSite site, Map<Item, Item> swaps, UUID instanceId,
			@Nullable String customName) {
		recordFinished(player, template, site, swaps, instanceId, customName, every(template), every(template));
	}

	/** Records a finished farm with the steps the table placed and the ones it was paid for. Recording the same farm twice changes nothing. */
	public void recordFinished(UUID player, FarmTemplate template, FarmSite site, Map<Item, Item> swaps, UUID instanceId,
			@Nullable String customName, BitSet placed, BitSet paid) {
		recordFinished(player, template, site, swaps, instanceId, customName, placed, paid, new BitSet());
	}

	/** Records a finished farm with the steps the table placed, paid for, and charged per face. Recording the same farm twice changes nothing. */
	public void recordFinished(UUID player, FarmTemplate template, FarmSite site, Map<Item, Item> swaps, UUID instanceId,
			@Nullable String customName, BitSet placed, BitSet paid, BitSet faceCharged) {
		recordFinished(player, template, site, swaps, instanceId, customName, null, placed, paid, faceCharged);
	}

	/** Records a finished farm with its optional Animal Farm kind. Recording the same farm twice changes nothing. */
	public void recordFinished(UUID player, FarmTemplate template, FarmSite site, Map<Item, Item> swaps, UUID instanceId,
			@Nullable String customName, @Nullable FarmMobs.Mob animal, BitSet placed, BitSet paid, BitSet faceCharged) {
		Key key = Key.finished(player, site);
		if (!areas.containsKey(key)) {
			String farmId = FarmTemplates.baseId(template.id());
			String layoutId = FarmTemplates.isSaved(template.id()) ? template.id() : FarmTemplates.newSavedId(farmId, template.signature());
			FarmTemplate layout = saved(layoutId, template);
			FarmMobs.Mob validAnimal = FarmMobs.isAnimalChoice(farmId, animal) ? animal : null;
			areas.put(key, new Area(site.footprint(template), new Built(instanceId, farmId, template.signature(), site, Map.copyOf(swaps),
					customName, validAnimal, System.currentTimeMillis(), layout, (BitSet) placed.clone(), (BitSet) paid.clone(), (BitSet) faceCharged.clone())));
			byInstance = null;
			markDirty();
		}
	}

	/** Sets the chosen animal of a finished Animal Farm; returns false if the farm is missing, not an Animal Farm, or the mob is invalid. */
	public boolean setAnimal(UUID instanceId, @Nullable FarmMobs.Mob animal) {
		Key key = keyOf(instanceId);
		if (key == null) {
			return false;
		}
		Area area = areas.get(key);
		Built built = area.built();
		if (animal != null && !FarmMobs.isAnimalChoice(built.farmId(), animal)) {
			return false;
		}
		if (animal == null && !FarmMobs.isAnimalChoice(built.farmId(), FarmMobs.Mob.COW)) {
			return false;
		}
		updateBuilt(instanceId, current -> new Built(current.instanceId(), current.farmId(), current.signature(), current.site(), current.swaps(),
				current.customName(), animal, current.finishedAt(), current.layout(), current.placed(), current.paid(), current.faceCharged()));
		return true;
	}

	/** How many saved records could not be read and are being kept as they were. */
	public int unreadableCount() {
		return unreadable.size();
	}

	/**
	 * What this world holds, for {@code /dreamtable status}. Repairs are counted by their lease, and a running Repair also
	 * holds a build claim, so {@code builds} includes them.
	 */
	public record Stats(int finished, int builds, int repairs, int takeDowns, int areas, int unreadable) {
		public Stats plus(Stats other) {
			return new Stats(finished + other.finished, builds + other.builds, repairs + other.repairs, takeDowns + other.takeDowns,
					areas + other.areas, unreadable + other.unreadable);
		}
	}

	public Stats stats() {
		int finished = 0;
		int builds = 0;
		int takeDowns = 0;
		for (Map.Entry<Key, Area> entry : areas.entrySet()) {
			if (entry.getValue().built() != null) {
				finished++;
			} else if (entry.getKey().kind() == Kind.BUILD) {
				builds++;
			} else if (entry.getKey().kind() == Kind.DISMANTLE) {
				takeDowns++;
			}
		}
		return new Stats(finished, builds, repairLeases.size(), takeDowns, areas.size(), unreadable.size());
	}

	/** Whether the player has a finished record at this site, in any state. */
	public boolean recordedAt(UUID player, FarmSite site) {
		return areas.containsKey(Key.finished(player, site));
	}

	public java.util.Optional<Finished> finished(UUID instanceId) {
		Key key = keyOf(instanceId);
		return key == null ? java.util.Optional.empty() : java.util.Optional.of(view(key, areas.get(key)));
	}

	/** Whether a finished farm with this identity is on record. */
	public boolean hasFinished(UUID instanceId) {
		return keyOf(instanceId) != null;
	}

	/**
	 * The record key of a finished farm, from an index built on first use. The index is checked against the record before
	 * it is trusted and rebuilt when it is out of date, so a change to the areas can never make it answer wrongly.
	 */
	private @Nullable Key keyOf(UUID instanceId) {
		for (int attempt = 0; attempt < 2; attempt++) {
			if (byInstance == null) {
				Map<UUID, Key> index = new java.util.HashMap<>();
				for (Map.Entry<Key, Area> entry : areas.entrySet()) {
					if (entry.getValue().built() != null) {
						index.put(entry.getValue().built().instanceId(), entry.getKey());
					}
				}
				byInstance = index;
			}
			Key key = byInstance.get(instanceId);
			if (key == null) {
				return null;
			}
			Area area = areas.get(key);
			if (area != null && area.built() != null && area.built().instanceId().equals(instanceId)) {
				return key;
			}
			byInstance = null;
		}
		return null;
	}

	/** Persisted alert state belongs to the immutable finished-farm identity, not a table position. */
	public java.util.Optional<FarmAlerts> alerts(UUID instanceId) {
		return hasFinished(instanceId) ? java.util.Optional.of(alerts.computeIfAbsent(instanceId, key -> new FarmAlerts())) : java.util.Optional.empty();
	}

	/** Puts back the alert state of a record that was released and restored, so a partial Take Down doesn't erase it. */
	public void restoreAlerts(UUID instanceId, FarmAlerts restored) {
		if (hasFinished(instanceId)) {
			alerts.put(instanceId, restored);
			markDirty();
		}
	}

	/** Records a fresh loaded-world observation and marks the per-world state only when it changed. */
	public FarmAlerts.Transition observeAlert(UUID instanceId, FarmAlertType type, int quantity, long time) {
		FarmAlerts farmAlerts = alerts(instanceId).orElse(null);
		if (farmAlerts == null) {
			return FarmAlerts.Transition.UNCHANGED;
		}
		FarmAlerts.Transition transition = farmAlerts.observe(type, quantity, time);
		if (transition == FarmAlerts.Transition.NEW || transition == FarmAlerts.Transition.UPDATED || transition == FarmAlerts.Transition.RESOLVED) {
			markDirty();
		}
		return transition;
	}

	/** Production belongs to the finished-farm identity like alerts, so it survives Repair and is dropped by Take Down. */
	public java.util.Optional<FarmProduction> production(UUID instanceId) {
		return java.util.Optional.ofNullable(production.get(instanceId));
	}

	/** Samples a loaded farm's storage; the world is marked for saving only when the saved totals changed. */
	public void sampleProduction(UUID instanceId, Map<String, Integer> snapshot, long now) {
		if (hasFinished(instanceId) && production.computeIfAbsent(instanceId, key -> new FarmProduction()).sample(snapshot, now)) {
			markDirty();
		}
	}

	/** Brings back the production a partial Take Down kept, like {@link #restoreAlerts}. */
	public void restoreProduction(UUID instanceId, FarmProduction restored) {
		if (hasFinished(instanceId)) {
			production.put(instanceId, restored);
			markDirty();
		}
	}

	/** A farm that could not be read starts over from a new baseline when it comes back. */
	public void productionGap(UUID instanceId) {
		FarmProduction farmProduction = production.get(instanceId);
		if (farmProduction != null) {
			farmProduction.gap();
		}
	}

	/** Resolves repair problems when the same repair resumes or completes, retaining their history. */
	public void resolveRepairAlerts(UUID instanceId, long time) {
		observeAlert(instanceId, FarmAlertType.REPAIR_BLOCKED, 0, time);
		observeAlert(instanceId, FarmAlertType.REPAIR_FAILED, 0, time);
	}

	/** Atomically changes a READY farm to REPAIRING and returns the persisted lease. */
	public java.util.Optional<RepairLease> beginRepair(UUID instanceId, UUID actorUuid, BlockPos tablePos, UUID operationId) {
		if (repairLeases.containsKey(instanceId) || !hasFinished(instanceId)) {
			return java.util.Optional.empty();
		}
		RepairLease lease = new RepairLease(operationId, actorUuid, tablePos);
		repairLeases.put(instanceId, lease);
		markDirty();
		return java.util.Optional.of(lease);
	}

	public boolean completeRepair(UUID instanceId, UUID operationId) {
		return endRepair(instanceId, operationId);
	}

	public boolean completeRepair(UUID instanceId, UUID operationId, BitSet placed, BitSet paid) {
		return completeRepair(instanceId, operationId, placed, paid, new BitSet());
	}

	/**
	 * Ends the repair and adds what it placed to the farm's own record. A step the repair placed again takes that
	 * placement's payment and face-charge marker, so a free replacement of a paid block doesn't refund and old steps stay capped.
	 */
	public boolean completeRepair(UUID instanceId, UUID operationId, BitSet placed, BitSet paid, BitSet faceCharged) {
		if (!endRepair(instanceId, operationId)) {
			return false;
		}
		mergePlacement(instanceId, placed, paid, faceCharged);
		return true;
	}

	public void mergePlacement(UUID instanceId, BitSet placed, BitSet paid) {
		mergePlacement(instanceId, placed, paid, new BitSet());
	}

	/**
	 * Adds what a repair placed to the farm's record, whether or not its lease is still held: the blocks stand either way.
	 * Does nothing when the farm has no record any more.
	 */
	public void mergePlacement(UUID instanceId, BitSet placed, BitSet paid, BitSet faceCharged) {
		updateBuilt(instanceId, built -> {
			BitSet allPlaced = (BitSet) built.placed().clone();
			allPlaced.or(placed);
			BitSet allPaid = (BitSet) built.paid().clone();
			BitSet allFaceCharged = (BitSet) built.faceCharged().clone();
			for (int step = placed.nextSetBit(0); step >= 0; step = placed.nextSetBit(step + 1)) {
				allPaid.set(step, paid.get(step));
				allFaceCharged.set(step, faceCharged.get(step));
			}
			return new Built(built.instanceId(), built.farmId(), built.signature(), built.site(), built.swaps(), built.customName(),
					built.animal(), built.finishedAt(), built.layout(), allPlaced, allPaid, allFaceCharged);
		});
	}

	/** Every step of the design set, the record of a farm whose placed and paid steps were never saved. */
	private static BitSet every(@Nullable FarmTemplate template) {
		BitSet all = new BitSet();
		if (template != null) {
			all.set(0, template.steps().size());
		}
		return all;
	}

	public boolean failRepair(UUID instanceId, UUID operationId) {
		return endRepair(instanceId, operationId);
	}

	private boolean endRepair(UUID instanceId, UUID operationId) {
		RepairLease lease = repairLeases.get(instanceId);
		if (lease == null || !lease.operationId().equals(operationId)) {
			return false;
		}
		repairLeases.remove(instanceId);
		markDirty();
		return true;
	}

	/** An unloaded table is unknown, never orphaned; a loaded missing table or matching session proves the outcome. */
	public int reconcileRepairs(ServerWorld world) {
		int removed = 0;
		Iterator<Map.Entry<UUID, RepairLease>> leases = repairLeases.entrySet().iterator();
		while (leases.hasNext()) {
			Map.Entry<UUID, RepairLease> entry = leases.next();
			RepairLease lease = entry.getValue();
			if (world.isChunkLoaded(lease.tablePos()) && (!(world.getBlockEntity(lease.tablePos()) instanceof DreamTableBlockEntity table)
					|| !table.hasRepairLease(entry.getKey(), lease))) {
				leases.remove();
				removed++;
			}
		}
		if (removed > 0) {
			markDirty();
		}
		return removed;
	}

	public boolean repairActive(UUID instanceId, RepairLease expected) {
		return expected.equals(repairLeases.get(instanceId));
	}

	private void updateBuilt(UUID instanceId, UnaryOperator<Built> operation) {
		Key key = keyOf(instanceId);
		if (key == null) {
			return;
		}
		Area area = areas.get(key);
		Built changed = operation.apply(area.built());
		if (!changed.equals(area.built())) {
			areas.put(key, new Area(area.box(), changed, null));
			markDirty();
		}
	}

	public void release(Key key) {
		Area removed = areas.remove(key);
		if (removed != null) {
			if (removed.built() != null) {
				byInstance = null;
				FarmLoader.requestRenewal();
			}
			if (removed.built() != null) {
				repairLeases.remove(removed.built().instanceId());
				alerts.remove(removed.built().instanceId());
				production.remove(removed.built().instanceId());
			}
			markDirty();
		}
	}

	/** A broken table frees its builds and take-aparts. Its finished farms are still standing, so they stay. */
	public void releaseTable(BlockPos table) {
		if (areas.keySet().removeIf(key -> key.table() == table.asLong() && key.kind() != Kind.FINISHED)) {
			byInstance = null;
			markDirty();
		}
	}

	/** What this area would overlap, other than the asker's own farm, for a build that starts here (see the 5-argument form). */
	public Conflict conflict(ServerWorld world, Key asker, Box box) {
		return conflict(world, asker, box, null);
	}

	public Conflict conflict(ServerWorld world, Key asker, Box box, @Nullable UUID ignoredFinished) {
		return conflict(world, asker, box, ignoredFinished, true);
	}

	/**
	 * {@code forgetStale}: a finished farm whose blocks are gone is removed when a build starts or resumes on its spot, so the
	 * new farm can record itself under the same key. An aim passes false: it only skips such a farm and keeps its record.
	 */
	public Conflict conflict(ServerWorld world, Key asker, Box box, @Nullable UUID ignoredFinished, boolean forgetStale) {
		Conflict found = Conflict.NONE;
		Iterator<Map.Entry<Key, Area>> entries = areas.entrySet().iterator();
		while (entries.hasNext()) {
			Map.Entry<Key, Area> entry = entries.next();
			if (entry.getKey().equals(asker) || ignored(entry.getValue(), ignoredFinished) || !entry.getValue().box().intersects(box)) {
				continue;
			}
			if (forgotten(world, entry.getKey(), entry.getValue())) {
				// An aim keeps a forgotten finished farm's record; a build removes it, as it always did, so it can record its own farm.
				if (forgetStale || entry.getKey().kind() != Kind.FINISHED) {
					entries.remove();
					byInstance = null;
					markDirty();
				}
				continue;
			}
			if (entry.getKey().kind() != Kind.FINISHED) {
				return Conflict.ACTIVE;
			}
			found = Conflict.FINISHED;
		}
		if (found == Conflict.NONE && unreadableCovers(other -> other.intersects(box))) {
			return Conflict.FINISHED;
		}
		return found;
	}

	public List<Finished> finishedBy(UUID player) {
		List<Finished> farms = new ArrayList<>();
		for (Map.Entry<Key, Area> entry : areas.entrySet()) {
			if (entry.getValue().built() != null && entry.getKey().player().equals(player)) {
				farms.add(view(entry.getKey(), entry.getValue()));
			}
		}
		return farms;
	}

	public List<Finished> finished() {
		List<Finished> farms = new ArrayList<>();
		for (Map.Entry<Key, Area> entry : areas.entrySet()) {
			if (entry.getValue().built() != null) {
				farms.add(view(entry.getKey(), entry.getValue()));
			}
		}
		return farms;
	}

	/**
	 * A finished record as the rest of the mod sees it. Its {@code placed} and {@code paid} sets are the record's own and
	 * are never changed once stored, so they are shared instead of copied: callers must treat them as read-only.
	 */
	private Finished view(Key key, Area area) {
		Built built = area.built();
		BlockPos where = built.site().anchor() != null ? built.site().anchor() : built.site().table();
		RepairLease lease = repairLeases.get(built.instanceId());
		return new Finished(key.table() + "/" + key.spot(), key, built.instanceId(), key.player(), built.farmId(), built.signature(), built.site(), built.swaps(),
				built.customName(), built.animal(), where, area.box(), built.finishedAt(), built.layout(), lease == null ? FarmOperation.READY : FarmOperation.REPAIRING,
				lease, built.placed(), built.paid(), built.faceCharged());
	}

	/** What block protection needs from a finished farm, or one being taken down: who owns it and its design at its site. */
	public record Guard(UUID instanceId, UUID ownerUuid, FarmTemplate layout, FarmSite site, Map<Item, Item> swaps) {
	}

	/**
	 * The finished farms with a saved design, and the farms being taken down, whose area holds the position. One box test per
	 * area and nothing is copied for the farms that don't match, so it is cheap enough to ask for every block a player breaks.
	 */
	public List<Guard> guardsAt(BlockPos pos) {
		return guardsWhere(box -> box.contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
	}

	/** The same guards as {@link #guardsAt}, for every guarded area that intersects the box (an explosion's reach, say). */
	public List<Guard> guardsIn(Box region) {
		return guardsWhere(region::intersects);
	}

	private List<Guard> guardsWhere(Predicate<Box> test) {
		List<Guard> guards = List.of();
		for (Map.Entry<Key, Area> entry : areas.entrySet()) {
			Area area = entry.getValue();
			Built built = area.built();
			boolean guarded = built != null ? built.layout() != null : area.guard() != null;
			if (!guarded || !test.test(area.box())) {
				continue;
			}
			if (guards.isEmpty()) {
				guards = new ArrayList<>(1);
			}
			guards.add(built != null ? new Guard(built.instanceId(), entry.getKey().player(), built.layout(), built.site(), built.swaps()) : area.guard());
		}
		return guards;
	}

	/** An area as shown to players who turned on "Show Other Farms". */
	public record View(Box box, Kind kind) {
	}

	/** Other players' areas whose middle is within {@code radius} blocks. */
	public List<View> near(BlockPos center, int radius, UUID viewer) {
		Vec3d from = Vec3d.ofCenter(center);
		List<View> views = new ArrayList<>();
		for (Map.Entry<Key, Area> entry : areas.entrySet()) {
			Box box = entry.getValue().box();
			if (!entry.getKey().player().equals(viewer) && box.getCenter().squaredDistanceTo(from) <= (double) radius * radius) {
				views.add(new View(box, entry.getKey().kind()));
			}
		}
		return views;
	}

	/** True when {@code pos} lies inside the box of any finished farm other than {@code self}. */
	public boolean inOtherFinished(BlockPos pos, @Nullable UUID self) {
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5;
		for (Area area : areas.values()) {
			Built built = area.built();
			if (built != null && !built.instanceId().equals(self) && area.box().contains(x, y, z)) {
				return true;
			}
		}
		return false;
	}

	/** True when the spot lies inside a farm other than the asker's own. Cheap enough to ask for every block. */
	public boolean reservedByOther(ServerWorld world, Key asker, BlockPos pos) {
		return reservedByOther(world, asker, pos, null);
	}

	public boolean reservedByOther(ServerWorld world, Key asker, BlockPos pos, @Nullable UUID ignoredFinished) {
		return find(world, asker, ignoredFinished, other -> other.contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
	}

	/**
	 * True when a build, a take-apart or a finished farm of any player covers the spot, so a Dream Table can't be placed there:
	 * a table inside a farm would be guarded by no record of its own.
	 */
	public boolean reserved(ServerWorld world, BlockPos pos) {
		return find(world, null, null, area -> area.contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
	}

	/** Whether any area other than the asker's (none when {@code asker} is null) and not ignored satisfies {@code test}. */
	private boolean find(ServerWorld world, @Nullable Key asker, @Nullable UUID ignoredFinished, Predicate<Box> test) {
		Iterator<Map.Entry<Key, Area>> entries = areas.entrySet().iterator();
		while (entries.hasNext()) {
			Map.Entry<Key, Area> entry = entries.next();
			if (entry.getKey().equals(asker) || ignored(entry.getValue(), ignoredFinished)) {
				continue;
			}
			if (entry.getKey().kind() != Kind.FINISHED && tableGone(world, entry.getKey())) {
				entries.remove();
				byInstance = null;
				markDirty();
				continue;
			}
			if (test.test(entry.getValue().box())) {
				return true;
			}
		}
		// A table's own held build never blocks its own farm: its owner resumes it, and FarmBuilder.check asks here before the claim.
		ParkedProjects.Seat own = asker == null ? null : new ParkedProjects.Seat(asker.player(), world.getRegistryKey().getValue(), asker.table());
		return ParkedProjects.of(world.getServer()).reserves(world.getRegistryKey().getValue(), test, own) || unreadableCovers(test);
	}

	/**
	 * Whether a record that could not be read covers a box the test accepts. Only its saved box is known, and that is still
	 * the area the farm holds, so it is kept as saved and checked as the areas are.
	 */
	boolean unreadableCovers(Predicate<Box> test) {
		for (NbtCompound raw : unreadable) {
			int[] box = Nbts.ints(raw, "Box");
			if (box.length == 6 && test.test(new Box(box[0], box[1], box[2], box[3], box[4], box[5]))) {
				return true;
			}
		}
		return false;
	}

	private static boolean ignored(Area area, @Nullable UUID ignoredFinished) {
		return ignoredFinished != null && area.built() != null && area.built().instanceId().equals(ignoredFinished);
	}

	private boolean forgotten(ServerWorld world, Key key, Area area) {
		if (key.kind() != Kind.FINISHED) {
			return tableGone(world, key);
		}
		Built built = area.built();
		return built == null || (!repairLeases.containsKey(built.instanceId()) && !standing(world, built));
	}

	/** Only a loaded chunk can prove the table is gone; an unloaded table keeps its area. */
	private static boolean tableGone(ServerWorld world, Key key) {
		BlockPos table = BlockPos.fromLong(key.table());
		return world.isChunkLoaded(table) && !(world.getBlockEntity(table) instanceof DreamTableBlockEntity);
	}

	/**
	 * A finished farm counts as standing while at least half of its blocks are still there as built.
	 * Unloaded parts can't be checked, so they count as standing; a farm whose file is gone or changed can't be checked and is let go.
	 */
	private static boolean standing(ServerWorld world, @Nullable Built built) {
		FarmTemplate template = built == null ? null : built.layout();
		if (template == null) {
			return false;
		}
		Presence presence = presence(world, template, built.site(), built.swaps());
		return presence.unloaded() || presence.percent() >= 50;
	}

	/**
	 * How much of a farm already stands at a site, counting only loaded blocks: the share still as built, the spots
	 * left empty, which a repair fills, with the items that takes, and the spots where the player put another block,
	 * which a repair leaves alone.
	 */
	public record Presence(int percent, int missing, int changed, boolean unloaded, Map<Item, Integer> needs) {
	}

	/** What a farm spot holds compared with the farm's block. */
	enum Spot {
		/** Still the farm's block, as Discard sees it ({@link BlockMatch#stillFarm}). */
		FARM,
		/** Empty, or something any block replaces, like air, flowing water or grass. */
		MISSING,
		/** Another solid block, put there by the player or the world. */
		CHANGED
	}

	static Spot spot(BlockState current, BlockState expected) {
		if (BlockMatch.stillFarm(current, expected)) {
			return Spot.FARM;
		}
		return current.isReplaceable() ? Spot.MISSING : Spot.CHANGED;
	}

	@FunctionalInterface
	interface StepEntityStatus {
		FarmSpawns.Result status(int index, BlockPos pos, FarmStep step);
	}

	/** Compares every block and paid entity step of the farm with the world. */
	public static Presence presence(ServerWorld world, FarmTemplate template, FarmSite site, Map<Item, Item> swaps) {
		FarmSpawns.EntitySurvey[] survey = new FarmSpawns.EntitySurvey[1];
		return presence(template, site, swaps,
				world::isChunkLoaded,
				pos -> world.isChunkLoaded(pos) && world.isChunkLoaded(ChunkPos.toLong(pos.getX() >> 4, pos.getZ() >> 4)),
				world::getBlockState,
				(index, pos, step) -> {
					if (survey[0] == null) {
						survey[0] = FarmSpawns.survey(world, template, site);
					}
					return survey[0].ofStep(index);
				});
	}

	static Presence presence(FarmTemplate template, FarmSite site, Map<Item, Item> swaps,
			Predicate<BlockPos> chunkLoaded, Predicate<BlockPos> entityChunkLoaded,
			Function<BlockPos, BlockState> blockAt,
			BiFunction<BlockPos, FarmStep, FarmSpawns.Result> entityStatus) {
		return presence(template, site, swaps, chunkLoaded, entityChunkLoaded, blockAt,
				(index, pos, step) -> entityStatus.apply(pos, step));
	}

	private static Presence presence(FarmTemplate template, FarmSite site, Map<Item, Item> swaps,
			Predicate<BlockPos> chunkLoaded, Predicate<BlockPos> entityChunkLoaded,
			Function<BlockPos, BlockState> blockAt,
			StepEntityStatus entityStatus) {
		int blocks = 0;
		int found = 0;
		int missing = 0;
		boolean unloaded = false;
		Map<Item, Integer> needs = new LinkedHashMap<>();
		Set<EntitySpot> seenEntities = null;
		BitSet growth = FarmGrowth.growth(template);
		for (int index = 0; index < template.steps().size(); index++) {
			FarmStep step = template.steps().get(index);
			if (growth.get(index)) {
				continue;
			}
			if (step.isEntity()) {
				if (step.item() == null) {
					continue;
				}
				BlockPos pos = site.target(template, step);
				if (!entityChunkLoaded.test(pos)) {
					unloaded = true;
					continue;
				}
				if (seenEntities == null) {
					seenEntities = new HashSet<>();
				}
				if (!seenEntities.add(new EntitySpot(pos, step.entity(), step.entityFacing()))) {
					// A second step for the same entity type at the same block finds the first one present once spawned.
					continue;
				}
				FarmSpawns.Result status = entityStatus.status(index, pos, step);
				if (status == FarmSpawns.Result.UNLOADED) {
					unloaded = true;
					continue;
				}
				if (status != FarmSpawns.Result.PRESENT && status != FarmSpawns.Result.BLOCKED) {
					needs.merge(swaps.getOrDefault(step.item(), step.item()), step.units(), Integer::sum);
				}
				continue;
			}
			if (step.state() == null || FarmBuilder.skipLegacyFreeBlock(step, false)) {
				continue;
			}
			BlockPos pos = site.target(template, step);
			if (!chunkLoaded.test(pos)) {
				unloaded = true;
				continue;
			}
			BlockState expected = site.orient(MaterialSwaps.apply(step.state(), swaps));
			blocks++;
			switch (spot(blockAt.apply(pos), expected)) {
				case FARM -> found++;
				case MISSING -> {
					if (skipMissingUpperHalf(step, expected, pos, chunkLoaded, blockAt)) {
						break;
					}
					missing++;
					if (step.item() != null) {
						needs.merge(swaps.getOrDefault(step.item(), step.item()), step.units(), Integer::sum);
					}
				}
				case CHANGED -> {
				}
			}
		}
		return new Presence(blocks == 0 ? 0 : found * 100 / blocks, missing, blocks - found - missing, unloaded, needs);
	}

	private static boolean skipMissingUpperHalf(FarmStep step, BlockState expected, BlockPos pos,
			Predicate<BlockPos> chunkLoaded, Function<BlockPos, BlockState> blockAt) {
		if (step.item() != null
				|| !expected.contains(Properties.DOUBLE_BLOCK_HALF)
				|| expected.get(Properties.DOUBLE_BLOCK_HALF) != DoubleBlockHalf.UPPER) {
			return false;
		}
		BlockPos lowerPos = pos.down();
		if (!chunkLoaded.test(lowerPos)) {
			return false;
		}
		BlockState below = blockAt.apply(lowerPos);
		return !below.isReplaceable() && FarmBuilder.skipMissingLowerHalf(step, expected, below, false);
	}

	private record EntitySpot(BlockPos pos, EntityType<?> type, @Nullable Direction facing) {
	}

	//? if <1.21 {
	/*@Override
	public NbtCompound writeNbt(NbtCompound nbt) {
	*///?} elif 1.21.1 {
	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
	//?} else {
	/*/^* Writes the state in the format 1.21.1 saved; {@link #read} is its inverse. The lookup is unused. ^/
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
	*///?}
		NbtList list = new NbtList();
		for (Map.Entry<Key, Area> entry : areas.entrySet()) {
			NbtCompound item = new NbtCompound();
			Key key = entry.getKey();
			item.putLong("Table", key.table());
			Nbts.putUuid(item, "Player", key.player());
			item.putString("Kind", key.kind().name());
			item.putLong("Spot", key.spot());
			Box box = entry.getValue().box();
			item.putIntArray("Box", new int[]{(int) box.minX, (int) box.minY, (int) box.minZ, (int) box.maxX, (int) box.maxY, (int) box.maxZ});
			Built built = entry.getValue().built();
			if (built != null) {
				Nbts.putUuid(item, "InstanceId", built.instanceId());
				item.putString("Farm", built.farmId());
				item.putLong("FarmSignature", built.signature());
				NbtCompound site = new NbtCompound();
				built.site().write(site);
				item.put("Site", site);
				MaterialLedger.writeSwaps(item, built.swaps());
				if (built.customName() != null) {
					item.putString("CustomName", built.customName());
				}
				if (built.animal() != null) {
					item.putString("Animal", FarmMobs.animalKey(built.animal()));
				}
				RepairLease lease = repairLeases.get(built.instanceId());
				if (lease != null) {
					lease.write(item);
				}
				FarmAlerts farmAlerts = alerts.get(built.instanceId());
				if (farmAlerts != null) {
					item.put("Alerts", farmAlerts.write(new NbtCompound()));
				}
				FarmProduction farmProduction = production.get(built.instanceId());
				if (farmProduction != null && !farmProduction.isEmpty()) {
					item.put("Production", farmProduction.write(new NbtCompound()));
				}
				item.putLong("FinishedAt", built.finishedAt());
				if (built.layout() != null) {
					item.putString("LayoutId", built.layout().id());
					item.put("Layout", ENCODED_LAYOUTS.get(built.layout(), layout -> TemplateCodec.encode(layout, true)).copy());
				}
				item.putLongArray("PlacedSteps", built.placed().toLongArray());
				item.putLongArray("PaidSteps", built.paid().toLongArray());
				if (!built.faceCharged().isEmpty()) {
					item.putLongArray("FaceChargedSteps", built.faceCharged().toLongArray());
				}
			}
			list.add(item);
		}
		for (NbtCompound raw : unreadable) {
			list.add(raw.copy());
		}
		nbt.put("Areas", list);
		return nbt;
	}

	static FarmAreas read(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		FarmAreas state = new FarmAreas();
		Set<UUID> instanceIds = new HashSet<>();
		NbtList list = Nbts.list(nbt, "Areas", NbtCompound.class);
		for (int index = 0; index < list.size(); index++) {
			NbtCompound item = Nbts.getCompound(list, index);
			int[] box = Nbts.ints(item, "Box");
			if (box.length != 6 || !Nbts.containsUuid(item, "Player")) {
				TheDreamTableMod.LOGGER.error("Keeping farm area record #{} unchanged: it has no box or player", index);
				state.unreadable.add(item.copy());
				continue;
			}
			try {
				Kind kind = kindOf(item);
				Built built = kind == Kind.FINISHED ? readBuilt(state, item, instanceIds) : null;
				Key key = new Key(Nbts.getLong(item, "Table"), Nbts.getUuid(item, "Player"), kind, Nbts.getLong(item, "Spot"));
				state.areas.put(key, new Area(new Box(box[0], box[1], box[2], box[3], box[4], box[5]), built));
			} catch (RuntimeException corrupt) {
				// One malformed record must not discard the dimension's other farms, nor be deleted by the next save.
				TheDreamTableMod.LOGGER.error("Keeping unreadable farm area record #{} unchanged", index, corrupt);
				state.unreadable.add(item.copy());
				state.markDirty();
			}
		}
		return state;
	}

	/**
	 * A finished farm's record. Farms saved before designs were kept get theirs from the current farm when it still
	 * matches, and are saved again with it.
	 */
	private static Built readBuilt(FarmAreas state, NbtCompound item, Set<UUID> instanceIds) {
		UUID instanceId = Nbts.containsUuid(item, "InstanceId") ? Nbts.getUuid(item, "InstanceId") : null;
		if (instanceId == null || !instanceIds.add(instanceId)) {
			int salt = 0;
			do {
				String seed = Nbts.getUuid(item, "Player") + ":" + Nbts.getLong(item, "Table") + ":" + Nbts.getLong(item, "Spot") + ":" + salt++;
				instanceId = UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
			} while (!instanceIds.add(instanceId));
			state.markDirty();
		}
		String farmId = FarmTemplates.baseId(Nbts.getString(item, "Farm"));
		long signature = Nbts.getLong(item, "FarmSignature");
		FarmTemplate layout = null;
		if (Nbts.hasCompound(item, "Layout")) {
			String layoutId = Nbts.hasString(item, "LayoutId")
					? Nbts.getString(item, "LayoutId") : FarmTemplates.newSavedId(farmId, signature);
			layout = TemplateCodec.decode(layoutId, Nbts.getCompound(item, "Layout"));
			FarmTemplates.keepSaved(layout);
			if (!Nbts.hasString(item, "LayoutId")) {
				state.markDirty();
			}
		} else {
			FarmTemplate current = FarmTemplates.get(farmId);
			if (current != null && current.signature() == signature) {
				layout = saved(FarmTemplates.newSavedId(farmId, signature), current);
				state.markDirty();
			}
		}
		String customName = null;
		if (Nbts.hasString(item, "CustomName")) {
			FarmNames.Validation validation = FarmNames.validate(Nbts.getString(item, "CustomName"));
			if (validation.result() == FarmNames.Result.VALID) {
				customName = validation.name();
			} else {
				state.markDirty();
			}
		}
		FarmMobs.Mob animal = Nbts.hasString(item, "Animal") ? FarmMobs.animalOf(Nbts.getString(item, "Animal")) : null;
		if (animal != null && !FarmMobs.isAnimalChoice(farmId, animal)) {
			animal = null;
		}
		RepairLease lease = RepairLease.read(item);
		if (lease != null) {
			state.repairLeases.put(instanceId, lease);
		}
		if (Nbts.hasCompound(item, "Alerts")) {
			state.alerts.put(instanceId, FarmAlerts.read(Nbts.getCompound(item, "Alerts")));
		}
		if (Nbts.hasCompound(item, "Production")) {
			state.production.put(instanceId, FarmProduction.read(Nbts.getCompound(item, "Production")));
		}
		boolean steps = Nbts.hasLongArray(item, "PlacedSteps") && Nbts.hasLongArray(item, "PaidSteps");
		BitSet placed = steps ? BitSet.valueOf(Nbts.longs(item, "PlacedSteps")) : every(layout);
		BitSet paid = steps ? BitSet.valueOf(Nbts.longs(item, "PaidSteps")) : every(layout);
		BitSet faceCharged = steps ? BitSet.valueOf(Nbts.longs(item, "FaceChargedSteps")) : new BitSet();
		// Collaborator, invite and payer data saved by earlier versions is not read and is dropped on the next save.
		return new Built(instanceId, farmId, signature, FarmSite.read(Nbts.getCompound(item, "Site")), MaterialLedger.readSwaps(item), customName, animal,
				Nbts.getLong(item, "FinishedAt"), layout, placed, paid, faceCharged);
	}

	/** A copy of the design under its saved id, kept in {@link FarmTemplates} so builds and take-aparts can find it. */
	private static FarmTemplate saved(String id, FarmTemplate template) {
		FarmTemplate layout = template.id().equals(id) ? template : new FarmTemplate(id, template.steps(), template.materials(), template.center());
		FarmTemplates.keepSaved(layout);
		return layout;
	}

	/** Areas saved by 1.1.3 only had a Dismantling flag. */
	private static Kind kindOf(NbtCompound item) {
		if (Nbts.hasString(item, "Kind")) {
			for (Kind kind : Kind.values()) {
				if (kind.name().equals(Nbts.getString(item, "Kind"))) {
					return kind;
				}
			}
		}
		return Nbts.getBoolean(item, "Dismantling") ? Kind.DISMANTLE : Kind.BUILD;
	}
}
