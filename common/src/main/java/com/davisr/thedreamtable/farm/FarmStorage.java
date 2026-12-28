package com.davisr.thedreamtable.farm;

import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.ChestBlock;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Where a finished farm stands right now: unloaded, running, or running with every chest and barrel full. */
public final class FarmStorage {
	public static final int UNLOADED = 0;
	public static final int RUNNING = 1;
	public static final int FULL = 2;

	private FarmStorage() {
	}

	/** The chests and barrels of each layout, in step order. */
	private static final IdentityCache<FarmTemplate, List<FarmStep>> CONTAINERS = new IdentityCache<>();

	public static int status(ServerWorld world, FarmTemplate template, FarmSite site) {
		return read(world, template, site).status();
	}

	/** What a farm's chests and barrels hold: items stored, room in total, containers, and the items, most first. */
	public record Contents(int stored, int capacity, int containers, List<ItemStack> items) {
	}

	/** The farm's status and its storage, from one pass over its chests and barrels; contents is null while the farm or any of them is unloaded. */
	public record Reading(int status, @Nullable Contents contents) {
	}

	/** The cheap chunk check comes first, so an unloaded farm costs no scan of its blocks; nothing here loads a chunk. */
	public static Reading read(ServerWorld world, FarmTemplate template, FarmSite site) {
		BlockPos middle = site.anchor() != null ? site.anchor() : site.table();
		//? if <1.21.11 {
		if (!world.isChunkLoaded(middle) || !world.shouldTickEntity(middle)) {
		//?} else {
		/*if (!world.isChunkLoaded(middle) || !world.shouldTickEntityAt(middle)) {
		*///?}
			return new Reading(UNLOADED, null);
		}
		return template == null ? new Reading(RUNNING, null) : scan(world, template, site);
	}

	/** The farm's storage, or null while any part of it is unloaded. */
	public static Contents contents(ServerWorld world, FarmTemplate template, FarmSite site) {
		return scan(world, template, site).contents();
	}

	/** Storage fill percentage (0..100), or {@link FarmLoader#UNKNOWN} when unloaded or without storage capacity. */
	public static int percent(@Nullable Contents contents) {
		return contents == null || contents.capacity() <= 0 ? FarmLoader.UNKNOWN : Math.min(100, Math.max(0, contents.stored() * 100 / contents.capacity()));
	}

	/**
	 * Whether a storage reading triggers the owner's storage alert at {@code threshold}.
	 * Threshold 0 disables the alert; 100 triggers only on {@link #FULL}; values between trigger at or above that fill percentage.
	 */
	public static boolean triggersAlert(int status, int percent, int threshold) {
		if (threshold <= 0) {
			return false;
		}
		if (status == FULL) {
			return true;
		}
		return status == RUNNING && threshold < 100 && percent >= threshold;
	}

	/** FULL when the farm has storage and all of it is full; a part that is unloaded or holds no inventory counts as not full. */
	private static Reading scan(ServerWorld world, FarmTemplate template, FarmSite site) {
		int stored = 0;
		int capacity = 0;
		int containers = 0;
		boolean full = true;
		Map<Item, Integer> items = new LinkedHashMap<>();
		List<FarmStep> steps = CONTAINERS.get(template, FarmStorage::containers);
		for (FarmStep step : steps) {
			BlockPos pos = site.target(template, step);
			if (!world.isChunkLoaded(pos)) {
				return new Reading(RUNNING, null);
			}
			if (!(world.getBlockEntity(pos) instanceof Inventory inventory)) {
				full = false;
				continue;
			}
			containers++;
			for (int slot = 0; slot < inventory.size(); slot++) {
				ItemStack stack = inventory.getStack(slot);
				int room = slotRoom(inventory, stack);
				capacity += room;
				if (stack.isEmpty() || stack.getCount() < room) {
					full = false;
				}
				if (!stack.isEmpty()) {
					stored += stack.getCount();
					items.merge(stack.getItem(), stack.getCount(), Integer::sum);
				}
			}
		}
		List<ItemStack> sorted = new ArrayList<>();
		items.entrySet().stream()
				.sorted(Map.Entry.<Item, Integer>comparingByValue().reversed())
				.forEach(entry -> sorted.add(new ItemStack(entry.getKey(), entry.getValue())));
		return new Reading(full && !steps.isEmpty() ? FULL : RUNNING, new Contents(stored, capacity, containers, sorted));
	}

	/** An empty slot holds at most a normal stack (64), even when the inventory allows 99, while keeping smaller limits. */
	static int slotRoom(Inventory inventory, ItemStack stack) {
		//? if <1.21 {
		/*int limit = inventory.getMaxCountPerStack();
		*///?} else {
		int limit = stack.isEmpty() ? inventory.getMaxCountPerStack() : inventory.getMaxCount(stack);
		//?}
		return stack.isEmpty() ? Math.min(64, limit) : Math.min(stack.getMaxCount(), limit);
	}

	private static List<FarmStep> containers(FarmTemplate template) {
		return template.steps().stream()
				.filter(step -> !step.isEntity() && step.state() != null && storage(step.state().getBlock()))
				.toList();
	}

	private static boolean storage(Block block) {
		return block instanceof ChestBlock || block instanceof BarrelBlock;
	}
}
