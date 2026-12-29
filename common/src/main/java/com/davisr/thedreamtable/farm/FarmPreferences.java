package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.Nbts;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.world.PersistentStateType;
*///?}

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;

/** Per-player farm UI preferences, stored once in the overworld. */
public final class FarmPreferences extends PersistentState {
	static final String STATE_KEY = "the_dream_table_farm_preferences";
	//? if <1.21 {
	//?} elif 1.21.1 {
	private static final Type<FarmPreferences> TYPE = new Type<>(FarmPreferences::new, FarmPreferences::read, null);
	//?} else {
	/*static final PersistentStateType<FarmPreferences> TYPE = SavedState.type(STATE_KEY, FarmPreferences::new, nbt -> read(nbt, null), state -> state.writeNbt(new NbtCompound(), null));
	*///?}
	private static final int PRUNE_INTERVAL_TICKS = 1200;
	static final int MAX_SAVED_PLAYERS = 4096;
	static final int MAX_SAVED_FARMS_PER_PLAYER = 4096;
	/** Maximum number of co-op teammates one player may trust at once. */
	public static final int MAX_TRUSTED_PER_PLAYER = 32;
	/** Default storage alert threshold (100% = full), matching prior behavior for existing worlds. */
	public static final int DEFAULT_STORAGE_ALERT = 100;
	/** Stepped thresholds the Settings card cycles through (0 = Off). */
	public static final int[] STORAGE_ALERT_STEPS = {0, 75, 85, 90, 95, 100};

	public enum TrustResult {
		ADDED, ALREADY_TRUSTED, SELF, LIMIT_REACHED
	}

	private final Map<UUID, PlayerPreferences> players = new HashMap<>();

	private record PlayerPreferences(Set<FarmKey> favorites, Map<FarmKey, Long> acknowledgements) {
		private PlayerPreferences() {
			this(new LinkedHashSet<>(), new HashMap<>());
		}
	}

	private record Relationship(UUID playerUuid, FarmKey farmKey) {
	}

	private final Map<UUID, FarmKey> tracked = new HashMap<>();
	/** Players who turned on "Protect My Farms". Absent means off, so worlds saved before the option read as off. */
	private final Set<UUID> protecting = new LinkedHashSet<>();
	/** Per-player storage alert threshold (0 = off, 75..95 = percent); absent means {@link #DEFAULT_STORAGE_ALERT} (100). */
	private final Map<UUID, Integer> storageAlert = new HashMap<>();
	/** Co-op trust lists: owner UUID -> set of trusted teammate UUIDs. */
	private final Map<UUID, Set<UUID>> trusted = new HashMap<>();

	public static FarmPreferences of(MinecraftServer server) {
		//? if <1.21 {
		/*return server.getOverworld().getPersistentStateManager().getOrCreate(nbt -> read(nbt, null), FarmPreferences::new, STATE_KEY);
		*///?} elif 1.21.1 {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, STATE_KEY);
		//?} else {
		/*return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE);
		*///?}
	}

	public static void register() {
		Platform.serverEvents().onTickEnd(server -> {
			if (server.getTicks() % PRUNE_INTERVAL_TICKS == 0) {
				FarmPreferences preferences = of(server);
				preferences.prune((player, key) -> FarmDirectory.resolve(server, key)
						.map(located -> FarmAccess.allows(located.record(), player, FarmAction.VIEW, server))
						.orElse(false));
			}
		});
	}

	public boolean isFavorite(UUID playerUuid, FarmKey key) {
		PlayerPreferences preferences = players.get(playerUuid);
		return preferences != null && preferences.favorites().contains(key);
	}

	public boolean setFavorite(UUID playerUuid, FarmKey key, boolean favorite) {
		PlayerPreferences preferences = players.get(playerUuid);
		if (preferences == null) {
			if (!favorite) {
				return true;
			}
			if (!canAdd(playerUuid, key)) {
				return false;
			}
			preferences = new PlayerPreferences();
			players.put(playerUuid, preferences);
		} else if (favorite && !canAdd(playerUuid, key)) {
			return false;
		}
		boolean changed = favorite ? preferences.favorites().add(key) : preferences.favorites().remove(key);
		if (changed) {
			markDirty();
			removeEmpty(playerUuid, preferences);
		}
		return true;
	}

	/** Whether the player asked other players to be kept from breaking the structure of their finished farms. Default off. */
	public boolean protectsFarms(UUID playerUuid) {
		return protecting.contains(playerUuid);
	}

	/** Turns "Protect My Farms" on or off; refuses only to add a player beyond the saved-player limit. */
	public boolean setProtectsFarms(UUID playerUuid, boolean protect) {
		return setMember(protecting, playerUuid, protect);
	}

	/** Whether {@code ownerUuid} trusts {@code actorUuid} as a co-op teammate. Never true for self. */
	public boolean isTrusted(UUID ownerUuid, UUID actorUuid) {
		if (ownerUuid == null || actorUuid == null || ownerUuid.equals(actorUuid)) {
			return false;
		}
		Set<UUID> members = trusted.get(ownerUuid);
		return members != null && members.contains(actorUuid);
	}

	/** Players currently trusted by {@code ownerUuid}, in insertion order. */
	public Set<UUID> trustedBy(UUID ownerUuid) {
		Set<UUID> members = trusted.get(ownerUuid);
		return members == null ? Set.of() : Set.copyOf(members);
	}

	/** Owners who currently trust {@code actorUuid}. */
	public Set<UUID> ownersTrusting(UUID actorUuid) {
		if (actorUuid == null) {
			return Set.of();
		}
		Set<UUID> owners = new LinkedHashSet<>();
		for (Map.Entry<UUID, Set<UUID>> entry : trusted.entrySet()) {
			if (!entry.getKey().equals(actorUuid) && entry.getValue().contains(actorUuid)) {
				owners.add(entry.getKey());
			}
		}
		return Set.copyOf(owners);
	}

	/** Adds {@code targetUuid} to {@code ownerUuid}'s trusted co-op list. */
	public TrustResult trust(UUID ownerUuid, UUID targetUuid) {
		if (ownerUuid.equals(targetUuid)) {
			return TrustResult.SELF;
		}
		Set<UUID> members = trusted.get(ownerUuid);
		if (members != null && members.contains(targetUuid)) {
			return TrustResult.ALREADY_TRUSTED;
		}
		if (members == null && trusted.size() >= MAX_SAVED_PLAYERS) {
			return TrustResult.LIMIT_REACHED;
		}
		if (members != null && members.size() >= MAX_TRUSTED_PER_PLAYER) {
			return TrustResult.LIMIT_REACHED;
		}
		trusted.computeIfAbsent(ownerUuid, ignored -> new LinkedHashSet<>()).add(targetUuid);
		markDirty();
		return TrustResult.ADDED;
	}

	/** Removes {@code targetUuid} from {@code ownerUuid}'s trusted co-op list. */
	public boolean untrust(UUID ownerUuid, UUID targetUuid) {
		Set<UUID> members = trusted.get(ownerUuid);
		if (members == null || !members.remove(targetUuid)) {
			return false;
		}
		if (members.isEmpty()) {
			trusted.remove(ownerUuid);
		}
		markDirty();
		return true;
	}

	/** Storage fill threshold (0 = off, 75..100%) at which this player's farms raise a storage alert. */
	public int storageAlertThreshold(UUID playerUuid) {
		return storageAlert.getOrDefault(playerUuid, DEFAULT_STORAGE_ALERT);
	}

	/** Sets the player's storage alert threshold, normalizing to a valid step. */
	public boolean setStorageAlertThreshold(UUID playerUuid, int threshold) {
		int normalized = normalizeStorageAlert(threshold);
		if (normalized == DEFAULT_STORAGE_ALERT) {
			if (storageAlert.remove(playerUuid) != null) {
				markDirty();
			}
			return true;
		}
		if (!storageAlert.containsKey(playerUuid) && storageAlert.size() >= MAX_SAVED_PLAYERS) {
			return false;
		}
		if (!Integer.valueOf(normalized).equals(storageAlert.put(playerUuid, normalized))) {
			markDirty();
		}
		return true;
	}

	/** Cycles the player's storage alert threshold to the next preset in {@link #STORAGE_ALERT_STEPS}. */
	public int cycleStorageAlert(UUID playerUuid) {
		int current = storageAlertThreshold(playerUuid);
		int next = STORAGE_ALERT_STEPS[0];
		for (int index = 0; index < STORAGE_ALERT_STEPS.length; index++) {
			if (STORAGE_ALERT_STEPS[index] == current) {
				next = STORAGE_ALERT_STEPS[(index + 1) % STORAGE_ALERT_STEPS.length];
				break;
			}
		}
		setStorageAlertThreshold(playerUuid, next);
		return storageAlertThreshold(playerUuid);
	}

	public static int normalizeStorageAlert(int value) {
		if (value <= 0) {
			return 0;
		}
		for (int step : STORAGE_ALERT_STEPS) {
			if (step > 0 && value <= step) {
				return step;
			}
		}
		return DEFAULT_STORAGE_ALERT;
	}

	private boolean setMember(Set<UUID> members, UUID playerUuid, boolean member) {
		if (member) {
			if (!members.contains(playerUuid) && members.size() >= MAX_SAVED_PLAYERS) {
				return false;
			}
			if (members.add(playerUuid)) {
				markDirty();
			}
		} else if (members.remove(playerUuid)) {
			markDirty();
		}
		return true;
	}

	public boolean track(UUID playerUuid, FarmKey key) {
		if (!canTrack(playerUuid, key)) {
			return false;
		}
		if (!key.equals(tracked.put(playerUuid, key))) {
			markDirty();
		}
		return true;
	}

	public void clearTracking(UUID playerUuid) {
		if (tracked.remove(playerUuid) != null) {
			markDirty();
		}
	}

	public Optional<FarmKey> tracked(UUID playerUuid) {
		return Optional.ofNullable(tracked.get(playerUuid));
	}

	public boolean acknowledge(UUID playerUuid, FarmKey key, long cursor) {
		if (cursor <= acknowledgement(playerUuid, key)) {
			return true;
		}
		if (!canAdd(playerUuid, key)) {
			return false;
		}
		players.computeIfAbsent(playerUuid, ignored -> new PlayerPreferences()).acknowledgements().put(key, cursor);
		markDirty();
		return true;
	}

	public long acknowledgement(UUID playerUuid, FarmKey key) {
		PlayerPreferences preferences = players.get(playerUuid);
		return preferences == null ? 0L : preferences.acknowledgements().getOrDefault(key, 0L);
	}

	public void removeAccess(UUID playerUuid, FarmKey key) {
		boolean changed = false;
		PlayerPreferences preferences = players.get(playerUuid);
		if (preferences != null) {
			changed |= preferences.favorites().remove(key);
			changed |= preferences.acknowledgements().remove(key) != null;
			removeEmpty(playerUuid, preferences);
		}
		if (key.equals(tracked.get(playerUuid))) {
			tracked.remove(playerUuid);
			changed = true;
		}
		if (changed) {
			markDirty();
		}
	}

	public void removeFarm(FarmKey key) {
		for (UUID playerUuid : relationshipPlayers(key)) {
			removeAccess(playerUuid, key);
		}
	}

	/** Removes one inaccessible player/farm relationship regardless of how many preference fields it occupied. */
	public int prune(BiPredicate<UUID, FarmKey> accessible) {
		List<Relationship> stale = new ArrayList<>();
		for (UUID playerUuid : allPlayers()) {
			for (FarmKey key : relationshipKeys(playerUuid)) {
				if (!accessible.test(playerUuid, key)) {
					stale.add(new Relationship(playerUuid, key));
				}
			}
		}
		stale.forEach(relationship -> removeAccess(relationship.playerUuid(), relationship.farmKey()));
		return stale.size();
	}

	private Set<UUID> relationshipPlayers(FarmKey key) {
		Set<UUID> result = new LinkedHashSet<>();
		for (Map.Entry<UUID, PlayerPreferences> entry : players.entrySet()) {
			if (entry.getValue().favorites().contains(key) || entry.getValue().acknowledgements().containsKey(key)) {
				result.add(entry.getKey());
			}
		}
		for (Map.Entry<UUID, FarmKey> entry : tracked.entrySet()) {
			if (entry.getValue().equals(key)) {
				result.add(entry.getKey());
			}
		}
		return result;
	}

	private Set<UUID> allPlayers() {
		Set<UUID> result = new LinkedHashSet<>(players.keySet());
		result.addAll(tracked.keySet());
		return result;
	}

	private Set<FarmKey> relationshipKeys(UUID playerUuid) {
		Set<FarmKey> result = new LinkedHashSet<>();
		PlayerPreferences preferences = players.get(playerUuid);
		if (preferences != null) {
			result.addAll(preferences.favorites());
			result.addAll(preferences.acknowledgements().keySet());
		}
		FarmKey trackedKey = tracked.get(playerUuid);
		if (trackedKey != null) {
			result.add(trackedKey);
		}
		return result;
	}

	private void removeEmpty(UUID playerUuid, PlayerPreferences preferences) {
		if (preferences.favorites().isEmpty() && preferences.acknowledgements().isEmpty()) {
			players.remove(playerUuid);
		}
	}

	private boolean canAdd(UUID playerUuid, FarmKey key) {
		Set<FarmKey> existing = relationshipKeys(playerUuid);
		if (existing.contains(key)) {
			return true;
		}
		if (!allPlayers().contains(playerUuid) && allPlayers().size() >= MAX_SAVED_PLAYERS) {
			return false;
		}
		return existing.size() < MAX_SAVED_FARMS_PER_PLAYER;
	}

	private boolean canTrack(UUID playerUuid, FarmKey key) {
		FarmKey current = tracked.get(playerUuid);
		if (key.equals(current)) {
			return true;
		}
		Set<FarmKey> existing = relationshipKeys(playerUuid);
		PlayerPreferences preferences = players.get(playerUuid);
		if (current != null && (preferences == null
				|| !preferences.favorites().contains(current) && !preferences.acknowledgements().containsKey(current))) {
			existing.remove(current);
		}
		if (existing.contains(key)) {
			return true;
		}
		if (!allPlayers().contains(playerUuid) && allPlayers().size() >= MAX_SAVED_PLAYERS) {
			return false;
		}
		return existing.size() < MAX_SAVED_FARMS_PER_PLAYER;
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
		for (UUID playerUuid : allPlayers()) {
			NbtCompound item = new NbtCompound();
			Nbts.putUuid(item, "Player", playerUuid);
			PlayerPreferences preferences = players.get(playerUuid);
			NbtList favorites = new NbtList();
			if (preferences != null) {
				preferences.favorites().stream()
						.map(FarmKey::externalForm).map(NbtString::of).forEach(favorites::add);
			}
			item.put("Favorites", favorites);
			FarmKey trackedKey = tracked.get(playerUuid);
			if (trackedKey != null) {
				item.putString("Tracked", trackedKey.externalForm());
			}
			NbtList cursors = new NbtList();
			if (preferences != null) {
				preferences.acknowledgements().entrySet().forEach(entry -> {
					NbtCompound cursor = new NbtCompound();
					cursor.putString("Farm", entry.getKey().externalForm());
					cursor.putLong("Cursor", entry.getValue());
					cursors.add(cursor);
				});
			}
			item.put("Acknowledgements", cursors);
			list.add(item);
		}
		nbt.put("Players", list);
		writePlayers(nbt, "Protecting", protecting);
		writeStorageAlerts(nbt, storageAlert);
		writeTrusted(nbt, trusted);
		return nbt;
	}

	private static void writeTrusted(NbtCompound nbt, Map<UUID, Set<UUID>> trusted) {
		if (trusted.isEmpty()) {
			return;
		}
		NbtList list = new NbtList();
		for (Map.Entry<UUID, Set<UUID>> entry : trusted.entrySet()) {
			if (entry.getValue().isEmpty()) {
				continue;
			}
			NbtCompound item = new NbtCompound();
			Nbts.putUuid(item, "Player", entry.getKey());
			NbtList members = new NbtList();
			for (UUID member : entry.getValue()) {
				NbtCompound memberTag = new NbtCompound();
				Nbts.putUuid(memberTag, "Member", member);
				members.add(memberTag);
			}
			item.put("Members", members);
			list.add(item);
		}
		if (!list.isEmpty()) {
			nbt.put("Trusted", list);
		}
	}

	private static void readTrusted(NbtCompound nbt, Map<UUID, Set<UUID>> trusted) {
		NbtList list = Nbts.list(nbt, "Trusted", NbtCompound.class);
		for (int index = 0; index < Math.min(list.size(), MAX_SAVED_PLAYERS); index++) {
			NbtCompound item = Nbts.getCompound(list, index);
			if (!Nbts.containsUuid(item, "Player")) {
				continue;
			}
			UUID owner = Nbts.getUuid(item, "Player");
			NbtList members = Nbts.list(item, "Members", NbtCompound.class);
			Set<UUID> set = new LinkedHashSet<>();
			for (int m = 0; m < Math.min(members.size(), MAX_TRUSTED_PER_PLAYER); m++) {
				NbtCompound memberTag = Nbts.getCompound(members, m);
				if (Nbts.containsUuid(memberTag, "Member")) {
					UUID member = Nbts.getUuid(memberTag, "Member");
					if (!owner.equals(member)) {
						set.add(member);
					}
				}
			}
			if (!set.isEmpty()) {
				trusted.put(owner, set);
			}
		}
	}

	private static void writeStorageAlerts(NbtCompound nbt, Map<UUID, Integer> values) {
		if (values.isEmpty()) {
			return;
		}
		NbtList list = new NbtList();
		for (Map.Entry<UUID, Integer> entry : values.entrySet()) {
			NbtCompound item = new NbtCompound();
			Nbts.putUuid(item, "Player", entry.getKey());
			item.putInt("Threshold", entry.getValue());
			list.add(item);
		}
		nbt.put("StorageAlert", list);
	}

	private static void readStorageAlerts(NbtCompound nbt, Map<UUID, Integer> values) {
		NbtList list = Nbts.list(nbt, "StorageAlert", NbtCompound.class);
		for (int index = 0; index < Math.min(list.size(), MAX_SAVED_PLAYERS); index++) {
			NbtCompound item = Nbts.getCompound(list, index);
			if (Nbts.containsUuid(item, "Player")) {
				int threshold = normalizeStorageAlert(Nbts.getInt(item, "Threshold"));
				if (threshold != DEFAULT_STORAGE_ALERT) {
					values.put(Nbts.getUuid(item, "Player"), threshold);
				}
			}
		}
	}

	private static void writePlayers(NbtCompound nbt, String key, Set<UUID> members) {
		if (members.isEmpty()) {
			return;
		}
		NbtList list = new NbtList();
		for (UUID playerUuid : members) {
			NbtCompound item = new NbtCompound();
			Nbts.putUuid(item, "Player", playerUuid);
			list.add(item);
		}
		nbt.put(key, list);
	}

	private static void readPlayers(NbtCompound nbt, String key, Set<UUID> members) {
		NbtList list = Nbts.list(nbt, key, NbtCompound.class);
		for (int index = 0; index < Math.min(list.size(), MAX_SAVED_PLAYERS); index++) {
			NbtCompound item = Nbts.getCompound(list, index);
			if (Nbts.containsUuid(item, "Player")) {
				members.add(Nbts.getUuid(item, "Player"));
			}
		}
	}

	static FarmPreferences read(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		FarmPreferences state = new FarmPreferences();
		NbtList list = Nbts.list(nbt, "Players", NbtCompound.class);
		for (int index = 0; index < Math.min(list.size(), MAX_SAVED_PLAYERS); index++) {
			NbtCompound item = Nbts.getCompound(list, index);
			if (!Nbts.containsUuid(item, "Player")) {
				continue;
			}
			UUID playerUuid = Nbts.getUuid(item, "Player");
			PlayerPreferences preferences = new PlayerPreferences();
			NbtList favorites = Nbts.list(item, "Favorites", NbtString.class);
			for (int favorite = 0; favorite < Math.min(favorites.size(), MAX_SAVED_FARMS_PER_PLAYER); favorite++) {
				parseKey(Nbts.getString(favorites, favorite)).ifPresent(preferences.favorites()::add);
			}
			NbtList cursors = Nbts.list(item, "Acknowledgements", NbtCompound.class);
			for (int cursor = 0; cursor < Math.min(cursors.size(), MAX_SAVED_FARMS_PER_PLAYER); cursor++) {
				NbtCompound saved = Nbts.getCompound(cursors, cursor);
				long value = Nbts.getLong(saved, "Cursor");
				if (value > 0) {
					parseKey(Nbts.getString(saved, "Farm")).ifPresent(key -> {
						if (preferences.favorites().contains(key) || preferences.acknowledgements().containsKey(key)
								|| relationshipCount(preferences) < MAX_SAVED_FARMS_PER_PLAYER) {
							preferences.acknowledgements().merge(key, value, Math::max);
						}
					});
				}
			}
			if (!preferences.favorites().isEmpty() || !preferences.acknowledgements().isEmpty()) {
				state.players.put(playerUuid, preferences);
			}
			parseKey(Nbts.getString(item, "Tracked")).ifPresent(key -> {
				if (preferences.favorites().contains(key) || preferences.acknowledgements().containsKey(key)
						|| relationshipCount(preferences) < MAX_SAVED_FARMS_PER_PLAYER) {
					state.tracked.put(playerUuid, key);
				}
			});
		}
		readPlayers(nbt, "Protecting", state.protecting);
		readStorageAlerts(nbt, state.storageAlert);
		readTrusted(nbt, state.trusted);
		// "ViewersBreak" and "DecliningInvites" from earlier versions are not read and are dropped on the next save.
		return state;
	}

	private static Optional<FarmKey> parseKey(String value) {
		try {
			return Optional.of(FarmKey.parse(value));
		} catch (IllegalArgumentException malformed) {
			return Optional.empty();
		}
	}

	private static int relationshipCount(PlayerPreferences preferences) {
		Set<FarmKey> keys = new LinkedHashSet<>(preferences.favorites());
		keys.addAll(preferences.acknowledgements().keySet());
		return keys.size();
	}
}
