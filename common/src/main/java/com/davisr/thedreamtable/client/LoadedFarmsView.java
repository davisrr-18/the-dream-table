package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.farm.FarmListing;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.network.AddFarmMobsPayload;
import com.davisr.thedreamtable.network.FeedFarmMobsPayload;
import com.davisr.thedreamtable.network.SetFarmAnimalPayload;
import com.davisr.thedreamtable.network.SmelterRefuelPayload;
import com.davisr.thedreamtable.network.WoolFarmActionPayload;
import com.davisr.thedreamtable.network.FarmCarePayload;
import com.davisr.thedreamtable.network.FarmActionResultPayload;
import com.davisr.thedreamtable.network.TableNoticePayload;
import com.davisr.thedreamtable.network.FarmDetailsPayload;
import com.davisr.thedreamtable.network.FarmPreferencePayload;
import com.davisr.thedreamtable.network.FarmAlertAckPayload;
import com.davisr.thedreamtable.network.FarmAlertsPayload;
import com.davisr.thedreamtable.network.LoadedFarmsPayload;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * The local player's finished farms as the server last sent them, for the My Farms pages, and how the list is
 * filtered and sorted, which stays while the menu is open.
 */
public final class LoadedFarmsView {
	private static List<FarmLoader.Entry> farms = List.of();
	private static int limit;
	private static boolean received;
	private static String selected = "";
	private static FarmDetailsPayload details;
	private static FarmAlertsPayload alerts;
	private static final RequestState requests = new RequestState();
	private static FarmListing.Show show = FarmListing.Show.ALL;
	private static FarmListing.Sort sort = FarmListing.Sort.NEWEST;
	private static boolean favoritesOnly;
	private static String dimension = "";

	private LoadedFarmsView() {
	}

	public static void register() {
		Platform.clientNetwork().registerReceiver(LoadedFarmsPayload.ID, payload -> {
			farms = payload.farms();
			limit = payload.limit();
			received = true;
			TrackedFarmHud.follow(farms);
		});
		Platform.clientNetwork().registerReceiver(FarmDetailsPayload.ID, payload -> {
			if (payload.key().equals(selected)) {
				details = payload;
			}
		});
		Platform.clientNetwork().registerReceiver(FarmAlertsPayload.ID, payload -> {
			if (payload.key().equals(selected)) {
				alerts = payload;
			}
		});
		Platform.clientNetwork().registerReceiver(FarmActionResultPayload.ID, payload -> {
			// Refused (gone, no longer ours): stop asking every second, the notice below says why once.
			if (payload.action() == FarmActionResultPayload.Action.DETAILS
					&& payload.result() != FarmActionResultPayload.Result.SUCCESS && payload.key().equals(selected)) {
				requests.refuse();
			}
			TableNotices.show(Text.translatable("gui.the_dream_table.action_result." + payload.result().name().toLowerCase(Locale.ROOT)),
					payload.result() == FarmActionResultPayload.Result.SUCCESS ? TableNoticePayload.Severity.INFO : TableNoticePayload.Severity.PROBLEM);
		});
	}

	/** The open farm's storage and size, or null until the one request for this selection arrives. */
	public static FarmDetailsPayload details() {
		return details != null && details.key().equals(selected) ? details : null;
	}

	/** Requests the selected farm's details for this opening or selection, again every second until they arrive. */
	public static void ensureDetails() {
		if (!selected.isEmpty() && Platform.clientNetwork().canSend(FarmDetailsPayload.Request.ID)
				&& requests.requestDetails(Util.getMeasuringTimeMs(), details() != null)) {
			Platform.clientNetwork().send(new FarmDetailsPayload.Request(table(), selected));
		}
	}

	public static List<FarmLoader.Entry> farms() {
		return farms;
	}

	public static FarmListing.Show show() {
		return show;
	}

	public static FarmListing.Sort sort() {
		return sort;
	}

	public static boolean favoritesOnly() {
		return favoritesOnly;
	}

	/** The dimension shown, or empty for every dimension. */
	public static String dimension() {
		return dimension;
	}

	public static void nextShow() {
		show = FarmListing.Show.values()[(show.ordinal() + 1) % FarmListing.Show.values().length];
	}

	public static void nextSort() {
		sort = FarmListing.Sort.values()[(sort.ordinal() + 1) % FarmListing.Sort.values().length];
	}

	public static void toggleFavorites() {
		favoritesOnly = !favoritesOnly;
	}

	/** Every dimension, then each dimension the player has farms in. */
	public static void nextDimension() {
		List<String> dimensions = FarmListing.dimensions(farms);
		int next = dimensions.indexOf(dimension) + 1;
		dimension = next >= dimensions.size() ? "" : dimensions.get(next);
	}

	/** Where the local player stands, for distances. */
	public static FarmListing.Viewer viewer() {
		MinecraftClient client = MinecraftClient.getInstance();
		return client.player == null ? null : new FarmListing.Viewer(Entities.world(client.player).getRegistryKey().getValue().toString(), client.player.getBlockPos());
	}

	/** Places in {@link #farms()} to show for this search, with the current filters and sort. */
	public static List<Integer> shown(String query, Function<FarmLoader.Entry, String> name) {
		if (!dimension.isEmpty() && !FarmListing.dimensions(farms).contains(dimension)) {
			dimension = "";
		}
		return FarmListing.shown(farms, name, query, show, favoritesOnly, dimension, sort, viewer());
	}

	public static int limit() {
		return limit;
	}

	public static boolean received() {
		return received;
	}

	public static long loaded() {
		return farms.stream().filter(entry -> entry.owned() && entry.loaded()).count();
	}

	/**
	 * Asks once per visit to the page, since farms can be finished or taken down while it is closed, and again every
	 * second until the list arrives: the server drops a request over its budget, for example after a window resize.
	 */
	public static void ensure() {
		if (requests.requestFarms(Util.getMeasuringTimeMs(), received)) {
			send("");
		}
	}

	/** Asks for the list before the player opens My Builds, for the table of the screen being opened. */
	public static void prefetch(BlockPos table) {
		if (Platform.clientNetwork().canSend(LoadedFarmsPayload.Request.ID) && requests.requestFarms(Util.getMeasuringTimeMs(), received)) {
			Platform.clientNetwork().send(new LoadedFarmsPayload.Request(table, ""));
		}
	}

	/** Forgets everything the previous world or server sent, when the player leaves it. */
	public static void reset() {
		farms = List.of();
		limit = 0;
		selected = "";
		dimension = "";
		invalidate();
	}

	/** The farm whose page is open, by key, so it stays the same farm when the list is refreshed. */
	public static void select(String key) {
		if (!key.equals(selected)) {
			details = null;
			alerts = null;
			requests.select(key);
		}
		selected = key;
	}

	/** Requests the selected farm's authorized alert page. */
	public static FarmAlertsPayload alerts() {
		return alerts != null && alerts.key().equals(selected) ? alerts : null;
	}

	/** Requests the selected farm's authorized alert page for this opening or selection, again every second until it arrives. */
	public static void ensureAlerts() {
		if (!selected.isEmpty() && Platform.clientNetwork().canSend(FarmAlertsPayload.Request.ID)
				&& requests.requestAlerts(Util.getMeasuringTimeMs(), alerts() != null)) {
			Platform.clientNetwork().send(new FarmAlertsPayload.Request(table(), selected, 0));
		}
	}

	/** Acknowledges exactly the event references the server included in the currently displayed page. */
	public static void acknowledgeAlerts(FarmAlertsPayload payload) {
		if (Platform.clientNetwork().canSend(FarmAlertAckPayload.ID)) {
			Platform.clientNetwork().send(new FarmAlertAckPayload(table(), payload.key(), payload.token(),
					payload.entries().stream().map(FarmAlertsPayload.Entry::eventId).toList()));
		}
	}

	public static int selectedIndex() {
		return FarmListing.indexOfKey(farms, selected);
	}

	public static void invalidate() {
		received = false;
		details = null;
		alerts = null;
		requests.reset();
	}

	public static void toggle(String key) {
		send(key);
	}

	public static void preference(String key, FarmPreferencePayload.Operation operation) {
		if (Platform.clientNetwork().canSend(FarmPreferencePayload.ID)) {
			Platform.clientNetwork().send(new FarmPreferencePayload(table(), key, operation));
		}
	}

	/** Repairs, takes down, or forgets exactly this farm even if the server's list changed since it was drawn. */
	public static void addMobs(BlockPos table, String key, FarmMobs.Mob mob, int count) {
		if (Platform.clientNetwork().canSend(AddFarmMobsPayload.ID)) {
			Platform.clientNetwork().send(new AddFarmMobsPayload(table, key, mob, count));
		}
	}

	public static void feedMobs(BlockPos table, String key, FarmMobs.Mob mob, int count) {
		if (Platform.clientNetwork().canSend(FeedFarmMobsPayload.ID)) {
			Platform.clientNetwork().send(new FeedFarmMobsPayload(table, key, mob, count));
		}
	}

	public static void setAnimal(BlockPos table, String key, FarmMobs.Mob mob) {
		if (Platform.clientNetwork().canSend(SetFarmAnimalPayload.ID)) {
			Platform.clientNetwork().send(new SetFarmAnimalPayload(table, key, mob));
		}
	}

	public static void refuelSmelter(BlockPos table, String key, int maxItems) {
		if (Platform.clientNetwork().canSend(SmelterRefuelPayload.ID)) {
			Platform.clientNetwork().send(new SmelterRefuelPayload(table, key, maxItems));
		}
	}

	public static void woolAction(BlockPos table, String key, WoolFarmActionPayload.Action action, DyeColor color) {
		if (Platform.clientNetwork().canSend(WoolFarmActionPayload.ID)) {
			Platform.clientNetwork().send(new WoolFarmActionPayload(table, key, action, color));
		}
	}

	public static void care(BlockPos table, String key, FarmCarePayload.Action action) {
		if (Platform.clientNetwork().canSend(FarmCarePayload.ID)) {
			Platform.clientNetwork().send(new FarmCarePayload(table, key, action));
		}
	}

	private static void send(String toggle) {
		if (Platform.clientNetwork().canSend(LoadedFarmsPayload.Request.ID)) {
			Platform.clientNetwork().send(new LoadedFarmsPayload.Request(table(), toggle));
		}
	}

	private static BlockPos table() {
		MinecraftClient client = MinecraftClient.getInstance();
		return client.player != null && client.player.currentScreenHandler instanceof DreamTableScreenHandler handler
				? handler.getTablePos() : BlockPos.ORIGIN;
	}

	static final class RequestState {
		/** How long a list request may go unanswered before it is sent again. */
		static final long RETRY_MS = 1000L;
		private boolean farms;
		private long farmsSentAt;
		private String selected = "";
		private boolean details;
		private long detailsSentAt;
		private boolean alerts;
		private long alertsSentAt;
		private boolean refused;

		boolean requestFarms(long nowMs, boolean answered) {
			if (farms && (answered || nowMs - farmsSentAt < RETRY_MS)) {
				return false;
			}
			farms = true;
			farmsSentAt = nowMs;
			return true;
		}

		boolean select(String key) {
			if (selected.equals(key)) {
				return false;
			}
			selected = key;
			details = false;
			alerts = false;
			refused = false;
			return true;
		}

		/** Like {@link #requestFarms}: sent again after {@link #RETRY_MS} while the server's answer has not arrived. */
		boolean requestDetails(long nowMs, boolean answered) {
			if (refused || details && (answered || nowMs - detailsSentAt < RETRY_MS)) {
				return false;
			}
			details = true;
			detailsSentAt = nowMs;
			return true;
		}

		/** The server refused this selection's details or alerts; nothing is asked again until another selection. */
		void refuse() {
			refused = true;
		}

		boolean requestAlerts(long nowMs, boolean answered) {
			if (refused || alerts && (answered || nowMs - alertsSentAt < RETRY_MS)) {
				return false;
			}
			alerts = true;
			alertsSentAt = nowMs;
			return true;
		}

		void reset() {
			farms = false;
			selected = "";
			details = false;
			alerts = false;
			refused = false;
		}
	}
}
