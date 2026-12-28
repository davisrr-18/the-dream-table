package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.DreamTableConfig;
import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.ImportNote;
import com.davisr.thedreamtable.farm.ImportedStructures;
import com.davisr.thedreamtable.farm.TemplateCodec;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.NbtCompound;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.PacketCodecs;
import com.davisr.thedreamtable.network.codec.CustomPayload;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
//?}
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The server's My Schematics list, sent when a player opens a table, so a client on another computer shows the
 * server's files rather than its own, with their warnings and the files that can't be used. The farms themselves
 * follow on request, one at a time, as {@link Farm}.
 */
public record ServerSchematicsPayload(List<Entry> schematics, List<ImportedStructures.Rejected> rejected, boolean captureForAll) implements CustomPayload {
	public ServerSchematicsPayload(List<Entry> schematics, List<ImportedStructures.Rejected> rejected) {
		this(schematics, rejected, false);
	}

	public static final Id<ServerSchematicsPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "server_schematics"));
	private static final int MAX_SCHEMATICS = 1024;
	private static final AtomicBoolean WARNED = new AtomicBoolean();

	private static final int MAX_NOTES = 8;
	/** Each request encodes a whole farm; a client fetches one per farm it draws, so this is far above a person's use. */
	private static final RequestThrottle REQUESTS = new RequestThrottle(20, RequestThrottle.DEFAULT_WINDOW_TICKS);

	/** One schematic: its id, icon, display name, block count, file version, warnings and whether it sits in the mod's own folder. */
	public record Entry(String id, String icon, String name, int steps, long version, List<ImportNote> notes, boolean manageable) {
		public Entry(String id, String icon, String name, int steps, long version, List<ImportNote> notes) {
			this(id, icon, name, steps, version, notes, false);
		}

		private static final PacketCodec<RegistryByteBuf, Entry> CODEC = PacketCodec.of(
				(entry, buf) -> {
					PacketCodecs.STRING.encode(buf, entry.id());
					PacketCodecs.STRING.encode(buf, entry.icon());
					PacketCodecs.STRING.encode(buf, entry.name());
					PacketCodecs.VAR_INT.encode(buf, entry.steps());
					PacketCodecs.VAR_LONG.encode(buf, entry.version());
					ImportNote.CODEC.collect(PacketCodecs.toList(MAX_NOTES)).encode(buf, entry.notes());
					buf.writeBoolean(entry.manageable());
				},
				buf -> new Entry(
						PacketCodecs.STRING.decode(buf),
						PacketCodecs.STRING.decode(buf),
						PacketCodecs.STRING.decode(buf),
						PacketCodecs.VAR_INT.decode(buf),
						PacketCodecs.VAR_LONG.decode(buf),
						ImportNote.CODEC.collect(PacketCodecs.toList(MAX_NOTES)).decode(buf),
						buf.readBoolean()
				)
		);
	}

	private static final PacketCodec<RegistryByteBuf, ImportedStructures.Rejected> REJECTED = PacketCodec.tuple(
			PacketCodecs.STRING, ImportedStructures.Rejected::name,
			ImportNote.CODEC, ImportedStructures.Rejected::reason,
			ImportedStructures.Rejected::new
	);

	public static final PacketCodec<RegistryByteBuf, ServerSchematicsPayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				Entry.CODEC.collect(PacketCodecs.toList(MAX_SCHEMATICS)).encode(buf, payload.schematics());
				REJECTED.collect(PacketCodecs.toList(MAX_SCHEMATICS)).encode(buf, payload.rejected());
				buf.writeBoolean(payload.captureForAll());
			},
			buf -> new ServerSchematicsPayload(
					Entry.CODEC.collect(PacketCodecs.toList(MAX_SCHEMATICS)).decode(buf),
					REJECTED.collect(PacketCodecs.toList(MAX_SCHEMATICS)).decode(buf),
					buf.readBoolean()
			)
	);

	public static void register() {
		Platform.network().registerServerToClient(ID, CODEC);
		Platform.network().registerServerToClient(Farm.ID, Farm.CODEC);
		REQUESTS.forgetOnDisconnect();
		Platform.serverEvents().onPlayerJoin((player, server) -> send(player));
		Platform.network().registerClientToServer(Request.ID, Request.CODEC, (payload, player) -> {
			if (!REQUESTS.allow(player.getUuid(), Entities.server(player).getTicks())) {
				return;
			}
			if (!FarmTemplates.isImported(payload.id()) && !FarmTemplates.isSaved(payload.id())) {
				return;
			}
			// The version is read first: a file edited in between only makes the client see an older tag and ask again.
			long version = FarmTemplates.version(payload.id());
			FarmTemplate template = FarmTemplates.get(payload.id());
			if (template != null) {
				Platform.network().send(player, new Farm(payload.id(), version, TemplateCodec.encode(template)));
			}
		});
	}

	/**
	 * Sends the current list to every player with a Dream Table open. A table open sends the last list that was read, so
	 * when a background read finds new or edited files, the players already looking at the list get it here. Each entry's
	 * file version comes from the same list swap, so a client never pairs an old version with a new file.
	 */
	public static void sendToOpenTables(MinecraftServer server) {
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			if (player.currentScreenHandler instanceof DreamTableScreenHandler) {
				send(player);
			}
		}
	}

	public static void send(ServerPlayerEntity player) {
		List<Entry> entries = new ArrayList<>();
		if (FarmTemplates.imported().size() > DreamTableScreenHandler.MAX_SCHEMES) {
			TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.schematics_capped", DreamTableScreenHandler.MAX_SCHEMES));
		}
		for (FarmOption option : DreamTableScreenHandler.firstSchemes(FarmTemplates.imported())) {
			String name = option.literalName() == null ? option.id() : option.literalName();
			List<ImportNote> notes = FarmTemplates.notes(option.id());
			entries.add(new Entry(option.id(), Registries.ITEM.getId(option.icon()).toString(), name, Math.max(0, FarmTemplates.stepCount(option.id())), FarmTemplates.version(option.id()),
					notes.subList(0, Math.min(MAX_NOTES, notes.size())), FarmTemplates.isManageable(option.id())));
		}
		List<ImportedStructures.Rejected> rejected = FarmTemplates.rejected();
		Platform.network().send(player, encodable(entries, List.copyOf(rejected.subList(0, Math.min(MAX_SCHEMATICS, rejected.size()))),
				DreamTableConfig.captureAreaForAll(),
				//? if <1.21 {
				/*player.getWorld().getRegistryManager()));
				*///?} else {
				player.getRegistryManager()));
				//?}
	}

	static ServerSchematicsPayload encodable(List<Entry> entries, List<ImportedStructures.Rejected> rejected, DynamicRegistryManager registries) {
		return encodable(entries, rejected, false, registries);
	}

	/**
	 * The list as it can be written to the wire. A list that fails to encode would fail again on every table open and keep
	 * the whole screen from opening, so it falls back to the same schematics without their notes, then to an empty list,
	 * and says so once in the log.
	 */
	static ServerSchematicsPayload encodable(List<Entry> entries, List<ImportedStructures.Rejected> rejected, boolean captureForAll, DynamicRegistryManager registries) {
		ServerSchematicsPayload full = new ServerSchematicsPayload(entries, rejected, captureForAll);
		if (encodes(full, registries)) {
			return full;
		}
		if (WARNED.compareAndSet(false, true)) {
			TheDreamTableMod.LOGGER.warn("The schematic list could not be encoded; sending it without the notes about each file");
		}
		ServerSchematicsPayload bare = new ServerSchematicsPayload(
				entries.stream().map(entry -> new Entry(entry.id(), entry.icon(), entry.name(), entry.steps(), entry.version(), List.of(), entry.manageable())).toList(),
				rejected.stream().map(file -> new ImportedStructures.Rejected(file.name(), ImportNote.of(file.reason().kind()))).toList(),
				captureForAll);
		return encodes(bare, registries) ? bare : new ServerSchematicsPayload(List.of(), List.of(), captureForAll);
	}

	private static boolean encodes(ServerSchematicsPayload payload, DynamicRegistryManager registries) {
		RegistryByteBuf trial = new RegistryByteBuf(Unpooled.buffer(), registries);
		try {
			CODEC.encode(trial, payload);
			return true;
		} catch (RuntimeException failure) {
			return false;
		} finally {
			trial.release();
		}
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}

	/** A client asking for one of the server's schematics it needs to draw. */
	public record Request(String id) implements CustomPayload {
		public static final Id<Request> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "schematic_request"));
		public static final PacketCodec<RegistryByteBuf, Request> CODEC = PacketCodec.tuple(
				PacketCodecs.STRING, Request::id,
				Request::new
		);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** One of the server's schematics, encoded by {@link TemplateCodec}, with the file version it was read at (0 for a saved design). */
	public record Farm(String id, long version, NbtCompound data) implements CustomPayload {
		public static final Id<Farm> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "schematic_farm"));
		public static final PacketCodec<RegistryByteBuf, Farm> CODEC = PacketCodec.tuple(
				PacketCodecs.STRING, Farm::id,
				PacketCodecs.VAR_LONG, Farm::version,
				PacketCodecs.NBT_COMPOUND, Farm::data,
				Farm::new
		);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}
}
