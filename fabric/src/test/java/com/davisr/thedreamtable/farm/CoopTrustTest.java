package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.network.FarmActionResultPayload;
import com.davisr.thedreamtable.network.FarmPayloadGuard;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Co-op trust persistence, access split (controls/repair vs owner-only destructive actions), and protection bypass. */
class CoopTrustTest {
	private static final UUID OWNER = UUID.fromString("10000000-0000-0000-0000-000000000001");
	private static final UUID FRIEND = UUID.fromString("20000000-0000-0000-0000-000000000002");
	private static final UUID STRANGER = UUID.fromString("30000000-0000-0000-0000-000000000003");
	private static final FarmRecord FARM = new FarmRecord(
			//? if <1.21 {
			/*new FarmKey(new Identifier("minecraft", "overworld"), UUID.fromString("50000000-0000-0000-0000-000000000005")),
			*///?} else {
			new FarmKey(Identifier.of("minecraft", "overworld"), UUID.fromString("50000000-0000-0000-0000-000000000005")),
			//?}
			OWNER);

	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	@Test
	void trustPersistsThroughNbtAndRejectsSelfAndLimit() {
		FarmPreferences prefs = new FarmPreferences();
		assertEquals(FarmPreferences.TrustResult.SELF, prefs.trust(OWNER, OWNER));
		assertEquals(FarmPreferences.TrustResult.ADDED, prefs.trust(OWNER, FRIEND));
		assertEquals(FarmPreferences.TrustResult.ALREADY_TRUSTED, prefs.trust(OWNER, FRIEND));
		assertTrue(prefs.isTrusted(OWNER, FRIEND));
		assertFalse(prefs.isTrusted(OWNER, OWNER));
		assertFalse(prefs.isTrusted(OWNER, STRANGER));
		assertEquals(Set.of(FRIEND), prefs.trustedBy(OWNER));
		assertEquals(Set.of(OWNER), prefs.ownersTrusting(FRIEND));

		//? if <1.21 {
		/*NbtCompound saved = prefs.writeNbt(new NbtCompound());
		*///?} else {
		NbtCompound saved = prefs.writeNbt(new NbtCompound(), null);
		//?}
		FarmPreferences loaded = FarmPreferences.read(saved, null);
		assertTrue(loaded.isTrusted(OWNER, FRIEND));
		assertEquals(Set.of(OWNER), loaded.ownersTrusting(FRIEND));

		assertTrue(loaded.untrust(OWNER, FRIEND));
		assertFalse(loaded.untrust(OWNER, FRIEND));
		assertFalse(loaded.isTrusted(OWNER, FRIEND));
		assertTrue(loaded.trustedBy(OWNER).isEmpty());

		for (int i = 0; i < FarmPreferences.MAX_TRUSTED_PER_PLAYER; i++) {
			assertEquals(FarmPreferences.TrustResult.ADDED, loaded.trust(OWNER, new UUID(99L, i + 1L)));
		}
		assertEquals(FarmPreferences.TrustResult.LIMIT_REACHED, loaded.trust(OWNER, new UUID(99L, 999L)));
	}

	@Test
	void legacyPreferencesWithoutTrustedKeyReadCleanly() {
		FarmPreferences loaded = FarmPreferences.read(new NbtCompound(), null);
		assertFalse(loaded.isTrusted(OWNER, FRIEND));
		assertTrue(loaded.trustedBy(OWNER).isEmpty());
	}

	@Test
	void trustedPlayerGetsCooperativeActionsButNotOwnerOnlyActions() {
		for (FarmAction action : List.of(FarmAction.VIEW, FarmAction.FAVORITE, FarmAction.TRACK,
				FarmAction.ALERTS, FarmAction.REPAIR, FarmAction.CONTROLS)) {
			assertTrue(FarmAccess.allows(FARM, FRIEND, action, true), action.name());
			assertEquals(FarmActionResultPayload.Result.SUCCESS, FarmPayloadGuard.authorize(FARM, FRIEND, action, true), action.name());
			assertFalse(FarmAccess.allows(FARM, FRIEND, action, false), "untrusted must be denied " + action.name());
		}
		for (FarmAction ownerOnly : List.of(FarmAction.KEEP_LOADED, FarmAction.TAKE_DOWN, FarmAction.FORGET)) {
			assertFalse(FarmAccess.allows(FARM, FRIEND, ownerOnly, true), ownerOnly.name());
			assertEquals(FarmActionResultPayload.Result.FORBIDDEN, FarmPayloadGuard.authorize(FARM, FRIEND, ownerOnly, true), ownerOnly.name());
			assertTrue(FarmAccess.allows(FARM, OWNER, ownerOnly, false), "owner always allowed " + ownerOnly.name());
		}
	}

	@Test
	void trustedPlayerBypassesBlockBreakAndExplosionProtection() {
		assertTrue(FarmProtection.denies(true, true, false, false, STRANGER, FARM, () -> true));
		assertFalse(FarmProtection.denies(true, true, false, true, FRIEND, FARM, () -> true));

		FarmTemplate template = FarmTemplate.of("box", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE_BRICKS.getDefaultState(), net.minecraft.item.Items.STONE_BRICKS)));
		FarmSite site = new FarmSite(BlockPos.ORIGIN, new BlockPos(10, 64, 10), Direction.NORTH, false);
		BlockPos targetPos = site.target(template, template.steps().get(0));
		FarmAreas.Guard guard = new FarmAreas.Guard(UUID.randomUUID(), OWNER, template, site, Map.of());

		List<BlockPos> byStranger = new ArrayList<>(List.of(targetPos));
		FarmProtection.filterExplosion(true, List.of(guard), OWNER::equals, (o, a) -> o.equals(OWNER) && a.equals(FRIEND),
				STRANGER, byStranger, pos -> Blocks.STONE_BRICKS.getDefaultState());
		assertTrue(byStranger.isEmpty(), "stranger explosion must be filtered");

		List<BlockPos> byFriend = new ArrayList<>(List.of(targetPos));
		FarmProtection.filterExplosion(true, List.of(guard), OWNER::equals, (o, a) -> o.equals(OWNER) && a.equals(FRIEND),
				FRIEND, byFriend, pos -> Blocks.STONE_BRICKS.getDefaultState());
		assertEquals(List.of(targetPos), byFriend, "trusted teammate explosion bypasses protection");
	}
}
