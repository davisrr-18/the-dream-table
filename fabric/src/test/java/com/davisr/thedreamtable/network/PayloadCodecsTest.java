package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.capture.CaptureName;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.NbtCompound;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.CustomPayload;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
//?}
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Wire formats of the payloads whose codecs need no world: they must read back what they wrote, byte for byte. */
class PayloadCodecsTest {
	private static final BlockPos TABLE = new BlockPos(1, 2, 3);
	private static final String KEY = "minecraft:overworld|10000000-0000-0000-0000-000000000001";

	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	static <T extends CustomPayload> byte[] roundTrip(PacketCodec<RegistryByteBuf, T> codec, T payload) {
		RegistryByteBuf out = new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
		codec.encode(out, payload);
		byte[] bytes = ByteBufUtil.getBytes(out);
		RegistryByteBuf in = new RegistryByteBuf(Unpooled.wrappedBuffer(bytes), DynamicRegistryManager.EMPTY);
		assertEquals(payload, codec.decode(in));
		assertEquals(0, in.readableBytes());
		return bytes;
	}

	@Test
	void blockPosPayloadsKeepTheirLayout() {
		assertEquals("0000004000003002", ByteBufUtil.hexDump(roundTrip(RequestSessionPayload.CODEC, new RequestSessionPayload(TABLE))));
	}

	@Test
	void watchAreasIsOneBoolean() {
		assertEquals("01", ByteBufUtil.hexDump(roundTrip(FarmAreasPayload.WatchAreasPayload.CODEC, new FarmAreasPayload.WatchAreasPayload(true))));
		assertEquals("00", ByteBufUtil.hexDump(roundTrip(FarmAreasPayload.WatchAreasPayload.CODEC, new FarmAreasPayload.WatchAreasPayload(false))));
	}

	@Test
	void farmAreasListsSixIntsAndAFlagPerArea() {
		byte[] bytes = roundTrip(FarmAreasPayload.CODEC, new FarmAreasPayload(List.of(new FarmAreasPayload.Area(1, 2, 3, 4, 5, 6, true))));
		assertEquals(1 + 6 * 4 + 1, bytes.length);
	}

	@Test
	void trackedFarmRoundTripsWithAndWithoutAFarm() {
		roundTrip(TrackedFarmPayload.CODEC, new TrackedFarmPayload("the_dream_table:sugar_cane", "My cane", "minecraft:overworld", new BlockPos(-5, 64, 9)));
		roundTrip(TrackedFarmPayload.CODEC, new TrackedFarmPayload("animal", "", "minecraft:overworld", new BlockPos(-5, 64, 9), com.davisr.thedreamtable.farm.FarmMobs.Mob.COW));
		roundTrip(TrackedFarmPayload.CODEC, TrackedFarmPayload.NONE);
	}

	@Test
	void schematicFarmReplyCarriesTheFileVersion() {
		NbtCompound data = new NbtCompound();
		data.putString("Name", "x");
		roundTrip(ServerSchematicsPayload.Farm.CODEC, new ServerSchematicsPayload.Farm("nbt:a", 1_700_000_000_123L, data));
		roundTrip(ServerSchematicsPayload.Farm.CODEC, new ServerSchematicsPayload.Farm("saved:a#1", 0L, data));
	}

	@Test
	void placementPayloadsRoundTrip() {
		roundTrip(PlaceFarmPayload.CODEC, new PlaceFarmPayload(TABLE, new BlockPos(4, 5, 6), Direction.EAST, true));
		roundTrip(QueueFarmPayload.CODEC, new QueueFarmPayload(TABLE, new BlockPos(4, 5, 6), Direction.WEST, false));
		roundTrip(CheckPlacementPayload.CODEC, new CheckPlacementPayload(TABLE, new BlockPos(4, 5, 6), Direction.NORTH, true, false));
		roundTrip(PlacementResultPayload.CODEC, new PlacementResultPayload(TABLE, new BlockPos(4, 5, 6), Direction.SOUTH, true, "problem", 3));
	}

	@Test
	void captureAreaRoundTripsAndBoundsTheNameOnRead() {
		roundTrip(CaptureAreaPayload.CODEC, new CaptureAreaPayload(TABLE, new BlockPos(4, 5, 6), new BlockPos(-40, 0, 90), "my_farm"));
		roundTrip(CaptureAreaPayload.CODEC, new CaptureAreaPayload(TABLE, TABLE, TABLE, "a".repeat(CaptureName.MAX_LENGTH)));

		RegistryByteBuf long65 = new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
		//? if <1.21 {
		/*long65.writeBlockPos(TABLE);
		long65.writeBlockPos(TABLE);
		long65.writeBlockPos(TABLE);
		*///?} else {
		BlockPos.PACKET_CODEC.encode(long65, TABLE);
		BlockPos.PACKET_CODEC.encode(long65, TABLE);
		BlockPos.PACKET_CODEC.encode(long65, TABLE);
		//?}
		long65.writeString("a".repeat(CaptureName.MAX_LENGTH + 1));
		assertThrows(RuntimeException.class, () -> CaptureAreaPayload.CODEC.decode(long65), "a name past the limit must not decode");
	}

	@Test
	void farmActionPayloadsRoundTrip() {
		roundTrip(FarmCarePayload.CODEC, new FarmCarePayload(TABLE, KEY, FarmCarePayload.Action.TAKE_DOWN));
		roundTrip(AddFarmMobsPayload.CODEC, new AddFarmMobsPayload(TABLE, KEY, com.davisr.thedreamtable.farm.FarmMobs.Mob.PIG, 8));
		roundTrip(FeedFarmMobsPayload.CODEC, new FeedFarmMobsPayload(TABLE, KEY, com.davisr.thedreamtable.farm.FarmMobs.Mob.COW, 4));
		roundTrip(SetFarmAnimalPayload.CODEC, new SetFarmAnimalPayload(TABLE, KEY, com.davisr.thedreamtable.farm.FarmMobs.Mob.SHEEP));
		roundTrip(SmelterRefuelPayload.CODEC, new SmelterRefuelPayload(TABLE, KEY, 128));
		roundTrip(WoolFarmActionPayload.CODEC, new WoolFarmActionPayload(TABLE, KEY, WoolFarmActionPayload.Action.REFILL_SHEARS, net.minecraft.util.DyeColor.WHITE));
		roundTrip(WoolFarmActionPayload.CODEC, new WoolFarmActionPayload(TABLE, KEY, WoolFarmActionPayload.Action.DYE_SHEEP, net.minecraft.util.DyeColor.CYAN));
		roundTrip(FarmDetailsPayload.CODEC, new FarmDetailsPayload(KEY, true, 10, 100, 2, 50, List.of(), List.of(), 0, 0,
				List.of(), List.of(), List.of(), List.of(), 0, List.of(), List.of(),
				true, 4, 6, 128, 3456, 32, true, 5, 6));
		roundTrip(FarmActionResultPayload.CODEC, new FarmActionResultPayload(KEY, FarmActionResultPayload.Action.KEEP_LOADED,
				FarmActionResultPayload.Result.LIMIT_REACHED));
		UUID friend = UUID.fromString("20000000-0000-0000-0000-000000000002");
		roundTrip(CoopStatePayload.Request.CODEC, new CoopStatePayload.Request(TABLE));
		roundTrip(CoopTrustPayload.CODEC, new CoopTrustPayload(TABLE, friend, true));
		roundTrip(CoopDeliverPayload.CODEC, new CoopDeliverPayload(TABLE, friend));
		roundTrip(CoopStatePayload.CODEC, new CoopStatePayload(TABLE, true,
				List.of(new CoopStatePayload.PlayerEntry(friend, "Alex")),
				List.of(new CoopStatePayload.PlayerEntry(UUID.fromString("30000000-0000-0000-0000-000000000003"), "Steve")),
				List.of("Davi"),
				List.of(new CoopStatePayload.HelperProject(friend, "Alex", "starter_house", 120))));

		// Reject out-of-bounds trusted count on decode.
		RegistryByteBuf oversized = new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
		oversized.writeBlockPos(TABLE);
		oversized.writeBoolean(true);
		oversized.writeVarInt(CoopStatePayload.MAX_TRUSTED + 1);
		assertThrows(IllegalArgumentException.class, () -> CoopStatePayload.CODEC.decode(oversized));
	}

	@Test
	void tableNoticeRoundTripsItsTextAndSeverity() {
		roundTrip(TableNoticePayload.CODEC, new TableNoticePayload(Text.translatable("gui.the_dream_table.break_warning"), TableNoticePayload.Severity.PROBLEM));
		roundTrip(TableNoticePayload.CODEC, new TableNoticePayload(Text.translatable("gui.the_dream_table.delivered", "12"), TableNoticePayload.Severity.INFO));
		byte[] problem = roundTrip(TableNoticePayload.CODEC, new TableNoticePayload(Text.literal("x"), TableNoticePayload.Severity.PROBLEM));
		byte[] info = roundTrip(TableNoticePayload.CODEC, new TableNoticePayload(Text.literal("x"), TableNoticePayload.Severity.INFO));
		assertEquals(problem.length, info.length);
		assertEquals(1, problem[problem.length - 1] - info[info.length - 1], "severity is the last byte, as the enum ordinal");
	}

	private static FarmLoader.Entry entry(String layoutId) {
		return new FarmLoader.Entry(KEY, "nbt:big", layoutId, "", "minecraft:overworld", TABLE, false, false, false, false, 0, 0, true, 0);
	}

	@Test
	void layoutIdsUpToTheOldLimitKeepTheirBytesAndLongerOnesNowFit() {
		String old = "a".repeat(256);
		RegistryByteBuf expected = new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
		expected.writeString(old, 256);
		RegistryByteBuf actual = new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
		actual.writeString(old, LoadedFarmsPayload.MAX_ID);
		assertEquals(ByteBufUtil.hexDump(expected), ByteBufUtil.hexDump(actual));

		roundTrip(LoadedFarmsPayload.CODEC, new LoadedFarmsPayload(List.of(entry(old)), 3));
		FarmLoader.Entry alerted = entry(old);
		roundTrip(LoadedFarmsPayload.CODEC, new LoadedFarmsPayload(List.of(new FarmLoader.Entry(alerted.key(), alerted.farmId(), alerted.layoutId(), "", alerted.dimension(),
				alerted.where(), false, false, false, false, 0, 0, true, 0, 2, com.davisr.thedreamtable.farm.FarmMobs.Mob.PIG, "Alex")), 3));
		roundTrip(LoadedFarmsPayload.CODEC, new LoadedFarmsPayload(List.of(entry("saved:nbt:" + "b".repeat(300) + "@" + UUID.randomUUID())), 3));
	}

	@Test
	void sessionSyncCarriesTheSessionCompound() {
		NbtCompound session = new NbtCompound();
		session.putInt("Page", 2);
		roundTrip(SessionSyncPayload.CODEC, new SessionSyncPayload(TABLE, session));
	}
}
