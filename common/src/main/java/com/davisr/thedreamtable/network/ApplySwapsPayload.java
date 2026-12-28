package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.CustomPayload;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
//?}
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.LinkedHashMap;
import java.util.Map;

/** Applies a batch of material swaps (a family palette, a saved preset, or a full reset) through the session's normal swap rules. */
public record ApplySwapsPayload(BlockPos table, Map<String, String> swaps, boolean resetFirst) implements CustomPayload {
	public static final Id<ApplySwapsPayload> ID = new Id<>(Ids.of(TheDreamTableMod.MOD_ID, "apply_swaps"));
	private static final int MAX_ENTRIES = FarmTemplate.MAX_SLOTS;
	private static final RequestThrottle THROTTLE = new RequestThrottle(4, RequestThrottle.DEFAULT_WINDOW_TICKS);

	public static final PacketCodec<RegistryByteBuf, ApplySwapsPayload> CODEC = PacketCodec.of(
			(payload, buf) -> {
				buf.writeBlockPos(payload.table());
				buf.writeBoolean(payload.resetFirst());
				int count = Math.min(MAX_ENTRIES, payload.swaps().size());
				buf.writeVarInt(count);
				int written = 0;
				for (Map.Entry<String, String> entry : payload.swaps().entrySet()) {
					if (written++ >= count) {
						break;
					}
					buf.writeString(entry.getKey(), 128);
					buf.writeString(entry.getValue(), 128);
				}
			},
			buf -> {
				BlockPos table = buf.readBlockPos();
				boolean resetFirst = buf.readBoolean();
				int count = Math.max(0, Math.min(MAX_ENTRIES, buf.readVarInt()));
				Map<String, String> swaps = new LinkedHashMap<>();
				for (int i = 0; i < count; i++) {
					swaps.put(buf.readString(128), buf.readString(128));
				}
				return new ApplySwapsPayload(table, Map.copyOf(swaps), resetFirst);
			}
	);

	public static void register() {
		THROTTLE.forgetOnDisconnect();
		Platform.network().registerClientToServer(ID, CODEC, (payload, player) -> {
			if (!THROTTLE.allow(player.getUuid(), Entities.server(player).getTicks()) || player.isSpectator()) {
				return;
			}
			DreamTableBlockEntity blockEntity = FarmNetwork.table(player, payload.table());
			if (blockEntity == null) {
				return;
			}
			TableSession session = blockEntity.payloadSession(player);
			Map<Item, Item> resolved = resolve(payload.swaps());
			int changed = session.applySwaps(resolved, payload.resetFirst(), player);
			if (changed > 0) {
				TableNoticePayload.info(player, payload.resetFirst() && resolved.isEmpty()
						? Text.translatable("gui.the_dream_table.swaps_reset", changed)
						: Text.translatable("gui.the_dream_table.swaps_applied", changed));
			} else {
				TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.swaps_none"));
			}
		});
	}

	public static Map<String, String> encodeItems(Map<Item, Item> swaps) {
		Map<String, String> encoded = new LinkedHashMap<>();
		for (Map.Entry<Item, Item> entry : swaps.entrySet()) {
			encoded.put(Registries.ITEM.getId(entry.getKey()).toString(), Registries.ITEM.getId(entry.getValue()).toString());
		}
		return encoded;
	}

	private static Map<Item, Item> resolve(Map<String, String> raw) {
		Map<Item, Item> out = new LinkedHashMap<>();
		for (Map.Entry<String, String> entry : raw.entrySet()) {
			Identifier from = Identifier.tryParse(entry.getKey());
			Identifier to = Identifier.tryParse(entry.getValue());
			if (from == null || to == null || !Registries.ITEM.containsId(from) || !Registries.ITEM.containsId(to)) {
				continue;
			}
			Item fromItem = Registries.ITEM.get(from);
			Item toItem = Registries.ITEM.get(to);
			if (fromItem != Items.AIR && toItem != Items.AIR) {
				out.put(fromItem, toItem);
			}
		}
		return out;
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
