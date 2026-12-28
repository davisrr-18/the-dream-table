package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.ImportedStructures;
import com.davisr.thedreamtable.farm.capture.CaptureAccess;
import com.davisr.thedreamtable.farm.capture.CaptureName;
import com.davisr.thedreamtable.farm.capture.SchematicFiles;
import com.davisr.thedreamtable.platform.Platform;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.command.DefaultPermissions;
*///?}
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
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;

import java.nio.file.Path;
import java.util.List;

/** Renames or deletes a schematic stored inside {@code config/the_dream_table/structures}. Operators and world hosts only. */
public record ManageSchematicPayload(String id, Action action, String newName) implements CustomPayload {
	public enum Action {
		RENAME,
		DELETE
	}

	public static final Id<ManageSchematicPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "manage_schematic"));
	public static final PacketCodec<RegistryByteBuf, ManageSchematicPayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				buf.writeString(payload.id(), 256);
				buf.writeVarInt(payload.action() == Action.DELETE ? 1 : 0);
				buf.writeString(payload.newName(), CaptureName.MAX_LENGTH);
			},
			buf -> new ManageSchematicPayload(
					buf.readString(256),
					buf.readVarInt() == 1 ? Action.DELETE : Action.RENAME,
					buf.readString(CaptureName.MAX_LENGTH)
			)
	);
	private static final RequestThrottle THROTTLE = new RequestThrottle(4, RequestThrottle.DEFAULT_WINDOW_TICKS);

	public static void register() {
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(ID, CODEC, (payload, player) -> {
			MinecraftServer server = Entities.server(player);
			if (!THROTTLE.allow(player.getUuid(), server.getTicks())) {
				return;
			}
			//? if <1.21.11 {
			boolean allowed = CaptureAccess.allowed(player.hasPermissionLevel(CaptureAccess.OPERATOR_LEVEL), server.isHost(player.getGameProfile()));
			//?} else {
			/*boolean allowed = CaptureAccess.allowed(player.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS), server.isHost(player.getPlayerConfigEntry()));
			*///?}
			if (!allowed) {
				TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.schematic_manage.not_allowed"));
				return;
			}
			Path file = FarmTemplates.ownFile(payload.id());
			if (file == null) {
				TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.schematic_manage.not_found"));
				return;
			}
			Path game = Platform.paths().gameDir();
			Path ownFolder = ImportedStructures.ownFolder(game);
			List<Path> folders = ImportedStructures.folders(game, server.getSavePath(WorldSavePath.ROOT));
			SchematicFiles.Result result = payload.action() == Action.DELETE
					? SchematicFiles.delete(ownFolder, file)
					: SchematicFiles.rename(ownFolder, folders, file, payload.newName());
			report(player, payload.action(), result);
			if (result.outcome() == SchematicFiles.Outcome.OK) {
				FarmTemplates.reloadImportsAsync(server, imports -> { }, failure -> { });
			}
		});
	}

	private static void report(ServerPlayerEntity player, Action action, SchematicFiles.Result result) {
		switch (result.outcome()) {
			case OK -> TableNoticePayload.info(player, Text.translatable(
					action == Action.DELETE ? "gui.the_dream_table.schematic_deleted" : "gui.the_dream_table.schematic_renamed", result.fileName()));
			case NOT_FOUND -> TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.schematic_manage.not_found"));
			case BAD_NAME -> TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.capture_problem.bad_name"));
			case EXISTS -> TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.capture_problem.exists"));
			case FAILED -> TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.schematic_manage.failed"));
		}
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
