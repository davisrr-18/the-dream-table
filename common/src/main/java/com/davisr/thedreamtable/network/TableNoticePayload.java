package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.platform.Platform;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.PacketCodecs;
import com.davisr.thedreamtable.network.codec.CustomPayload;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
//?}
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
//? if <1.21 {
//?} else {
import net.minecraft.text.TextCodecs;
//?}
import net.minecraft.util.Identifier;

/**
 * A short message for the table notice shown at the top of the screen. The server sends it where it used to use the
 * action bar; a client that cannot receive it gets the action bar line as before.
 */
public record TableNoticePayload(Text text, Severity severity) implements CustomPayload {
	//? if <1.21 {
	/*public static final Id<TableNoticePayload> ID = new Id<>(new Identifier(TheDreamTableMod.MOD_ID, "table_notice"));
	*///?} else {
	public static final Id<TableNoticePayload> ID = new Id<>(Identifier.of(TheDreamTableMod.MOD_ID, "table_notice"));
	//?}
	public static final PacketCodec<RegistryByteBuf, TableNoticePayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				//? if <1.21 {
				/*PacketCodecs.TEXT.encode(buf, payload.text());
				*///?} else {
				TextCodecs.REGISTRY_PACKET_CODEC.encode(buf, payload.text());
				//?}
				buf.writeEnumConstant(payload.severity());
			},
			//? if <1.21 {
			/*buf -> new TableNoticePayload(PacketCodecs.TEXT.decode(buf), buf.readEnumConstant(Severity.class)));
			*///?} else {
			buf -> new TableNoticePayload(TextCodecs.REGISTRY_PACKET_CODEC.decode(buf), buf.readEnumConstant(Severity.class)));
			//?}

	/** INFO is plain information or success; PROBLEM is a refusal, warning or alert and is drawn in red. */
	public enum Severity {
		INFO, PROBLEM
	}

	public static void register() {
		Platform.network().registerServerToClient(ID, CODEC);
	}

	/** Shows the notice to the player, or falls back to the action bar when their client cannot receive it. */
	public static void send(ServerPlayerEntity player, Text text, Severity severity) {
		// A fake player (a mod's bot) has no connection: there is nobody to show the notice to, and the action bar fallback would fail on it.
		if (player != null && player.networkHandler == null) {
			return;
		}
		if (Platform.network().canSend(player, ID)) {
			Platform.network().send(player, new TableNoticePayload(text, severity));
		} else {
			player.sendMessage(text, true);
		}
	}

	public static void info(ServerPlayerEntity player, Text text) {
		send(player, text, Severity.INFO);
	}

	public static void problem(ServerPlayerEntity player, Text text) {
		send(player, text, Severity.PROBLEM);
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
