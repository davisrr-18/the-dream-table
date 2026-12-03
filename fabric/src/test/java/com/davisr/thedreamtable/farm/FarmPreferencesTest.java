package com.davisr.thedreamtable.farm;

//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.Nbts;
*///?}
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmPreferencesTest {
	private static final UUID ALICE = UUID.fromString("10000000-0000-0000-0000-000000000001");
	private static final UUID BOB = UUID.fromString("20000000-0000-0000-0000-000000000002");
	private static final FarmKey FIRST = key("30000000-0000-0000-0000-000000000003");
	private static final FarmKey SECOND = key("40000000-0000-0000-0000-000000000004");

	private static FarmKey key(String uuid) {
		//? if <1.21 {
		/*return new FarmKey(new Identifier("minecraft", "overworld"), UUID.fromString(uuid));
		*///?} else {
		return new FarmKey(Identifier.of("minecraft", "overworld"), UUID.fromString(uuid));
		//?}
	}

	@Test
	void roundTripKeepsFavoritesTrackersAndAcknowledgementCursorsPerPlayer() {
		FarmPreferences preferences = new FarmPreferences();
		preferences.setFavorite(ALICE, FIRST, true);
		preferences.setFavorite(BOB, SECOND, true);
		preferences.track(ALICE, FIRST);
		preferences.track(ALICE, SECOND);
		preferences.acknowledge(ALICE, FIRST, 17L);
		preferences.acknowledge(ALICE, FIRST, 12L);

		//? if <1.21 {
		/*FarmPreferences restored = FarmPreferences.read(preferences.writeNbt(new NbtCompound()), null);
		*///?} else {
		FarmPreferences restored = FarmPreferences.read(preferences.writeNbt(new NbtCompound(), null), null);
		//?}

		assertTrue(restored.isFavorite(ALICE, FIRST));
		assertFalse(restored.isFavorite(ALICE, SECOND));
		assertTrue(restored.isFavorite(BOB, SECOND));
		assertEquals(SECOND, restored.tracked(ALICE).orElseThrow());
		assertEquals(17L, restored.acknowledgement(ALICE, FIRST));
	}

	@Test
	void protectMyFarmsIsOffByDefaultAndWorldsWithoutItReadAsOff() {
		FarmPreferences preferences = new FarmPreferences();
		assertFalse(preferences.protectsFarms(ALICE));
		//? if <1.21 {
		/*NbtCompound untouched = preferences.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound untouched = preferences.writeNbt(new NbtCompound(), null);
		//?}
		assertFalse(untouched.contains("Protecting"));
		assertFalse(FarmPreferences.read(untouched, null).protectsFarms(ALICE));
		assertFalse(FarmPreferences.read(new NbtCompound(), null).protectsFarms(ALICE));
	}

	@Test
	void protectMyFarmsRoundTripsPerPlayerAndAddsToOtherPreferences() {
		FarmPreferences preferences = new FarmPreferences();
		preferences.setFavorite(BOB, FIRST, true);
		preferences.setDirty(false);
		assertTrue(preferences.setProtectsFarms(ALICE, true));
		assertTrue(preferences.isDirty());
		preferences.setDirty(false);
		assertTrue(preferences.setProtectsFarms(ALICE, true));
		assertFalse(preferences.isDirty());

		//? if <1.21 {
		/*FarmPreferences restored = FarmPreferences.read(preferences.writeNbt(new NbtCompound()), null);
		*///?} else {
		FarmPreferences restored = FarmPreferences.read(preferences.writeNbt(new NbtCompound(), null), null);
		//?}

		assertTrue(restored.protectsFarms(ALICE));
		assertFalse(restored.protectsFarms(BOB));
		assertTrue(restored.isFavorite(BOB, FIRST));
	}

	@Test
	void protectMyFarmsStopsAddingPlayersAtTheSavedPlayerLimitButStillTurnsOff() {
		FarmPreferences preferences = new FarmPreferences();
		for (int index = 0; index < FarmPreferences.MAX_SAVED_PLAYERS; index++) {
			assertTrue(preferences.setProtectsFarms(new UUID(0L, index + 1L), true));
		}
		assertFalse(preferences.setProtectsFarms(ALICE, true));
		assertFalse(preferences.protectsFarms(ALICE));
		assertTrue(preferences.setProtectsFarms(new UUID(0L, 1L), false));
		assertTrue(preferences.setProtectsFarms(ALICE, false));
	}

	@Test
	void switchesSavedBeforeSharingWasRemovedAreIgnoredAndNotWrittenAgain() {
		FarmPreferences preferences = new FarmPreferences();
		preferences.setProtectsFarms(ALICE, true);
		//? if <1.21 {
		/*NbtCompound saved = preferences.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound saved = preferences.writeNbt(new NbtCompound(), null);
		//?}
		NbtList viewersBreak = new NbtList();
		NbtCompound viewer = new NbtCompound();
		//? if <1.21.11 {
		viewer.putUuid("Player", BOB);
		//?} else {
		/*Nbts.putUuid(viewer, "Player", BOB);
		*///?}
		viewersBreak.add(viewer);
		saved.put("ViewersBreak", viewersBreak);
		NbtList declining = new NbtList();
		NbtCompound decliner = new NbtCompound();
		//? if <1.21.11 {
		decliner.putUuid("Player", BOB);
		//?} else {
		/*Nbts.putUuid(decliner, "Player", BOB);
		*///?}
		declining.add(decliner);
		saved.put("DecliningInvites", declining);

		FarmPreferences restored = FarmPreferences.read(saved, null);

		assertTrue(restored.protectsFarms(ALICE));
		assertFalse(restored.protectsFarms(BOB));
		//? if <1.21 {
		/*NbtCompound again = restored.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound again = restored.writeNbt(new NbtCompound(), null);
		//?}
		assertFalse(again.contains("ViewersBreak"));
		assertFalse(again.contains("DecliningInvites"));
		assertTrue(again.contains("Protecting"));
	}

	@Test
	void turningProtectMyFarmsOffForgetsIt() {
		FarmPreferences preferences = new FarmPreferences();
		preferences.setProtectsFarms(ALICE, true);
		preferences.setDirty(false);
		assertTrue(preferences.setProtectsFarms(ALICE, false));
		assertTrue(preferences.isDirty());
		//? if <1.21 {
		/*assertFalse(FarmPreferences.read(preferences.writeNbt(new NbtCompound()), null).protectsFarms(ALICE));
		*///?} else {
		assertFalse(FarmPreferences.read(preferences.writeNbt(new NbtCompound(), null), null).protectsFarms(ALICE));
		//?}
	}

	@Test
	void protectMyFarmsSurvivesPruningOfFarmRelationships() {
		FarmPreferences preferences = new FarmPreferences();
		preferences.setProtectsFarms(ALICE, true);
		preferences.setFavorite(ALICE, FIRST, true);
		preferences.prune((player, key) -> false);
		assertTrue(preferences.protectsFarms(ALICE));
	}

	@Test
	void revocationRemovesOnlyThatPlayersRelationshipToTheFarm() {
		FarmPreferences preferences = new FarmPreferences();
		preferences.setFavorite(ALICE, FIRST, true);
		preferences.setFavorite(BOB, FIRST, true);
		preferences.track(ALICE, FIRST);
		preferences.acknowledge(ALICE, FIRST, 20L);
		preferences.setDirty(false);

		preferences.removeAccess(ALICE, FIRST);

		assertFalse(preferences.isFavorite(ALICE, FIRST));
		assertTrue(preferences.tracked(ALICE).isEmpty());
		assertEquals(0L, preferences.acknowledgement(ALICE, FIRST));
		assertTrue(preferences.isFavorite(BOB, FIRST));
		assertTrue(preferences.isDirty());
	}

	@Test
	void farmRemovalCleansEveryPlayersOrphanedPreferences() {
		FarmPreferences preferences = new FarmPreferences();
		preferences.setFavorite(ALICE, FIRST, true);
		preferences.setFavorite(BOB, FIRST, true);
		preferences.track(BOB, FIRST);
		preferences.acknowledge(ALICE, FIRST, 9L);
		preferences.setDirty(false);

		preferences.removeFarm(FIRST);

		assertFalse(preferences.isFavorite(ALICE, FIRST));
		assertFalse(preferences.isFavorite(BOB, FIRST));
		assertTrue(preferences.tracked(BOB).isEmpty());
		assertEquals(0L, preferences.acknowledgement(ALICE, FIRST));
		assertTrue(preferences.isDirty());
	}

	@Test
	void pruneRemovesOnlyRelationshipsThatAreNoLongerAccessible() {
		FarmPreferences preferences = new FarmPreferences();
		preferences.setFavorite(ALICE, FIRST, true);
		preferences.setFavorite(ALICE, SECOND, true);
		preferences.track(ALICE, FIRST);
		preferences.acknowledge(ALICE, FIRST, 9L);
		preferences.setDirty(false);

		assertEquals(1, preferences.prune((player, farm) -> farm.equals(SECOND)));

		assertFalse(preferences.isFavorite(ALICE, FIRST));
		assertTrue(preferences.isFavorite(ALICE, SECOND));
		assertTrue(preferences.tracked(ALICE).isEmpty());
		assertEquals(0L, preferences.acknowledgement(ALICE, FIRST));
		assertTrue(preferences.isDirty());
	}

	@Test
	void hostileSavedCollectionsAreBoundedAndInvalidCursorsAreIgnored() {
		NbtCompound nbt = new NbtCompound();
		NbtCompound player = new NbtCompound();
		//? if <1.21.11 {
		player.putUuid("Player", ALICE);
		//?} else {
		/*Nbts.putUuid(player, "Player", ALICE);
		*///?}
		NbtList favorites = new NbtList();
		for (int index = 0; index < 5000; index++) {
			//? if <1.21 {
			/*favorites.add(NbtString.of(new FarmKey(new Identifier("minecraft", "overworld"), new UUID(0L, index + 1L)).externalForm()));
			*///?} else {
			favorites.add(NbtString.of(new FarmKey(Identifier.of("minecraft", "overworld"), new UUID(0L, index + 1L)).externalForm()));
			//?}
		}
		player.put("Favorites", favorites);
		NbtList cursors = new NbtList();
		NbtCompound invalidCursor = new NbtCompound();
		invalidCursor.putString("Farm", FIRST.externalForm());
		invalidCursor.putLong("Cursor", -10L);
		cursors.add(invalidCursor);
		player.put("Acknowledgements", cursors);
		NbtList players = new NbtList();
		players.add(player);
		nbt.put("Players", players);

		FarmPreferences restored = FarmPreferences.read(nbt, null);
		//? if <1.21 {
		/*NbtList savedFavorites = restored.writeNbt(new NbtCompound()).getList("Players", 10)
				.getCompound(0).getList("Favorites", 8);
		*///?} elif 1.21.1 {
		NbtList savedFavorites = restored.writeNbt(new NbtCompound(), null).getList("Players", 10)
				.getCompound(0).getList("Favorites", 8);
		//?} else {
		/*NbtList savedFavorites = restored.writeNbt(new NbtCompound(), null).getListOrEmpty("Players")
				.getCompoundOrEmpty(0).getListOrEmpty("Favorites");
		*///?}

		assertEquals(4096, savedFavorites.size());
		assertEquals(0L, restored.acknowledgement(ALICE, FIRST));
	}

	@Test
	void clearingAnAbsentFavoriteDoesNotCreateAnEmptyPlayerRecord() {
		FarmPreferences preferences = new FarmPreferences();

		preferences.setFavorite(ALICE, FIRST, false);

		//? if <1.21 {
		/*assertEquals(0, preferences.writeNbt(new NbtCompound()).getList("Players", 10).size());
		*///?} elif 1.21.1 {
		assertEquals(0, preferences.writeNbt(new NbtCompound(), null).getList("Players", 10).size());
		//?} else {
		/*assertEquals(0, preferences.writeNbt(new NbtCompound(), null).getListOrEmpty("Players").size());
		*///?}
		assertFalse(preferences.isDirty());
	}

	@Test
	void mutationLimitsPreventAcceptedPreferencesFromBeingTruncatedOnSave() {
		FarmPreferences preferences = new FarmPreferences();
		for (int index = 0; index < FarmPreferences.MAX_SAVED_FARMS_PER_PLAYER; index++) {
			//? if <1.21 {
			/*FarmKey key = new FarmKey(new Identifier("minecraft", "overworld"), new UUID(40L, index + 1L));
			*///?} else {
			FarmKey key = new FarmKey(Identifier.of("minecraft", "overworld"), new UUID(40L, index + 1L));
			//?}
			assertTrue(preferences.setFavorite(ALICE, key, true));
		}
		//? if <1.21 {
		/*FarmKey overflow = new FarmKey(new Identifier("minecraft", "overworld"), new UUID(40L, Long.MAX_VALUE));
		*///?} else {
		FarmKey overflow = new FarmKey(Identifier.of("minecraft", "overworld"), new UUID(40L, Long.MAX_VALUE));
		//?}

		assertFalse(preferences.setFavorite(ALICE, overflow, true));
		//? if <1.21 {
		/*NbtList saved = preferences.writeNbt(new NbtCompound()).getList("Players", 10)
				.getCompound(0).getList("Favorites", 8);
		*///?} elif 1.21.1 {
		NbtList saved = preferences.writeNbt(new NbtCompound(), null).getList("Players", 10)
				.getCompound(0).getList("Favorites", 8);
		//?} else {
		/*NbtList saved = preferences.writeNbt(new NbtCompound(), null).getListOrEmpty("Players")
				.getCompoundOrEmpty(0).getListOrEmpty("Favorites");
		*///?}
		assertEquals(FarmPreferences.MAX_SAVED_FARMS_PER_PLAYER, saved.size());
	}
}
