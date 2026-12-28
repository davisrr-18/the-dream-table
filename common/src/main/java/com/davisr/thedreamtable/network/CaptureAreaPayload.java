package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.DreamTableConfig;
import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.DataFixes;
*///?}
import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.farm.BuildPermission;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.ImportedStructures;
import com.davisr.thedreamtable.farm.capture.AreaCapture;
import com.davisr.thedreamtable.farm.capture.CaptureAccess;
import com.davisr.thedreamtable.farm.capture.CaptureBox;
import com.davisr.thedreamtable.farm.capture.CaptureFiles;
import com.davisr.thedreamtable.farm.capture.CaptureName;
import com.davisr.thedreamtable.farm.capture.CaptureProblem;
import com.davisr.thedreamtable.farm.capture.CaptureTables;
import com.davisr.thedreamtable.platform.Platform;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.command.DefaultPermissions;
*///?}
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.util.math.Box;
//? if <1.21 {
/*import net.minecraft.SharedConstants;
import com.davisr.thedreamtable.network.codec.CustomPayload;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.PacketCodecs;
import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
*///?} elif 1.21.1 {
import net.minecraft.SharedConstants;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
//?} else {
/*import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
*///?}
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.WorldSavePath;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/**
 * Saves the blocks between two corners, picked in the world in capture mode, as a structure file in the mod's own folder so it shows in My
 * Schematics. Only operators and the host of a single-player or LAN world may; the server checks that, the box, the chunks and
 * the name again, and reads the world itself (the client sends no blocks).
 */
public record CaptureAreaPayload(BlockPos table, BlockPos from, BlockPos to, String name) implements CustomPayload {
	public static final Id<CaptureAreaPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "capture_area"));
	public static final PacketCodec<RegistryByteBuf, CaptureAreaPayload> CODEC = PacketCodec.tuple(
			//? if <1.21 {
			/*PacketCodecs.BLOCK_POS, CaptureAreaPayload::table,
			PacketCodecs.BLOCK_POS, CaptureAreaPayload::from,
			PacketCodecs.BLOCK_POS, CaptureAreaPayload::to,
			*///?} else {
			BlockPos.PACKET_CODEC, CaptureAreaPayload::table,
			BlockPos.PACKET_CODEC, CaptureAreaPayload::from,
			BlockPos.PACKET_CODEC, CaptureAreaPayload::to,
			//?}
			PacketCodecs.string(CaptureName.MAX_LENGTH), CaptureAreaPayload::name,
			CaptureAreaPayload::new
	);

	/** The player may stand anywhere a farm can be aimed from, as for {@link CheckPlacementPayload}; the client picks its table by the same number. */
	private static final double MAX_DISTANCE = CaptureTables.MAX_PLAYER_DISTANCE;
	/** One capture reads up to a million cells and writes a file, so a person's one click every two seconds is the most allowed. */
	static final RequestThrottle THROTTLE = new RequestThrottle(1, 40);

	public static void register() {
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(ID, CODEC, (payload, player) -> {
			if (!THROTTLE.allow(player.getUuid(), Entities.server(player).getTicks())) {
				return;
			}
			CaptureProblem problem = handle(player, payload);
			if (problem != null) {
				TableNoticePayload.problem(player, problem.text());
			}
		});
	}

	/** Null when the capture was saved (and told to the player), otherwise why not. */
	private static CaptureProblem handle(ServerPlayerEntity player, CaptureAreaPayload payload) {
		//? if <1.21.11 {
		boolean privileged = CaptureAccess.allowed(player.hasPermissionLevel(CaptureAccess.OPERATOR_LEVEL), player.getServer().isHost(player.getGameProfile()));
		//?} else {
		/*ServerWorld world = player.getEntityWorld();
		MinecraftServer server = world.getServer();
		boolean privileged = CaptureAccess.allowed(player.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS), server.isHost(player.getPlayerConfigEntry()));
		*///?}
		if (!privileged && !DreamTableConfig.captureAreaForAll()) {
			return CaptureProblem.of(CaptureProblem.Kind.NOT_ALLOWED);
		}
		//? if <1.21.11 {
		if (!(player.getWorld() instanceof ServerWorld world)
				|| player.squaredDistanceTo(payload.table().toCenterPos()) > MAX_DISTANCE * MAX_DISTANCE) {
		//?} else {
		/*if (player.squaredDistanceTo(payload.table().toCenterPos()) > MAX_DISTANCE * MAX_DISTANCE) {
		*///?}
			return CaptureProblem.of(CaptureProblem.Kind.TOO_FAR);
		}
		// getWorldChunk answers only for a chunk that is ready now and never waits for one, so the server thread is never held up.
		ServerChunkManager chunks = world.getChunkManager();
		WorldChunk tableChunk = chunks.getWorldChunk(payload.table().getX() >> 4, payload.table().getZ() >> 4);
		if (tableChunk == null || !(tableChunk.getBlockEntity(payload.table()) instanceof DreamTableBlockEntity)) {
			return CaptureProblem.of(CaptureProblem.Kind.TOO_FAR);
		}
		CaptureBox box = CaptureBox.of(payload.from(), payload.to());
		// The size is checked before the reach so a corner a hundred million blocks away is a size problem, not arithmetic.
		//? if <1.21.11 {
		CaptureProblem size = box.sizeProblem(world.getBottomY(), world.getTopY());
		//?} else {
		/*int topY = world.getBottomY() + world.getHeight();
		CaptureProblem size = box.sizeProblem(world.getBottomY(), topY);
		*///?}
		if (size != null) {
			return size;
		}
		if (!box.inReachOf(payload.table())) {
			return CaptureProblem.of(CaptureProblem.Kind.TOO_FAR);
		}
		if (!privileged && (player.isSpectator() || !mayCaptureArea(world, player, box))) {
			return CaptureProblem.of(CaptureProblem.Kind.NOT_ALLOWED);
		}
		//? if <1.21.11 {
		CaptureFiles.Saved saved = AreaCapture.run(box, payload.name(), world.getBottomY(), world.getTopY(),
				SharedConstants.getGameVersion().getSaveVersion().getId(),
		//?} else {
		/*CaptureFiles.Saved saved = AreaCapture.run(box, payload.name(), world.getBottomY(), topY,
				DataFixes.current(),
		*///?}
				(chunkX, chunkZ) -> {
					WorldChunk chunk = chunks.getWorldChunk(chunkX, chunkZ);
					return chunk == null ? null : chunk::getBlockState;
				},
				//? if <1.21 {
				/*() -> world.getEntitiesByType(EntityType.HOPPER_MINECART, new Box(box.min(), box.max().add(1, 1, 1)), Entity::isAlive)
				*///?} elif 1.21.1 {
				() -> world.getEntitiesByType(EntityType.HOPPER_MINECART, Box.enclosing(box.min(), box.max()), Entity::isAlive)
				//?} else {
				/*() -> world.getEntitiesByType(EntityType.HOPPER_MINECART, Box.enclosing(box.min(), box.max()), Entity::isAlive)
				*///?}
						.stream().map(Entities::pos).toList(),
				ImportedStructures.ownFolder(Platform.paths().gameDir()),
				//? if <1.21.11 {
				ImportedStructures.folders(Platform.paths().gameDir(), player.getServer().getSavePath(WorldSavePath.ROOT)));
				//?} else {
				/*ImportedStructures.folders(Platform.paths().gameDir(), server.getSavePath(WorldSavePath.ROOT)));
				*///?}
		if (saved.problem() != null) {
			return saved.problem();
		}
		Text done = Text.translatable("gui.the_dream_table.capture_saved", saved.fileName());
		TableNoticePayload.info(player, done);
		player.sendMessage(done, false);
		// The list is read on the importer's worker; a read already running is followed by the next table open's refresh.
		//? if <1.21.11 {
		FarmTemplates.reloadImportsAsync(player.getServer(), imports -> { }, failure -> { });
		//?} else {
		/*FarmTemplates.reloadImportsAsync(server, imports -> { }, failure -> { });
		*///?}
		return null;
	}

	/** Non-operator capture samples a chunk-spaced horizontal grid (plus outer edges) across the box so protected land cannot hide inside. */
	private static boolean mayCaptureArea(ServerWorld world, ServerPlayerEntity player, CaptureBox box) {
		BlockPos min = box.min();
		BlockPos max = box.max();
		for (int x = min.getX(); ; x = Math.min(x + 16, max.getX())) {
			for (int z = min.getZ(); ; z = Math.min(z + 16, max.getZ())) {
				if (!BuildPermission.canPlace(world, player, new BlockPos(x, min.getY(), z))
						|| (max.getY() != min.getY() && !BuildPermission.canPlace(world, player, new BlockPos(x, max.getY(), z)))) {
					return false;
				}
				if (z == max.getZ()) {
					break;
				}
			}
			if (x == max.getX()) {
				break;
			}
		}
		return true;
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
