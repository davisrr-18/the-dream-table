package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.block.entity.FarmCare;
import com.davisr.thedreamtable.farm.FarmAreas;
import com.davisr.thedreamtable.farm.FarmAction;
import com.davisr.thedreamtable.farm.FarmDirectory;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.farm.FarmProduction;
import com.davisr.thedreamtable.farm.FarmSmelter;
import com.davisr.thedreamtable.farm.FarmStorage;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.FarmWool;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.CustomPayload;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
//?}
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * One finished farm's storage, size and condition for its My Farms page: items stored against the room there is, how
 * many chests and barrels, the items held, most first, the farm's block count, and, for a repair, the blocks missing,
 * those the player changed, and the items the missing ones take.
 * Item counts travel apart from the items, since a total can be far above a stack. The farm's production is the items it
 * gains per hour (up to eight, most first) and the minutes the server has watched it for.
 */
public record FarmDetailsPayload(String key, boolean loaded, int stored, int capacity, int containers, int blocks, List<String> items, List<Integer> counts,
		int missing, int changed, List<String> needs, List<Integer> needCounts, List<String> production, List<Integer> perHour, int productionMinutes,
		List<Integer> mobCounts, List<Integer> readyCounts,
		boolean hasSmelter, int furnacesLit, int furnacesTotal, int fuelItems, int fuelCapacity, int inputItems,
		boolean hasWool, int dispensersReady, int dispensersTotal)
		implements CustomPayload {
	public FarmDetailsPayload(String key, boolean loaded, int stored, int capacity, int containers, int blocks, List<String> items, List<Integer> counts,
			int missing, int changed, List<String> needs, List<Integer> needCounts, List<String> production, List<Integer> perHour, int productionMinutes,
			List<Integer> mobCounts, List<Integer> readyCounts) {
		this(key, loaded, stored, capacity, containers, blocks, items, counts, missing, changed, needs, needCounts,
				production, perHour, productionMinutes, mobCounts, readyCounts,
				false, 0, 0, 0, 0, 0, false, 0, 0);
	}

	public static final Id<FarmDetailsPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "farm_details"));
	private static final int SHOWN_ITEMS = 8;
	private static final int MAX_MOBS = FarmMobs.Mob.values().length;
	/**
	 * Each accepted request scans one farm's storage and presence. A page asks once per selection, so four a second is far
	 * above a person's use. The answer is not cached: a repeat right after a change, like a repair, must
	 * see the change.
	 */
	static final int BUDGET = 4;
	private static final RequestThrottle THROTTLE = new RequestThrottle(BUDGET, RequestThrottle.DEFAULT_WINDOW_TICKS);

	public static final PacketCodec<RegistryByteBuf, FarmDetailsPayload> CODEC = PacketCodec.of(
			(details, buf) -> {
				buf.writeString(details.key(), 256);
				buf.writeBoolean(details.loaded());
				buf.writeVarInt(details.stored());
				buf.writeVarInt(details.capacity());
				buf.writeVarInt(details.containers());
				buf.writeVarInt(details.blocks());
				writeItems(buf, details.items(), details.counts());
				buf.writeVarInt(details.missing());
				buf.writeVarInt(details.changed());
				writeItems(buf, details.needs(), details.needCounts());
				writeItems(buf, details.production(), details.perHour());
				buf.writeVarInt(details.productionMinutes());
				writeMobCounts(buf, details.mobCounts(), details.readyCounts());
				buf.writeBoolean(details.hasSmelter());
				if (details.hasSmelter()) {
					buf.writeVarInt(details.furnacesLit());
					buf.writeVarInt(details.furnacesTotal());
					buf.writeVarInt(details.fuelItems());
					buf.writeVarInt(details.fuelCapacity());
					buf.writeVarInt(details.inputItems());
				}
				buf.writeBoolean(details.hasWool());
				if (details.hasWool()) {
					buf.writeVarInt(details.dispensersReady());
					buf.writeVarInt(details.dispensersTotal());
				}
			},
			buf -> {
				String key = buf.readString(256);
				boolean loaded = buf.readBoolean();
				int stored = buf.readVarInt();
				int capacity = buf.readVarInt();
				int containers = buf.readVarInt();
				int blocks = buf.readVarInt();
				List<String> items = new ArrayList<>();
				List<Integer> counts = new ArrayList<>();
				readItems(buf, items, counts);
				int missing = buf.readVarInt();
				int changed = buf.readVarInt();
				List<String> needs = new ArrayList<>();
				List<Integer> needCounts = new ArrayList<>();
				readItems(buf, needs, needCounts);
				List<String> production = new ArrayList<>();
				List<Integer> perHour = new ArrayList<>();
				readItems(buf, production, perHour);
				int productionMinutes = buf.readVarInt();
				List<Integer> mobCounts = new ArrayList<>();
				List<Integer> readyCounts = new ArrayList<>();
				readMobCounts(buf, mobCounts, readyCounts);
				boolean hasSmelter = buf.readBoolean();
				int furnacesLit = hasSmelter ? buf.readVarInt() : 0;
				int furnacesTotal = hasSmelter ? buf.readVarInt() : 0;
				int fuelItems = hasSmelter ? buf.readVarInt() : 0;
				int fuelCapacity = hasSmelter ? buf.readVarInt() : 0;
				int inputItems = hasSmelter ? buf.readVarInt() : 0;
				boolean hasWool = buf.readBoolean();
				int dispensersReady = hasWool ? buf.readVarInt() : 0;
				int dispensersTotal = hasWool ? buf.readVarInt() : 0;
				return new FarmDetailsPayload(key, loaded, stored, capacity, containers, blocks, items, counts, missing, changed, needs, needCounts,
						production, perHour, productionMinutes, mobCounts, readyCounts,
						hasSmelter, furnacesLit, furnacesTotal, fuelItems, fuelCapacity, inputItems,
						hasWool, dispensersReady, dispensersTotal);
			});

	private static void writeMobCounts(RegistryByteBuf buf, List<Integer> mobCounts, List<Integer> readyCounts) {
		buf.writeVarInt(mobCounts.size());
		for (int index = 0; index < mobCounts.size(); index++) {
			buf.writeVarInt(mobCounts.get(index));
			buf.writeVarInt(readyCounts.get(index));
		}
	}

	private static void readMobCounts(RegistryByteBuf buf, List<Integer> mobCounts, List<Integer> readyCounts) {
		int size = buf.readVarInt();
		if (size < 0 || size > MAX_MOBS) {
			throw new IllegalArgumentException("Invalid farm detail mob count: " + size);
		}
		for (int index = 0; index < size; index++) {
			mobCounts.add(buf.readVarInt());
			readyCounts.add(buf.readVarInt());
		}
	}

	private static void writeItems(RegistryByteBuf buf, List<String> items, List<Integer> counts) {
		buf.writeVarInt(items.size());
		for (int index = 0; index < items.size(); index++) {
			buf.writeString(items.get(index), 256);
			buf.writeVarInt(counts.get(index));
		}
	}

	private static void readItems(RegistryByteBuf buf, List<String> items, List<Integer> counts) {
		int size = buf.readVarInt();
		if (size < 0 || size > SHOWN_ITEMS) {
			throw new IllegalArgumentException("Invalid farm detail item count: " + size);
		}
		for (int index = 0; index < size; index++) {
			items.add(buf.readString(256));
			counts.add(buf.readVarInt());
		}
	}

	public static void register() {
		Platform.network().registerServerToClient(ID, CODEC);
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(Request.ID, Request.CODEC, (payload, player) -> {
			if (!THROTTLE.allow(player.getUuid(), Entities.server(player).getTicks())) {
				return;
			}
			FarmNetwork.Checked checked = FarmNetwork.authorize(player, payload.table(), payload.key(), FarmAction.VIEW,
					FarmActionResultPayload.Action.DETAILS);
			if (checked != null) {
				send(player, checked);
			}
		});
	}

	/** Missing is {@link FarmLoader#UNKNOWN} while part of the farm is unloaded. */
	static void send(ServerPlayerEntity player, FarmNetwork.Checked checked) {
		FarmDirectory.Located farm = checked.farm();
		String key = farm.key().externalForm();
			FarmTemplate template = farm.farm().layout();
			FarmStorage.Contents contents = template == null ? null : FarmStorage.contents(farm.world(), template, farm.farm().site());
			List<String> items = new ArrayList<>();
			List<Integer> counts = new ArrayList<>();
			if (contents != null) {
				for (ItemStack stack : contents.items().subList(0, Math.min(SHOWN_ITEMS, contents.items().size()))) {
					items.add(Registries.ITEM.getId(stack.getItem()).toString());
					counts.add(stack.getCount());
				}
			}
			int blocks = template == null ? 0 : template.steps().size();
			int missing = FarmLoader.UNKNOWN;
			int changed = 0;
			List<String> needs = new ArrayList<>();
			List<Integer> needCounts = new ArrayList<>();
			if (template != null) {
				FarmAreas.Presence presence = FarmAreas.presence(farm.world(), template, farm.farm().site(), farm.farm().swaps());
				if (!presence.unloaded()) {
					missing = presence.missing();
					changed = presence.changed();
					presence.needs().entrySet().stream()
							.sorted(Map.Entry.<Item, Integer>comparingByValue().reversed())
							.limit(SHOWN_ITEMS)
							.forEach(need -> {
								needs.add(Registries.ITEM.getId(need.getKey()).toString());
								needCounts.add(need.getValue());
							});
				}
			}
			List<String> production = new ArrayList<>();
			List<Integer> perHour = new ArrayList<>();
			int productionMinutes = 0;
			FarmProduction measured = FarmAreas.of(farm.world()).production(farm.farm().instanceId()).orElse(null);
			if (measured != null) {
				productionMinutes = measured.observedMinutes();
				for (FarmProduction.Rate rate : measured.perHour()) {
					production.add(rate.item());
					perHour.add(rate.perHour());
				}
			}
			List<Integer> mobCounts = new ArrayList<>();
			List<Integer> readyCounts = new ArrayList<>();
			if (template != null) {
				List<FarmMobs.Mob> mobs = FarmMobs.of(FarmTemplates.baseId(template.id()));
				if (!mobs.isEmpty()) {
					if (missing == FarmLoader.UNKNOWN || !FarmCare.mobsLoaded(farm.world(), template, farm.farm().site())) {
						for (int index = 0; index < mobs.size(); index++) {
							mobCounts.add(FarmLoader.UNKNOWN);
							readyCounts.add(FarmLoader.UNKNOWN);
						}
					} else {
						for (FarmMobs.Mob mob : mobs) {
							mobCounts.add(FarmCare.countMobs(farm.world(), template, farm.farm().site(), farm.farm().instanceId(), mob));
							readyCounts.add(mob.canFeed() ? FarmCare.readyToFeed(farm.world(), template, farm.farm().site(), farm.farm().instanceId(), mob).size() : 0);
						}
					}
				}
			}
			FarmSmelter.Status smelter = template == null ? FarmSmelter.Status.NONE : FarmSmelter.read(farm.world(), template, farm.farm().site());
			FarmWool.Status wool = template == null ? FarmWool.Status.NONE : FarmWool.read(farm.world(), template, farm.farm().site());
			Platform.network().send(player, contents == null
					? new FarmDetailsPayload(key, false, 0, 0, 0, blocks, items, counts, missing, changed, needs, needCounts, production, perHour, productionMinutes,
							mobCounts, readyCounts,
							smelter.present(), smelter.lit(), smelter.total(), smelter.fuelItems(), smelter.fuelCapacity(), smelter.inputItems(),
							wool.present(), wool.dispensersReady(), wool.dispensersTotal())
					: new FarmDetailsPayload(key, true, contents.stored(), contents.capacity(), contents.containers(), blocks, items, counts, missing, changed,
							needs, needCounts, production, perHour, productionMinutes, mobCounts, readyCounts,
							smelter.present(), smelter.lit(), smelter.total(), smelter.fuelItems(), smelter.fuelCapacity(), smelter.inputItems(),
							wool.present(), wool.dispensersReady(), wool.dispensersTotal()));
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}

	/** Asks for one farm's details while its My Farms page is open. */
	public record Request(BlockPos table, String key) implements CustomPayload {
		public static final Id<Request> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "farm_details_request"));
		public static final PacketCodec<RegistryByteBuf, Request> CODEC = PacketCodec.of(
				(request, buf) -> {
					buf.writeBlockPos(request.table());
					buf.writeString(request.key(), 256);
				},
				buf -> new Request(buf.readBlockPos(), buf.readString(256)));

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}
}
