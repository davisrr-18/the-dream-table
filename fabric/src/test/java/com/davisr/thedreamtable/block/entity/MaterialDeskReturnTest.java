package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.FarmTemplates;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.world.GameMode;
*///?}
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a desk hands back to the player when a project ends, a farm is swapped for another or only the unused items return, as the stacks
 * the player receives, in order. A session does this through {@code MaterialDesk.returnAll}, {@code returnUnused} and {@code swap}; a
 * session without a world cannot reach them (the table has no world to drop at), so the desk is tested on its own, with a player that
 * only records what it is given.
 */
class MaterialDeskReturnTest {
	private static final BlockPos TABLE = new BlockPos(1, 64, 1);
	private static FarmTemplate farm;

	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
		farm = FarmTemplates.get(FarmOptions.SUGAR_CANE.id());
	}

	/** A player that is never constructed: only the inventory call the handover makes is answered, and it keeps what it is given. */
	private static final class RecordingPlayer extends PlayerEntity {
		private List<String> received;
		private PlayerInventory inventory;

		private RecordingPlayer() {
			//? if <1.21.11 {
			super(null, null, 0.0F, null);
			//?} else {
			/*super(null, null);
			*///?}
		}

		@Override
		public boolean isSpectator() {
			return false;
		}

		@Override
		public boolean isCreative() {
			return false;
		}

		//? if <1.21.11 {
		//?} else {
		/*@Override
		public GameMode getGameMode() {
			return null;
		}
		*///?}

		@Override
		public PlayerInventory getInventory() {
			return inventory;
		}
	}

	private static final class RecordingInventory extends PlayerInventory {
		private RecordingPlayer owner;

		private RecordingInventory() {
			//? if <1.21.11 {
			super(null);
			//?} else {
			/*super(null, null);
			*///?}
		}

		@Override
		public boolean insertStack(ItemStack stack) {
			owner.received.add(stack.getCount() + " " + Registries.ITEM.getId(stack.getItem()));
			stack.setCount(0);
			return true;
		}
	}

	private static RecordingPlayer player() throws ReflectiveOperationException {
		Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
		unsafeField.setAccessible(true);
		Unsafe unsafe = (Unsafe) unsafeField.get(null);
		RecordingPlayer player = (RecordingPlayer) unsafe.allocateInstance(RecordingPlayer.class);
		RecordingInventory inventory = (RecordingInventory) unsafe.allocateInstance(RecordingInventory.class);
		player.received = new ArrayList<>();
		inventory.owner = player;
		player.inventory = inventory;
		return player;
	}

	private static MaterialDesk desk() {
		MaterialDesk desk = new MaterialDesk(() -> farm, () -> { });
		desk.accept(new ItemStack(Items.STONE_BRICKS, 40), false);
		desk.accept(new ItemStack(Items.HOPPER, 5), false);
		desk.accept(new ItemStack(Items.CHEST, 2), false);
		// More hoppers than the farm needs: the rest waits in the slot, and goes back with everything else.
		desk.slots().setStack(1, new ItemStack(Items.HOPPER, 20));
		return desk;
	}

	@Test
	void returnAllGivesEveryDeliveredItemAndTheSlotsLeftoverAndClearsTheDesk() throws ReflectiveOperationException {
		MaterialDesk desk = desk();
		RecordingPlayer player = player();

		desk.returnAll(null, TABLE, player);

		assertEquals(List.of("40 minecraft:stone_bricks", "11 minecraft:hopper", "2 minecraft:chest", "14 minecraft:hopper"), player.received);
		assertFalse(desk.holdsItems());
		assertTrue(desk.slots().isEmpty());
	}

	@Test
	void returnUnusedKeepsWhatTheBuildAlreadySpent() throws ReflectiveOperationException {
		MaterialDesk desk = desk();
		for (int used = 0; used < 7; used++) {
			assertTrue(desk.spend(Items.STONE_BRICKS));
		}
		RecordingPlayer player = player();

		desk.returnUnused(null, TABLE, player);

		assertEquals(List.of("33 minecraft:stone_bricks", "11 minecraft:hopper", "2 minecraft:chest", "14 minecraft:hopper"), player.received);
		assertFalse(desk.holdsItems());
		assertTrue(desk.anyDelivered(), "the seven used bricks still count as delivered");
		assertEquals(7, desk.supplied(0) - desk.deposited(0));
	}

	@Test
	void swappingAMaterialGivesBackWhatWasDeliveredForTheOldOne() throws ReflectiveOperationException {
		MaterialDesk desk = desk();
		desk.accept(new ItemStack(Items.GLASS, 12), false);
		RecordingPlayer player = player();

		assertTrue(desk.swap(5, desk.swapOptions(5).indexOf(Items.WHITE_STAINED_GLASS), null, TABLE, player));

		assertEquals(List.of("12 minecraft:glass"), player.received);
		assertEquals(Map.of(Items.GLASS, Items.WHITE_STAINED_GLASS), desk.swaps());
		assertEquals(40, desk.deposited(0), "the other materials stay");
	}

	@Test
	void aDeskWithNothingDeliveredGivesNothing() throws ReflectiveOperationException {
		MaterialDesk desk = new MaterialDesk(() -> farm, () -> { });
		RecordingPlayer player = player();

		desk.returnAll(null, TABLE, player);
		desk.returnUnused(null, TABLE, player);

		assertEquals(List.of(), player.received);
		assertFalse(desk.returnIncompatible(null, TABLE, player));
	}
}
