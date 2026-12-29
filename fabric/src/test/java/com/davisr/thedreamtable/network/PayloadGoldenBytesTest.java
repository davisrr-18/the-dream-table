package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmMobs;
import com.davisr.thedreamtable.farm.ImportNote;
import com.davisr.thedreamtable.farm.ImportedStructures;
import io.netty.buffer.ByteBufUtil;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
import com.davisr.thedreamtable.network.codec.PacketCodec;
import com.davisr.thedreamtable.network.codec.CustomPayload;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
//?}
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The bytes every payload writes, frozen: a client and a server of different mod versions must keep reading each other. Each sample is
 * non-trivial (negative coordinates, several list entries, every enum), encodes to the hex below and decodes back equal. A change to
 * one of these constants is a protocol change and needs {@link NetworkProtocol} to move with it. Text and NBT are encoded by the game,
 * so those constants differ between Minecraft versions.
 */
class PayloadGoldenBytesTest {
	private static final BlockPos TABLE = new BlockPos(-1234, 64, 5678);
	private static final BlockPos ANCHOR = new BlockPos(30000000, -60, -30000000);
	private static final String KEY = "minecraft:overworld|10000000-0000-0000-0000-000000000001";
	private static final String TOKEN = "token-0123456789abcdef";

	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	private static <T extends CustomPayload> void golden(String expected, PacketCodec<RegistryByteBuf, T> codec, T payload) {
		assertEquals(expected, ByteBufUtil.hexDump(PayloadCodecsTest.roundTrip(codec, payload)));
	}

	@Test
	void sessionRequestAndSyncKeepTheirBytes() {
		golden(
				"fffecb800162e040",
				RequestSessionPayload.CODEC, new RequestSessionPayload(TABLE));
		NbtCompound session = new NbtCompound();
		session.putString("SelectedFarm", "sugarcane");
		session.putInt("Page", 3);
		session.putLong("Stamp", -9_000_000_000L);
		session.putByte("Flag", (byte) 1);
		session.putLongArray("PlacedSteps", new long[] {5L, -1L});
		NbtList queue = new NbtList();
		queue.add(NbtString.of("bamboo"));
		session.put("Queue", queue);
		golden(
				//? if <1.21 {
				/*"fffecb800162e0400a000008000c53656c65637465644661726d0009737567617263616e650400055374616d70fffffffde78ee6000300045061676500000003010004466c6167010c000b506c616365645374657073000000020000000000000005ffffffffffffffff09000551756575650800000001000662616d626f6f00",
				*///?} else {
				"fffecb800162e0400a08000c53656c65637465644661726d0009737567617263616e650400055374616d70fffffffde78ee6000300045061676500000003010004466c6167010c000b506c616365645374657073000000020000000000000005ffffffffffffffff09000551756575650800000001000662616d626f6f00",
				//?}
				SessionSyncPayload.CODEC, new SessionSyncPayload(TABLE, session));
	}

	@Test
	void placementPayloadsKeepTheirBytes() {
		golden(
				"fffecb800162e0407270e02363c80fc40501",
				PlaceFarmPayload.CODEC, new PlaceFarmPayload(TABLE, ANCHOR, Direction.EAST, true));
		golden(
				"fffecb800162e0407270e02363c80fc40400",
				QueueFarmPayload.CODEC, new QueueFarmPayload(TABLE, ANCHOR, Direction.WEST, false));
		golden(
				"fffecb800162e0407270e02363c80fc4020100",
				CheckPlacementPayload.CODEC, new CheckPlacementPayload(TABLE, ANCHOR, Direction.NORTH, true, false));
		golden(
				"fffecb800162e0407270e02363c80fc403011d6775692e7468655f647265616d5f7461626c652e746f6f5f636c6f736525",
				PlacementResultPayload.CODEC, new PlacementResultPayload(TABLE, ANCHOR, Direction.SOUTH, true, "gui.the_dream_table.too_close", 37));
		golden(
				"fffecb800162e0407270e02363c80fc4fffffec000009000096d795f6661726d5f32",
				CaptureAreaPayload.CODEC, new CaptureAreaPayload(TABLE, ANCHOR, new BlockPos(-5, 0, 9), "my_farm_2"));
	}

	@Test
	void areaPayloadsKeepTheirBytes() {
		golden(
				"02fffffff60000003cffffffec00000005000000500000000f0100000064ffffffc0000000c800000083ffffffd8000000e700",
				FarmAreasPayload.CODEC, new FarmAreasPayload(List.of(
						new FarmAreasPayload.Area(-10, 60, -20, 5, 80, 15, true),
						new FarmAreasPayload.Area(100, -64, 200, 131, -40, 231, false))));
		golden(
				"00",
				FarmAreasPayload.CODEC, new FarmAreasPayload(List.of()));
		golden(
				"01",
				FarmAreasPayload.WatchAreasPayload.CODEC, new FarmAreasPayload.WatchAreasPayload(true));
		golden(
				"00",
				FarmAreasPayload.WatchAreasPayload.CODEC, new FarmAreasPayload.WatchAreasPayload(false));
	}

	@Test
	void farmActionPayloadsKeepTheirBytes() {
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303100",
				FarmCarePayload.CODEC, new FarmCarePayload(TABLE, KEY, FarmCarePayload.Action.REPAIR));
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303101",
				FarmCarePayload.CODEC, new FarmCarePayload(TABLE, KEY, FarmCarePayload.Action.TAKE_DOWN));
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303102",
				FarmCarePayload.CODEC, new FarmCarePayload(TABLE, KEY, FarmCarePayload.Action.FORGET));
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303100",
				FarmPreferencePayload.CODEC, new FarmPreferencePayload(TABLE, KEY, FarmPreferencePayload.Operation.FAVORITE));
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303101",
				FarmPreferencePayload.CODEC, new FarmPreferencePayload(TABLE, KEY, FarmPreferencePayload.Operation.UNFAVORITE));
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303102",
				FarmPreferencePayload.CODEC, new FarmPreferencePayload(TABLE, KEY, FarmPreferencePayload.Operation.TRACK));
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303103",
				FarmPreferencePayload.CODEC, new FarmPreferencePayload(TABLE, KEY, FarmPreferencePayload.Operation.UNTRACK));
		golden(
				"386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d3030303030303030303030310000",
				FarmActionResultPayload.CODEC, new FarmActionResultPayload(KEY, FarmActionResultPayload.Action.DETAILS, FarmActionResultPayload.Result.SUCCESS));
		golden(
				"386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d3030303030303030303030310605",
				FarmActionResultPayload.CODEC, new FarmActionResultPayload(KEY, FarmActionResultPayload.Action.KEEP_LOADED, FarmActionResultPayload.Result.INVALID_INPUT));
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303105",
				SetFarmAnimalPayload.CODEC, new SetFarmAnimalPayload(TABLE, KEY, FarmMobs.Mob.SHEEP));
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d3030303030303030303030318001",
				SmelterRefuelPayload.CODEC, new SmelterRefuelPayload(TABLE, KEY, 128));
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d3030303030303030303030310109",
				WoolFarmActionPayload.CODEC, new WoolFarmActionPayload(TABLE, KEY, WoolFarmActionPayload.Action.DYE_SHEEP, net.minecraft.util.DyeColor.CYAN));
		java.util.UUID friend = java.util.UUID.fromString("20000000-0000-0000-0000-000000000002");
		golden(
				"fffecb800162e040",
				CoopStatePayload.Request.CODEC, new CoopStatePayload.Request(TABLE));
		golden(
				"fffecb800162e0402000000000000000000000000000000201",
				CoopTrustPayload.CODEC, new CoopTrustPayload(TABLE, friend, true));
		golden(
				"fffecb800162e04020000000000000000000000000000002",
				CoopDeliverPayload.CODEC, new CoopDeliverPayload(TABLE, friend));
		golden(
				"fffecb800162e04001012000000000000000000000000000000204416c657800010444617669012000000000000000000000000000000204416c65780d737461727465725f686f75736578",
				CoopStatePayload.CODEC, new CoopStatePayload(TABLE, true,
						List.of(new CoopStatePayload.PlayerEntry(friend, "Alex")),
						List.of(),
						List.of("Davi"),
						List.of(new CoopStatePayload.HelperProject(friend, "Alex", "starter_house", 120))));
	}

	@Test
	void alertPayloadsKeepTheirBytes() {
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d3030303030303030303030319601",
				FarmAlertsPayload.Request.CODEC, new FarmAlertsPayload.Request(TABLE, KEY, 150));
		golden(
				"386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303116746f6b656e2d303132333435363738396162636465660207105245504149525f434f4d504c455445440180d095ffbc310080f092cbdd080c53544f524147455f46554c4c400001",
				FarmAlertsPayload.CODEC, new FarmAlertsPayload(KEY, TOKEN, List.of(
						new FarmAlertsPayload.Entry(7L, "REPAIR_COMPLETED", 1, 1_700_000_000_000L, false),
						new FarmAlertsPayload.Entry(300_000_000_000L, "STORAGE_FULL", 64, 0L, true))));
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303116746f6b656e2d30313233343536373839616263646566030780f092cbdd08808080808020",
				FarmAlertAckPayload.CODEC, new FarmAlertAckPayload(TABLE, KEY, TOKEN, List.of(7L, 300_000_000_000L, 1L << 40)));
	}

	@Test
	void farmListPayloadsKeepTheirBytes() {
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d303030303030303030303031",
				LoadedFarmsPayload.Request.CODEC, new LoadedFarmsPayload.Request(TABLE, KEY));
		FarmLoader.Entry plain = new FarmLoader.Entry(KEY, "sugarcane", "", "", "minecraft:overworld", new BlockPos(-5, 64, 9),
				false, false, false, false, 0, FarmLoader.UNKNOWN, true, FarmLoader.UNKNOWN);
		FarmLoader.Entry full = new FarmLoader.Entry("minecraft:the_nether|20000000-0000-0000-0000-000000000002", "nbt:big", "saved:nbt:big@abc", "Gold",
				"minecraft:the_nether", new BlockPos(100, 32, -300), true, true, true, true, 3, 12, false, 40, 2, FarmMobs.Mob.COW);
		golden(
				"02386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303109737567617263616e650000136d696e6563726166743a6f766572776f726c64fffffec0000090400000000000000100000000396d696e6563726166743a7468655f6e65746865727c32303030303030302d303030302d303030302d303030302d303030303030303030303032076e62743a6269671173617665643a6e62743a6269674061626304476f6c64146d696e6563726166743a7468655f6e65746865720000193fffed402001010101030d00290203636f770008",
				LoadedFarmsPayload.CODEC, new LoadedFarmsPayload(List.of(plain, full), 8));
		golden(
				"0000",
				LoadedFarmsPayload.CODEC, new LoadedFarmsPayload(List.of(), 0));
		golden(
				"09737567617263616e65074d792063616e65136d696e6563726166743a6f766572776f726c64fffffec00000904000",
				TrackedFarmPayload.CODEC, new TrackedFarmPayload("sugarcane", "My cane", "minecraft:overworld", new BlockPos(-5, 64, 9)));
		golden(
				"06616e696d616c00136d696e6563726166743a6f766572776f726c64fffffec00000904003706967",
				TrackedFarmPayload.CODEC, new TrackedFarmPayload("animal", "", "minecraft:overworld", new BlockPos(-5, 64, 9), FarmMobs.Mob.PIG));
		golden(
				"000000000000000000000000",
				TrackedFarmPayload.CODEC, TrackedFarmPayload.NONE);
	}

	@Test
	void farmDetailsPayloadsKeepTheirBytes() {
		golden(
				"fffecb800162e040386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d303030303030303030303031",
				FarmDetailsPayload.Request.CODEC, new FarmDetailsPayload.Request(TABLE, KEY));
		golden(
				"386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d30303030303030303030303101c0c407c0843d0ce12102146d696e6563726166743a73756761725f63616e65a08d06106d696e6563726166743a62616d626f6fa0b7011203010f6d696e6563726166743a73746f6e65f0a20403146d696e6563726166743a73756761725f63616e65a8460f6d696e6563726166743a706170657278106d696e6563726166743a737472696e67075f02060400000000",
				FarmDetailsPayload.CODEC, new FarmDetailsPayload(KEY, true, 123_456, 1_000_000, 12, 4_321,
						List.of("minecraft:sugar_cane", "minecraft:bamboo"), List.of(100_000, 23_456), 18, 3,
						List.of("minecraft:stone"), List.of(70_000), List.of("minecraft:sugar_cane", "minecraft:paper", "minecraft:string"),
						List.of(9_000, 120, 7), 95, List.of(6, 0), List.of(4, 0)));
		golden(
				"386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d3030303030303030303030310000000000000000000000000000",
				FarmDetailsPayload.CODEC, new FarmDetailsPayload(KEY, false, 0, 0, 0, 0, List.of(), List.of(), 0, 0, List.of(), List.of(), List.of(), List.of(), 0, List.of(), List.of()));
		golden(
				"386d696e6563726166743a6f766572776f726c647c31303030303030302d303030302d303030302d303030302d3030303030303030303030310000000000000000000000000104068001801b20010506",
				FarmDetailsPayload.CODEC, new FarmDetailsPayload(KEY, false, 0, 0, 0, 0, List.of(), List.of(), 0, 0, List.of(), List.of(), List.of(), List.of(), 0, List.of(), List.of(),
						true, 4, 6, 128, 3456, 32, true, 5, 6));
	}

	@Test
	void schematicPayloadsKeepTheirBytes() {
		golden(
				"0c6e62743a6269675f6661726d",
				ServerSchematicsPayload.Request.CODEC, new ServerSchematicsPayload.Request("nbt:big_farm"));
		NbtCompound data = new NbtCompound();
		data.putString("Name", "big_farm");
		data.putInt("Size", 70_000);
		data.putLongArray("Blocks", new long[] {1L, -2L, 3L << 40});
		NbtCompound inner = new NbtCompound();
		inner.putBoolean("Mirrored", true);
		inner.putDouble("Scale", 0.5);
		data.put("Inner", inner);
		golden(
				//? if <1.21 {
				/*"0c6e62743a6269675f6661726dfbd095ffbc310a00000c0006426c6f636b73000000030000000000000001fffffffffffffffe000003000000000003000453697a65000111700a0005496e6e65720100084d6972726f726564010600055363616c653fe0000000000000000800044e616d6500086269675f6661726d00",
				*///?} else {
				"0c6e62743a6269675f6661726dfbd095ffbc310a0c0006426c6f636b73000000030000000000000001fffffffffffffffe000003000000000003000453697a65000111700a0005496e6e65720100084d6972726f726564010600055363616c653fe0000000000000000800044e616d6500086269675f6661726d00",
				//?}
				ServerSchematicsPayload.Farm.CODEC, new ServerSchematicsPayload.Farm("nbt:big_farm", 1_700_000_000_123L, data));
		ServerSchematicsPayload.Entry big = new ServerSchematicsPayload.Entry("nbt:big_farm", "minecraft:sugar_cane", "Big farm", 70_000, 1_700_000_000_123L,
				List.of(new ImportNote(ImportNote.Kind.UNKNOWN_BLOCKS, 2, List.of("mod:a", "mod:b")),
						new ImportNote(ImportNote.Kind.CREATIVE_ONLY, 5, List.of("minecraft:bedrock"))));
		ServerSchematicsPayload.Entry saved = new ServerSchematicsPayload.Entry("saved:a#1", "minecraft:bamboo", "", 0, 0L, List.of());
		golden(
				"020c6e62743a6269675f6661726d146d696e6563726166743a73756761725f63616e6508426967206661726df0a204fbd095ffbc31020e554e4b4e4f574e5f424c4f434b530202056d6f643a61056d6f643a620d43524541544956455f4f4e4c590501116d696e6563726166743a626564726f636b000973617665643a612331106d696e6563726166743a62616d626f6f0000000000020662726f6b656e08544f4f5f5749444588270005656d70747905454d505459000000",
				ServerSchematicsPayload.CODEC, new ServerSchematicsPayload(List.of(big, saved),
						List.of(new ImportedStructures.Rejected("broken", ImportNote.of(ImportNote.Kind.TOO_WIDE, 5000)),
								new ImportedStructures.Rejected("empty", ImportNote.of(ImportNote.Kind.EMPTY)))));
		golden(
				"000000",
				ServerSchematicsPayload.CODEC, new ServerSchematicsPayload(List.of(), List.of()));
	}

	@Test
	void tableNoticePayloadsKeepTheirBytes() {
		golden(
				//? if <1.21 {
				/*"3b7b227472616e736c617465223a226775692e7468655f647265616d5f7461626c652e64656c697665726564222c2277697468223a5b223132225d7d00",
				*///?} else {
				"0a090004776974680800000001000231320800097472616e736c617465001d6775692e7468655f647265616d5f7461626c652e64656c6976657265640000",
				//?}
				TableNoticePayload.CODEC, new TableNoticePayload(Text.translatable("gui.the_dream_table.delivered", "12"), TableNoticePayload.Severity.INFO));
		golden(
				//? if <1.21 {
				/*"177b2274657874223a224f7574206f66207265616368227d01",
				*///?} else {
				"08000c4f7574206f6620726561636801",
				//?}
				TableNoticePayload.CODEC, new TableNoticePayload(Text.literal("Out of reach"), TableNoticePayload.Severity.PROBLEM));
	}
}
