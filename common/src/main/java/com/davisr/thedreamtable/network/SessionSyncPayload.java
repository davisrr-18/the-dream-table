package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.platform.Platform;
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
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** A player's own session at a table, sent only to that player. Other players' sessions never reach a client. */
public record SessionSyncPayload(BlockPos table, NbtCompound session) implements CustomPayload {
	//? if <1.21 {
	/*public static final Id<SessionSyncPayload> ID = new Id<>(new Identifier(TheDreamTableMod.MOD_ID, "session_sync"));
	*///?} else {
	public static final Id<SessionSyncPayload> ID = new Id<>(Identifier.of(TheDreamTableMod.MOD_ID, "session_sync"));
	//?}
	public static final PacketCodec<RegistryByteBuf, SessionSyncPayload> CODEC = PacketCodec.tuple(
			//? if <1.21 {
			/*PacketCodecs.BLOCK_POS, SessionSyncPayload::table,
			*///?} else {
			BlockPos.PACKET_CODEC, SessionSyncPayload::table,
			//?}
			PacketCodecs.NBT_COMPOUND, SessionSyncPayload::session,
			SessionSyncPayload::new
	);

	public static void register() {
		Platform.network().registerServerToClient(ID, CODEC);
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
