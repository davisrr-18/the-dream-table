package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.FarmOptions;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The build queue: what a session saves of it, how an old or damaged save reads, when the next entry starts and which spots it blocks. */
class SessionQueueTest {
	private static final UUID PLAYER = UUID.fromString("10000000-0000-0000-0000-000000000002");
	private static final Identifier OVERWORLD = Identifier.of("minecraft", "overworld");
	private static final Identifier NETHER = Identifier.of("minecraft", "the_nether");
	/** Read after the game's registries are loaded, which the farm options need. */
	private static String CANE;

	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
		CANE = FarmOptions.SUGAR_CANE.id();
	}

	private static TableSession session() {
		return new TableSession(null, PLAYER);
	}

	private static NbtCompound entry(String farm, int x, Map<Item, Item> swaps) {
		return SessionQueue.entry(farm, new AimedSpot(new BlockPos(x, 64, 0), Direction.EAST, x % 2 == 0, OVERWORLD), swaps);
	}

	private static NbtList entries(int count) {
		NbtList list = new NbtList();
		for (int index = 0; index < count; index++) {
			list.add(entry(CANE, index * 100, Map.of()));
		}
		return list;
	}

	@Test
	void theNextEntryStartsOnlyWhenTheBuildIsRecordedAndTheOwnerIsOnline() {
		assertTrue(SessionQueue.shouldStartNext(true, true, false, true, false));
		assertFalse(SessionQueue.shouldStartNext(false, true, false, true, false), "a build still running");
		assertFalse(SessionQueue.shouldStartNext(true, false, false, true, false), "finished but not recorded yet");
		assertFalse(SessionQueue.shouldStartNext(true, true, true, true, false), "nothing queued");
		assertFalse(SessionQueue.shouldStartNext(true, true, false, false, false), "owner away");
		assertFalse(SessionQueue.shouldStartNext(true, true, false, true, true), "a finished repair is not the queue's farm");
	}

	/** A queue alone does not block restoring a kept project, and the restored project keeps its own line first, within the cap. */
	@Test
	void aQueueOnlySessionHoldsNoProjectAndWaitsBehindARestoredOne() {
		NbtCompound savedQueue = new NbtCompound();
		savedQueue.put("Queue", entries(5));
		TableSession current = session();
		current.read(savedQueue, null);
		assertFalse(current.isEmpty());
		assertFalse(current.hasProject());
		NbtCompound withFarm = new NbtCompound();
		withFarm.putString("SelectedFarm", CANE);
		TableSession farm = session();
		farm.read(withFarm, null);
		assertTrue(farm.hasProject());

		NbtCompound keptNbt = new NbtCompound();
		NbtList kept = new NbtList();
		for (int index = 0; index < 5; index++) {
			kept.add(entry(FarmOptions.CROP.id(), 1000 + index, Map.of()));
		}
		keptNbt.put("Queue", kept);
		TableSession restored = session();
		restored.read(keptNbt, null);
		restored.queueBehind(current);
		assertEquals(SessionQueue.MAX, restored.queuedFarms().size());
		NbtCompound written = new NbtCompound();
		restored.write(written, null);
		//? if <1.21.11 {
		NbtList merged = written.getList("Queue", 10);
		assertEquals(kept.getCompound(0), merged.getCompound(0), "the project's own queue stays first");
		assertEquals(kept.getCompound(4), merged.getCompound(4));
		assertEquals(entries(5).getCompound(0), merged.getCompound(5), "then the current queue, cut at the cap");
		//?} else {
		/*NbtList merged = written.getListOrEmpty("Queue");
		assertEquals(kept.getCompoundOrEmpty(0), merged.getCompoundOrEmpty(0), "the project's own queue stays first");
		assertEquals(kept.getCompoundOrEmpty(4), merged.getCompoundOrEmpty(4));
		assertEquals(entries(5).getCompoundOrEmpty(0), merged.getCompoundOrEmpty(5), "then the current queue, cut at the cap");
		*///?}
	}

	@Test
	void aSessionSavedBeforeTheQueueReadsEmptyAndWritesNoQueue() {
		NbtCompound old = new NbtCompound();
		old.putString("SelectedFarm", CANE);
		old.putInt("Page", 1);
		TableSession read = session();
		read.read(old, null);
		assertTrue(read.queuedFarms().isEmpty());
		NbtCompound written = new NbtCompound();
		read.write(written, null);
		assertFalse(written.contains("Queue"));
	}

	@Test
	void aQueueKeepsOrderAndContentThroughASaveAndLoad() {
		Map<Item, Item> swaps = Map.of(Items.OAK_PLANKS, Items.SPRUCE_PLANKS);
		NbtCompound saved = new NbtCompound();
		NbtList list = new NbtList();
		list.add(entry(FarmOptions.CROP.id(), 10, Map.of()));
		list.add(entry(CANE, 20, swaps));
		list.add(entry(FarmOptions.BAMBOO.id(), 30, Map.of()));
		saved.put("Queue", list);
		TableSession first = session();
		first.read(saved, null);
		NbtCompound written = new NbtCompound();
		first.write(written, null);
		TableSession back = session();
		back.read(written, null);
		assertEquals(List.of(FarmOptions.CROP.id(), CANE, FarmOptions.BAMBOO.id()), back.queuedFarms());
		//? if <1.21.11 {
		assertEquals(list, written.getList("Queue", 10));
		NbtCompound second = written.getList("Queue", 10).getCompound(1);
		//?} else {
		/*assertEquals(list, written.getListOrEmpty("Queue"));
		NbtCompound second = written.getListOrEmpty("Queue").getCompoundOrEmpty(1);
		*///?}
		assertEquals(swaps, MaterialLedger.readSwaps(second));
		//? if <1.21.11 {
		assertEquals(AimedSpot.fromNbt(list.getCompound(1).getCompound("Aim")), AimedSpot.fromNbt(second.getCompound("Aim")));
		//?} else {
		/*assertEquals(AimedSpot.fromNbt(list.getCompoundOrEmpty(1).getCompoundOrEmpty("Aim")), AimedSpot.fromNbt(second.getCompoundOrEmpty("Aim")));
		*///?}
	}

	@Test
	void aSavedQueueLongerThanTheCapReadsAsTheFirstEight() {
		NbtCompound saved = new NbtCompound();
		saved.put("Queue", entries(13));
		TableSession read = session();
		read.read(saved, null);
		assertEquals(SessionQueue.MAX, read.queuedFarms().size());
		NbtCompound written = new NbtCompound();
		read.write(written, null);
		//? if <1.21.11 {
		assertEquals(SessionQueue.MAX, written.getList("Queue", 10).size());
		assertEquals(entries(SessionQueue.MAX), written.getList("Queue", 10), "the first eight stay, in order");
		//?} else {
		/*assertEquals(SessionQueue.MAX, written.getListOrEmpty("Queue").size());
		assertEquals(entries(SessionQueue.MAX), written.getListOrEmpty("Queue"), "the first eight stay, in order");
		*///?}
	}

	@Test
	void entriesThatAreNotCompoundsAreSkippedAndExtraKeysDropped() {
		NbtCompound strings = new NbtCompound();
		NbtList names = new NbtList();
		names.add(NbtString.of("not a plan"));
		strings.put("Queue", names);
		TableSession read = session();
		read.read(strings, null);
		assertTrue(read.queuedFarms().isEmpty());

		NbtCompound extra = entry(CANE, 5, Map.of());
		extra.putString("Junk", "x".repeat(1000));
		NbtCompound saved = new NbtCompound();
		NbtList list = new NbtList();
		list.add(extra);
		saved.put("Queue", list);
		read.read(saved, null);
		NbtCompound written = new NbtCompound();
		read.write(written, null);
		//? if <1.21.11 {
		assertFalse(written.getList("Queue", 10).getCompound(0).contains("Junk"));
		//?} else {
		/*assertFalse(written.getListOrEmpty("Queue").getCompoundOrEmpty(0).contains("Junk"));
		*///?}
		assertEquals(List.of(CANE), read.queuedFarms());
	}

	/** A queue alone is the player's plan: the session is saved, and a broken table keeps it as a project. */
	@Test
	void aQueueOnlySessionIsNotEmptyAndParksAsAProject() {
		TableSession empty = session();
		assertTrue(empty.isEmpty());
		assertEquals(TableSession.ParkKind.NOTHING, empty.parkKind());

		NbtCompound saved = new NbtCompound();
		saved.put("Queue", entries(1));
		TableSession queued = session();
		queued.read(saved, null);
		assertFalse(queued.isEmpty());
		assertEquals(TableSession.ParkKind.PROJECT, queued.parkKind());
	}

	/** The owner's copy keeps no swaps or aim, only the name and where the farm would stand; an unresolvable entry sends no box. */
	@Test
	void theClientCopyCarriesTheFarmNamesAndEachResolvableFootprint() {
		NbtList list = mixedQueue();
		NbtCompound saved = new NbtCompound();
		saved.put("Queue", list);
		TableSession read = session();
		read.read(saved, null);
		//? if <1.21.11 {
		NbtList copy = read.writeForClient().getList("Queue", 10);
		//?} else {
		/*NbtList copy = read.writeForClient().getListOrEmpty("Queue");
		*///?}
		assertEquals(3, copy.size());
		//? if <1.21.11 {
		assertEquals(Set.of("SelectedFarm", "Dimension", "Box"), copy.getCompound(0).getKeys());
		assertEquals(OVERWORLD.toString(), copy.getCompound(0).getString("Dimension"));
		Box expected = SessionQueue.footprint(list.getCompound(0), OVERWORLD);
		//?} else {
		/*assertEquals(Set.of("SelectedFarm", "Dimension", "Box"), copy.getCompoundOrEmpty(0).getKeys());
		assertEquals(OVERWORLD.toString(), copy.getCompoundOrEmpty(0).getString("Dimension", ""));
		Box expected = SessionQueue.footprint(list.getCompoundOrEmpty(0), OVERWORLD);
		*///?}
		assertNotNull(expected);
		assertArrayEquals(new int[] {(int) expected.minX, (int) expected.minY, (int) expected.minZ, (int) expected.maxX, (int) expected.maxY, (int) expected.maxZ},
				//? if <1.21.11 {
				copy.getCompound(0).getIntArray("Box"));
		assertEquals(Set.of("SelectedFarm"), copy.getCompound(1).getKeys(), "an unknown farm sends no box");
		assertEquals(NETHER.toString(), copy.getCompound(2).getString("Dimension"), "a farm queued in another world still carries its own");
				//?} else {
				/*copy.getCompoundOrEmpty(0).getIntArray("Box").orElseThrow());
		assertEquals(Set.of("SelectedFarm"), copy.getCompoundOrEmpty(1).getKeys(), "an unknown farm sends no box");
		assertEquals(NETHER.toString(), copy.getCompoundOrEmpty(2).getString("Dimension", ""), "a farm queued in another world still carries its own");
				*///?}
		assertFalse(session().writeForClient().contains("Queue"));
	}

	/** The client reads the boxes into its own list only: they are never saved, and a damaged box is ignored. */
	@Test
	void theClientReadsTheBoxesWithoutKeepingThemInTheSave() {
		NbtList list = mixedQueue();
		NbtCompound saved = new NbtCompound();
		saved.put("Queue", list);
		TableSession server = session();
		server.read(saved, null);
		assertTrue(server.queuedAreas().isEmpty(), "a saved queue carries no boxes");

		NbtCompound copy = server.writeForClient();
		TableSession client = session();
		client.read(copy, null);
		assertEquals(3, client.queuedFarms().size());
		//? if <1.21.11 {
		assertEquals(List.of(new SessionQueue.Area(OVERWORLD, SessionQueue.footprint(list.getCompound(0), OVERWORLD)),
				new SessionQueue.Area(NETHER, SessionQueue.footprint(list.getCompound(2), NETHER))), client.queuedAreas());
		//?} else {
		/*assertEquals(List.of(new SessionQueue.Area(OVERWORLD, SessionQueue.footprint(list.getCompoundOrEmpty(0), OVERWORLD)),
				new SessionQueue.Area(NETHER, SessionQueue.footprint(list.getCompoundOrEmpty(2), NETHER))), client.queuedAreas());
		*///?}
		NbtCompound resaved = new NbtCompound();
		client.write(resaved, null);
		//? if <1.21.11 {
		assertTrue(Set.of("SelectedFarm", "Swaps", "Aim").containsAll(resaved.getList("Queue", 10).getCompound(0).getKeys()), "no Dimension or Box is saved");
		//?} else {
		/*assertTrue(Set.of("SelectedFarm", "Swaps", "Aim").containsAll(resaved.getListOrEmpty("Queue").getCompoundOrEmpty(0).getKeys()), "no Dimension or Box is saved");
		*///?}

		//? if <1.21.11 {
		copy.getList("Queue", 10).getCompound(0).putIntArray("Box", new int[] {1, 2, 3});
		//?} else {
		/*copy.getListOrEmpty("Queue").getCompoundOrEmpty(0).putIntArray("Box", new int[] {1, 2, 3});
		*///?}
		TableSession damaged = session();
		damaged.read(copy, null);
		assertEquals(1, damaged.queuedAreas().size(), "a box of the wrong length is dropped, the farm name stays");
		assertEquals(3, damaged.queuedFarms().size());
	}

	private static NbtList mixedQueue() {
		NbtList list = new NbtList();
		list.add(entry(CANE, 100, Map.of()));
		list.add(entry("the_dream_table:gone", 200, Map.of()));
		list.add(SessionQueue.entry(CANE, new AimedSpot(new BlockPos(300, 64, 0), Direction.SOUTH, false, NETHER), Map.of()));
		return list;
	}

	@Test
	void theQueueHoldsEightAndPopsInOrder() {
		SessionQueue queue = new SessionQueue();
		for (int index = 0; index < SessionQueue.MAX; index++) {
			assertFalse(queue.full());
			queue.add(entry(CANE, index, Map.of()));
		}
		assertTrue(queue.full());
		assertEquals(entry(CANE, 0, Map.of()), queue.pop());
		assertFalse(queue.full());
		assertEquals(SessionQueue.MAX - 1, queue.size());
		queue.clear();
		assertNull(queue.pop());
	}

	/** Queued spots reserve nothing, but the player's own queue refuses a spot that would overlap it, in the same world only. */
	@Test
	void aSpotOverlapsOnlyAQueuedFarmInTheSameWorld() {
		SessionQueue queue = new SessionQueue();
		NbtCompound queued = entry(CANE, 100, Map.of());
		queue.add(queued);
		Box queuedBox = SessionQueue.footprint(queued, OVERWORLD);
		assertNotNull(queuedBox);
		assertTrue(queue.overlaps(OVERWORLD, queuedBox));
		assertTrue(queue.overlaps(OVERWORLD, SessionQueue.footprint(entry(CANE, 101, Map.of()), OVERWORLD)), "shifted by one block");
		assertFalse(queue.overlaps(OVERWORLD, SessionQueue.footprint(entry(CANE, 1000, Map.of()), OVERWORLD)), "far away");
		assertFalse(queue.overlaps(NETHER, queuedBox), "another world");
		assertNull(SessionQueue.footprint(queued, NETHER));
	}

	/** Two queues merged on a restore were each checked only against themselves: a joining entry that overlaps the line is dropped. */
	@Test
	void anAppendedEntryOverlappingTheLineIsDropped() {
		SessionQueue line = new SessionQueue();
		line.add(entry(CANE, 100, Map.of()));
		SessionQueue joining = new SessionQueue();
		joining.add(entry(CANE, 101, Map.of()));
		joining.add(entry(CANE, 1000, Map.of()));
		line.append(joining);
		assertEquals(List.of(CANE, CANE), line.farms());
		assertEquals(entry(CANE, 100, Map.of()), line.pop());
		assertEquals(entry(CANE, 1000, Map.of()), line.pop());
	}

	@Test
	void anEntryWithAnUnknownFarmOrNoSpotBlocksNothing() {
		SessionQueue queue = new SessionQueue();
		queue.add(entry("the_dream_table:gone", 100, Map.of()));
		NbtCompound noSpot = new NbtCompound();
		noSpot.putString("SelectedFarm", CANE);
		queue.add(noSpot);
		assertFalse(queue.overlaps(OVERWORLD, new Box(-10_000, -64, -10_000, 10_000, 320, 10_000)));
		NbtCompound restoredBuild = new NbtCompound();
		restoredBuild.putString("SelectedFarm", CANE);
		restoredBuild.putString("MovedBuildDimension", OVERWORLD.toString());
		restoredBuild.putInt("AnchorX", 10);
		restoredBuild.putInt("AnchorY", 64);
		restoredBuild.putInt("AnchorZ", 0);
		restoredBuild.putString("Facing", "east");
		restoredBuild.putBoolean("BuildStarted", true);

		NbtCompound queueSaved = new NbtCompound();
		NbtList queued = new NbtList();
		queued.add(entry(CANE, 10, Map.of()));
		queued.add(entry(CANE, 200, Map.of()));
		queued.add(SessionQueue.entry(CANE, new AimedSpot(new BlockPos(10, 64, 0), Direction.EAST, false, NETHER), Map.of()));
		queueSaved.put("Queue", queued);

		TableSession current = session();
		current.read(queueSaved, null);
		TableSession build = session();
		build.read(restoredBuild, null);
		build.queueBehind(current);
		assertEquals(2, build.queuedFarms().size(), "overlapping same-world entry dropped; distant and other-world kept");

		NbtCompound restoredAim = new NbtCompound();
		restoredAim.putString("SelectedFarm", CANE);
		restoredAim.put("Aim", new AimedSpot(new BlockPos(10, 64, 0), Direction.EAST, false, OVERWORLD).toNbt());
		TableSession aimed = session();
		aimed.read(restoredAim, null);
		aimed.queueBehind(current);
		assertEquals(2, aimed.queuedFarms().size(), "same drop applies to a restored project's aim");
	}
}
