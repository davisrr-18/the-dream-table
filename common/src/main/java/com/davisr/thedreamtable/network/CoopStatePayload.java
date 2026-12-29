package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.DreamTableConfig;
import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.farm.FarmPreferences;
import com.davisr.thedreamtable.farm.FarmProtection;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.CustomPayload;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
//?}
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Snapshot of co-op trust and active trusted-friend builds at the open Dream Table, sent to the viewing player.
 */
public record CoopStatePayload(BlockPos table, boolean enabled, List<PlayerEntry> trusted, List<PlayerEntry> online,
		List<String> trustingYou, List<HelperProject> projects) implements CustomPayload {
	public static final Id<CoopStatePayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "coop_state"));
	static final int MAX_TRUSTED = FarmPreferences.MAX_TRUSTED_PER_PLAYER;
	static final int MAX_ONLINE = 64;
	static final int MAX_TRUSTING = 64;
	static final int MAX_PROJECTS = 32;
	static final int MAX_NAME = 64;
	private static final RequestThrottle THROTTLE = new RequestThrottle(4, RequestThrottle.DEFAULT_WINDOW_TICKS);

	public record PlayerEntry(UUID uuid, String name) {
	}

	public record HelperProject(UUID ownerUuid, String ownerName, String farmId, int remainingItems) {
	}

	public static final PacketCodec<RegistryByteBuf, CoopStatePayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				buf.writeBlockPos(payload.table());
				buf.writeBoolean(payload.enabled());
				writePlayers(buf, payload.trusted());
				writePlayers(buf, payload.online());
				buf.writeVarInt(payload.trustingYou().size());
				for (String name : payload.trustingYou()) {
					buf.writeString(name, MAX_NAME);
				}
				buf.writeVarInt(payload.projects().size());
				for (HelperProject project : payload.projects()) {
					writeUuid(buf, project.ownerUuid());
					buf.writeString(project.ownerName(), MAX_NAME);
					buf.writeString(project.farmId(), LoadedFarmsPayload.MAX_ID);
					buf.writeVarInt(Math.max(0, project.remainingItems()));
				}
			},
			buf -> {
				BlockPos table = buf.readBlockPos();
				boolean enabled = buf.readBoolean();
				List<PlayerEntry> trusted = readPlayers(buf, MAX_TRUSTED);
				List<PlayerEntry> online = readPlayers(buf, MAX_ONLINE);
				int trustingSize = readBounded(buf, MAX_TRUSTING, "trusting");
				List<String> trustingYou = new ArrayList<>(trustingSize);
				for (int index = 0; index < trustingSize; index++) {
					trustingYou.add(buf.readString(MAX_NAME));
				}
				int projectSize = readBounded(buf, MAX_PROJECTS, "projects");
				List<HelperProject> projects = new ArrayList<>(projectSize);
				for (int index = 0; index < projectSize; index++) {
					projects.add(new HelperProject(readUuid(buf), buf.readString(MAX_NAME),
							buf.readString(LoadedFarmsPayload.MAX_ID), buf.readVarInt()));
				}
				return new CoopStatePayload(table, enabled, List.copyOf(trusted), List.copyOf(online),
						List.copyOf(trustingYou), List.copyOf(projects));
			});

	static void writeUuid(RegistryByteBuf buf, UUID uuid) {
		buf.writeLong(uuid.getMostSignificantBits());
		buf.writeLong(uuid.getLeastSignificantBits());
	}

	static UUID readUuid(RegistryByteBuf buf) {
		return new UUID(buf.readLong(), buf.readLong());
	}

	private static void writePlayers(RegistryByteBuf buf, List<PlayerEntry> entries) {
		buf.writeVarInt(entries.size());
		for (PlayerEntry entry : entries) {
			writeUuid(buf, entry.uuid());
			buf.writeString(entry.name(), MAX_NAME);
		}
	}

	private static List<PlayerEntry> readPlayers(RegistryByteBuf buf, int limit) {
		int size = readBounded(buf, limit, "players");
		List<PlayerEntry> entries = new ArrayList<>(size);
		for (int index = 0; index < size; index++) {
			entries.add(new PlayerEntry(readUuid(buf), buf.readString(MAX_NAME)));
		}
		return entries;
	}

	private static int readBounded(RegistryByteBuf buf, int limit, String label) {
		int size = buf.readVarInt();
		if (size < 0 || size > limit) {
			throw new IllegalArgumentException("Invalid co-op " + label + " count: " + size);
		}
		return size;
	}

	public static void register() {
		Platform.network().registerServerToClient(ID, CODEC);
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(Request.ID, Request.CODEC, (payload, player) -> {
			if (!THROTTLE.allow(player.getUuid(), Entities.server(player).getTicks())) {
				return;
			}
			DreamTableBlockEntity table = FarmNetwork.table(player, payload.table());
			if (table != null) {
				send(player, table);
			}
		});
	}

	/** Sends the current co-op snapshot for {@code table} to {@code player}. */
	public static void send(ServerPlayerEntity player, DreamTableBlockEntity table) {
		if (!Platform.network().canSend(player, ID)) {
			return;
		}
		MinecraftServer server = Entities.server(player);
		boolean enabled = DreamTableConfig.trustedPlayersEnabled();
		FarmPreferences preferences = FarmPreferences.of(server);
		UUID self = player.getUuid();
		Set<UUID> trustedIds = preferences.trustedBy(self);
		List<PlayerEntry> trusted = new ArrayList<>();
		for (UUID id : trustedIds) {
			if (trusted.size() >= MAX_TRUSTED) {
				break;
			}
			trusted.add(new PlayerEntry(id, FarmProtection.playerDisplayName(server, id)));
		}
		trusted.sort(Comparator.comparing(PlayerEntry::name, String.CASE_INSENSITIVE_ORDER));

		List<PlayerEntry> online = new ArrayList<>();
		for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
			UUID id = other.getUuid();
			if (!id.equals(self) && !trustedIds.contains(id) && online.size() < MAX_ONLINE) {
				online.add(new PlayerEntry(id, other.getName().getString()));
			}
		}
		online.sort(Comparator.comparing(PlayerEntry::name, String.CASE_INSENSITIVE_ORDER));

		List<String> trustingYou = new ArrayList<>();
		for (UUID ownerId : preferences.ownersTrusting(self)) {
			if (trustingYou.size() >= MAX_TRUSTING) {
				break;
			}
			trustingYou.add(FarmProtection.playerDisplayName(server, ownerId));
		}
		trustingYou.sort(String.CASE_INSENSITIVE_ORDER);

		List<HelperProject> projects = new ArrayList<>();
		if (enabled) {
			for (TableSession session : table.coopProjectsFor(server, self)) {
				if (projects.size() >= MAX_PROJECTS) {
					break;
				}
				projects.add(new HelperProject(session.player(), FarmProtection.playerDisplayName(server, session.player()),
						session.getSelectedFarm(), session.remainingMaterialCount()));
			}
		}
		Platform.network().send(player, new CoopStatePayload(table.getPos(), enabled,
				List.copyOf(trusted), List.copyOf(online), List.copyOf(trustingYou), List.copyOf(projects)));
	}

	/** Refreshes open table views, My Builds list, and tracked farm for both players after a trust change. */
	public static void notifyTrustChanged(MinecraftServer server, UUID ownerUuid, UUID targetUuid) {
		ServerPlayerEntity owner = server.getPlayerManager().getPlayer(ownerUuid);
		if (owner != null) {
			refreshOpenTable(owner);
		}
		ServerPlayerEntity target = server.getPlayerManager().getPlayer(targetUuid);
		if (target != null) {
			FarmNetwork.refresh(target);
			TrackedFarmPayload.sync(target, server);
			refreshOpenTable(target);
		}
	}

	private static void refreshOpenTable(ServerPlayerEntity player) {
		if (player.currentScreenHandler instanceof DreamTableScreenHandler handler) {
			DreamTableBlockEntity table = FarmNetwork.table(player, handler.getTablePos());
			if (table != null) {
				send(player, table);
			}
		}
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}

	/** Requests the co-op snapshot for the open Dream Table. */
	public record Request(BlockPos table) implements CustomPayload {
		public static final Id<Request> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "coop_state_request"));
		public static final PacketCodec<RegistryByteBuf, Request> CODEC = PacketCodec.of(
				(request, buf) -> buf.writeBlockPos(request.table()),
				buf -> new Request(buf.readBlockPos()));

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}
}
