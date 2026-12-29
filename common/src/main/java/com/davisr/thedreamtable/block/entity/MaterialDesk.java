package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.Nbts;
//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.DataFixes;
*///?}
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.Handover;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

/**
 * Everything a session was given: the counts in the {@link MaterialLedger} and the old material slots, whose stacks
 * are moved into the counts as soon as they are put in. It hands unused items back when the project ends.
 */
final class MaterialDesk {
	private final SimpleInventory slots = new SimpleInventory(FarmTemplate.MAX_SLOTS);
	private final MaterialLedger ledger = new MaterialLedger();
	private final Supplier<FarmTemplate> template;
	private boolean adjusting;

	MaterialDesk(Supplier<FarmTemplate> template, Runnable changed) {
		this.template = template;
		slots.addListener(inventory -> {
			if (!adjusting) {
				absorbSlots();
				changed.run();
			}
		});
	}

	SimpleInventory slots() {
		return slots;
	}

	boolean anyDelivered() {
		return ledger.anyDelivered();
	}

	void reset() {
		ledger.reset();
	}

	// Swaps

	Item resolve(Item original) {
		return ledger.resolve(original);
	}

	BlockState swapState(BlockState state) {
		return ledger.swapState(state);
	}

	Map<Item, Item> swaps() {
		return ledger.swaps();
	}

	void restoreSwaps(Map<Item, Item> saved) {
		ledger.restoreSwaps(saved);
	}

	List<Item> swapOptions(int index) {
		return ledger.swapOptions(template.get(), index);
	}

	boolean untouched(int index) {
		return ledger.untouched(index);
	}

	boolean swappable(int index) {
		return ledger.swappable(template.get(), index);
	}

	/** Swaps the material; items already delivered for the old one go back to the receiver (or drop at the table). */
	boolean swap(int index, int option, World world, BlockPos table, PlayerEntity receiver) {
		FarmTemplate farm = template.get();
		Item original = farm == null || index < 0 || index >= farm.materials().size() ? null : farm.materials().get(index).item();
		Item before = original == null ? null : ledger.resolve(original);
		if (!ledger.swap(farm, index, option)) {
			return false;
		}
		if (ledger.resolve(original) != before) {
			// Surplus the slot kept of the old item no longer fits any card, so it goes back too.
			handWithSlots(ledger.release(farm, index), other -> other < farm.materials().size()
					&& farm.materials().get(other).item() == original && !slots.getStack(other).isOf(ledger.resolve(original)), world, table, receiver);
		}
		return true;
	}

	/** Swaps multiple materials together and hands back every released item in one batch so the player is told at most once. */
	int swapBatch(Map<Integer, Integer> indexToOption, World world, BlockPos table, PlayerEntity receiver) {
		FarmTemplate farm = template.get();
		if (farm == null || indexToOption.isEmpty()) {
			return 0;
		}
		List<ItemStack> back = new ArrayList<>();
		int changed = 0;
		adjusting = true;
		try {
			for (Map.Entry<Integer, Integer> entry : indexToOption.entrySet()) {
				int index = entry.getKey();
				int option = entry.getValue();
				if (index < 0 || index >= farm.materials().size()) {
					continue;
				}
				Item original = farm.materials().get(index).item();
				Item before = ledger.resolve(original);
				if (!ledger.swap(farm, index, option)) {
					continue;
				}
				if (ledger.resolve(original) != before) {
					changed++;
					back.addAll(ledger.release(farm, index));
					for (int other = 0; other < slots.size() && other < farm.materials().size(); other++) {
						ItemStack left = slots.getStack(other);
						if (!left.isEmpty() && farm.materials().get(other).item() == original && !left.isOf(ledger.resolve(original))) {
							back.add(left.copy());
							slots.setStack(other, ItemStack.EMPTY);
						}
					}
				}
			}
		} finally {
			adjusting = false;
		}
		if (!back.isEmpty()) {
			hand(back, world, table, receiver);
		}
		return changed;
	}

	// Counts

	/** Takes what the farm still needs from the stack and returns how many. Creative deliveries are counted as free. */
	int accept(ItemStack stack, boolean creative) {
		FarmTemplate farm = template.get();
		return farm == null || stack.isEmpty() ? 0 : ledger.accept(farm, stack, creative);
	}

	/** True when the farm still needs this stack's item, whatever its components. */
	boolean wants(ItemStack stack) {
		FarmTemplate farm = template.get();
		return farm != null && !stack.isEmpty() && ledger.remaining(farm, stack.getItem()) > 0;
	}

	boolean complete() {
		FarmTemplate farm = template.get();
		return farm != null && ledger.complete(farm);
	}

	/** Total items still missing across every required material for the current template. */
	int remainingTotal() {
		FarmTemplate farm = template.get();
		if (farm == null) {
			return 0;
		}
		int total = 0;
		for (int index = 0; index < farm.materials().size(); index++) {
			int need = farm.materials().get(index).count();
			int have = ledger.supplied(farm, index);
			if (need > have) {
				total += need - have;
			}
		}
		return total;
	}

	int deposited(int index) {
		FarmTemplate farm = template.get();
		return farm == null ? ledger.deposited(index) : ledger.deposited(farm, index);
	}

	int supplied(int index) {
		FarmTemplate farm = template.get();
		return farm == null ? ledger.supplied(index) : ledger.supplied(farm, index);
	}

	int stored(Item item) {
		FarmTemplate farm = template.get();
		return farm == null ? 0 : ledger.stored(farm, item);
	}

	boolean has(Item item) {
		return has(item, 1);
	}

	boolean has(Item item, int units) {
		FarmTemplate farm = template.get();
		return farm != null && ledger.has(farm, item, units);
	}

	/** Uses one delivered item and returns true when the player paid for it. */
	boolean spend(Item item) {
		return spend(item, 1);
	}

	/** Uses {@code units} delivered items and returns true when the player paid for all of them. */
	boolean spend(Item item, int units) {
		FarmTemplate farm = template.get();
		return farm != null && ledger.consume(farm, item, units);
	}

	/** Gives the unused delivered items and anything left in the slots back to the player, or drops them at the table when there is no player. */
	void returnAll(World world, BlockPos table, PlayerEntity receiver) {
		handWithSlots(ledger.drain(template.get()), index -> true, world, table, receiver);
	}

	/** Like {@link #returnAll} but the build's used counts stay: only unused deliveries and slot contents go back. */
	void returnUnused(World world, BlockPos table, PlayerEntity receiver) {
		handWithSlots(ledger.drainUnused(template.get()), index -> true, world, table, receiver);
	}

	/** Hands back the drained items and the stacks of the slots that pass the test, emptying those slots without absorbing them again. */
	private void handWithSlots(List<ItemStack> drained, IntPredicate slot, World world, BlockPos table, PlayerEntity receiver) {
		List<ItemStack> back = new ArrayList<>(drained);
		adjusting = true;
		try {
			for (int index = 0; index < slots.size(); index++) {
				ItemStack left = slots.getStack(index);
				if (!left.isEmpty() && slot.test(index)) {
					back.add(left.copy());
					slots.setStack(index, ItemStack.EMPTY);
				}
			}
		} finally {
			adjusting = false;
		}
		hand(back, world, table, receiver);
	}

	/**
	 * Hands back deliveries that no longer fit the farm's design, the same way {@link #returnAll} does, and returns
	 * whether there were any. Without this they would count towards nothing and block new deliveries at their index.
	 */
	boolean returnIncompatible(World world, BlockPos table, PlayerEntity receiver) {
		FarmTemplate farm = template.get();
		if (farm == null) {
			return false;
		}
		List<ItemStack> back = ledger.drainIncompatible(farm);
		hand(back, world, table, receiver);
		return !back.isEmpty();
	}

	private static void hand(List<ItemStack> stacks, World world, BlockPos table, PlayerEntity receiver) {
		boolean dropped = false;
		for (ItemStack stack : stacks) {
			if (receiver != null) {
				dropped |= Handover.give(receiver, stack);
			} else if (world != null) {
				ItemScatterer.spawn(world, table.getX() + 0.5, table.getY() + 0.5, table.getZ() + 0.5, stack);
			}
		}
		if (dropped) {
			Handover.tellDropped(receiver);
		}
	}

	/** True when delivered items are still unused or sit in a slot, so there is something to hand back. */
	boolean holdsItems() {
		return ledger.anyLeft() || !slots.isEmpty();
	}

	void forgetUsed() {
		ledger.forgetUsed();
	}

	private void absorbSlots() {
		FarmTemplate farm = template.get();
		if (farm == null) {
			return;
		}
		adjusting = true;
		try {
			ledger.absorb(farm, slots);
		} finally {
			adjusting = false;
		}
	}

	// Saving

	void write(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		//? if <1.21 {
		/*nbt.put("Materials", slots.toNbtList());
		*///?} elif 1.21.1 {
		nbt.put("Materials", slots.toNbtList(registries));
		//?} else {
		/*nbt.put("Materials", Nbts.writeItems(slots.getHeldStacks(), registries));
		// The stacks are in this game's format; a save without the stamp (1.21.1) reads as written by 1.21.1.
		nbt.putInt("DataVersion", DataFixes.current());
		*///?}
		ledger.write(nbt);
	}

	void writeForClient(NbtCompound nbt) {
		ledger.write(nbt);
	}

	void read(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
		adjusting = true;
		try {
			slots.clear();
			if (Nbts.hasList(nbt, "Materials")) {
			//? if <1.21 {
				/*slots.readNbtList(Nbts.list(nbt, "Materials", NbtCompound.class));
			*///?} elif 1.21.1 {
				slots.readNbtList(Nbts.list(nbt, "Materials", NbtCompound.class), registries);
			//?} else {
				/*int from = nbt.getInt("DataVersion", DataFixes.ASSUMED);
				for (ItemStack stack : Nbts.readItems(nbt.getListOrEmpty("Materials"), registries, from)) {
					slots.addStack(stack);
				}
			*///?}
			}
		} finally {
			adjusting = false;
		}
		ledger.read(nbt);
		absorbSlots();
	}
}
