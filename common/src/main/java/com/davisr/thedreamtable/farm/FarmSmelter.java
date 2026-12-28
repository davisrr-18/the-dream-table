package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.block.entity.FarmCare;
import com.davisr.thedreamtable.block.entity.MaterialLedger;
import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.network.TableNoticePayload;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Inspects and refuels built-in smelter arrays (Furnace, Blast Furnace, Smoker). Never loads an unloaded chunk.
 * Chests below the furnaces are output; above them, the lower tier feeds the fuel minecart and the upper tier feeds inputs.
 */
public final class FarmSmelter {
	public static final int MAX_REFUEL_ITEMS = 512;
	private static final int INPUT_SLOT = 0;
	private static final int FUEL_SLOT = 1;
	/** Dedicated solid fuels accepted by Refuel Smelter so building/utility blocks in the hotbar are never burned. */
	private static final Set<Item> SOLID_FUELS = Set.of(
			Items.COAL_BLOCK, Items.COAL, Items.CHARCOAL,
			Items.DRIED_KELP_BLOCK, Items.BLAZE_ROD, Items.BAMBOO);
	private static final IdentityCache<FarmTemplate, Layout> LAYOUTS = new IdentityCache<>();

	public record Layout(List<FarmStep> furnaces, List<FarmStep> fuelChests, List<FarmStep> inputChests, List<FarmStep> outputChests) {
		public boolean valid() {
			return !furnaces.isEmpty() && !fuelChests.isEmpty();
		}
	}

	/** Live smelter metrics for Farm Controls; negative counts mark an unloaded smelter. */
	public record Status(boolean present, int lit, int total, int fuelItems, int fuelCapacity, int inputItems) {
		public static final Status NONE = new Status(false, 0, 0, 0, 0, 0);

		public static Status unloaded(int total) {
			return new Status(true, FarmLoader.UNKNOWN, total, FarmLoader.UNKNOWN, 0, FarmLoader.UNKNOWN);
		}

		public boolean loaded() {
			return present && lit >= 0;
		}

		public int fuelPercent() {
			return fuelCapacity <= 0 ? 0 : Math.min(100, Math.max(0, fuelItems * 100 / fuelCapacity));
		}
	}

	private FarmSmelter() {
	}

	public static boolean isSmelterId(String farmId) {
		String base = FarmTemplates.baseId(farmId);
		return FarmOptions.FURNACE_SMELTER.id().equals(base)
				|| FarmOptions.BLAST_SMELTER.id().equals(base)
				|| FarmOptions.SMOKER_SMELTER.id().equals(base);
	}

	public static Layout layout(FarmTemplate template) {
		return LAYOUTS.get(template, FarmSmelter::inspectLayout);
	}

	public static boolean isSmelter(FarmTemplate template) {
		return template != null && isSmelterId(template.id()) && layout(template).valid();
	}

	/** Reads burning furnaces, fuel supply and queued inputs without loading any chunk. */
	public static Status read(ServerWorld world, FarmTemplate template, FarmSite site) {
		if (!isSmelter(template)) {
			return Status.NONE;
		}
		Layout layout = layout(template);
		int lit = 0;
		int fuelItems = 0;
		int fuelCapacity = 0;
		int inputItems = 0;
		for (FarmStep step : layout.furnaces()) {
			BlockPos pos = site.target(template, step);
			if (!world.isChunkLoaded(pos)) {
				return Status.unloaded(layout.furnaces().size());
			}
			BlockState state = world.getBlockState(pos);
			if (state.getBlock() instanceof AbstractFurnaceBlock && state.get(AbstractFurnaceBlock.LIT)) {
				lit++;
			}
			if (world.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace) {
				ItemStack input = furnace.getStack(INPUT_SLOT);
				ItemStack fuel = furnace.getStack(FUEL_SLOT);
				fuelCapacity += FarmStorage.slotRoom(furnace, fuel);
				if (!input.isEmpty()) {
					inputItems += input.getCount();
				}
				if (!fuel.isEmpty()) {
					fuelItems += fuel.getCount();
				}
			}
		}
		for (FarmStep step : layout.fuelChests()) {
			BlockPos pos = site.target(template, step);
			if (!world.isChunkLoaded(pos)) {
				return Status.unloaded(layout.furnaces().size());
			}
			if (isContainerBlock(world.getBlockState(pos).getBlock()) && world.getBlockEntity(pos) instanceof Inventory inventory) {
				for (int slot = 0; slot < inventory.size(); slot++) {
					ItemStack stack = inventory.getStack(slot);
					fuelCapacity += FarmStorage.slotRoom(inventory, stack);
					if (!stack.isEmpty()) {
						fuelItems += stack.getCount();
					}
				}
			}
		}
		for (FarmStep step : layout.inputChests()) {
			BlockPos pos = site.target(template, step);
			if (!world.isChunkLoaded(pos)) {
				return Status.unloaded(layout.furnaces().size());
			}
			if (isContainerBlock(world.getBlockState(pos).getBlock()) && world.getBlockEntity(pos) instanceof Inventory inventory) {
				for (int slot = 0; slot < inventory.size(); slot++) {
					ItemStack stack = inventory.getStack(slot);
					if (!stack.isEmpty()) {
						inputItems += stack.getCount();
					}
				}
			}
		}
		return new Status(true, lit, layout.furnaces().size(), fuelItems, fuelCapacity, inputItems);
	}

	/** Plain dedicated solid fuels only (coal, charcoal, coal blocks, kelp blocks, blaze rods, bamboo). */
	public static boolean isSolidFuel(World world, ItemStack stack) {
		return !stack.isEmpty() && MaterialLedger.plain(stack) && SOLID_FUELS.contains(stack.getItem());
	}

	public static int countPlayerFuel(World world, Inventory inventory) {
		if (inventory == null) {
			return 0;
		}
		int total = 0;
		for (int slot = 0; slot < inventory.size(); slot++) {
			ItemStack stack = inventory.getStack(slot);
			if (isSolidFuel(world, stack)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	/** Moves up to {@code maxItems} dedicated solid fuel items from inventory (or coal in Creative) evenly into fuel chests. */
	public static boolean refuel(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm, int maxItems) {
		if (farm.farm().operation() != FarmOperation.READY) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_busy"));
			return false;
		}
		FarmTemplate template = FarmCare.checked(session, player, farm);
		if (template == null || !isSmelter(template)) {
			return false;
		}
		int limit = Math.max(1, Math.min(MAX_REFUEL_ITEMS, maxItems));
		ServerWorld world = farm.world();
		FarmSite site = farm.farm().site();
		Layout layout = layout(template);
		List<Inventory> fuelChests = new ArrayList<>();
		for (FarmStep step : layout.fuelChests()) {
			BlockPos pos = site.target(template, step);
			if (!world.isChunkLoaded(pos)) {
				TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_unloaded"));
				return false;
			}
			if (isContainerBlock(world.getBlockState(pos).getBlock()) && world.getBlockEntity(pos) instanceof Inventory inventory) {
				fuelChests.add(inventory);
			}
		}
		if (fuelChests.isEmpty()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.smelter_no_chests"));
			return false;
		}
		boolean creative = player.isCreative();
		if (!creative && countPlayerFuel(world, player.getInventory()) <= 0) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.smelter_no_fuel"));
			return false;
		}
		int added = creative ? insertCreativeFuel(fuelChests, limit) : transferPlayerFuel(world, player.getInventory(), fuelChests, limit);
		if (added <= 0) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.smelter_fuel_full"));
			return false;
		}
		TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.smelter_refueled", added));
		return true;
	}

	private static boolean isContainerBlock(Block block) {
		return block instanceof ChestBlock || block instanceof BarrelBlock;
	}

	private static int insertCreativeFuel(List<Inventory> chests, int limit) {
		int remaining = limit;
		int added = 0;
		int chestIndex = 0;
		int chunk = Math.max(1, Math.min(64, (limit + chests.size() - 1) / chests.size()));
		while (remaining > 0) {
			int placedThisPass = 0;
			for (int i = 0; i < chests.size() && remaining > 0; i++) {
				Inventory chest = chests.get((chestIndex + i) % chests.size());
				int moved = insertInto(chest, new ItemStack(Items.COAL, Math.min(chunk, remaining)));
				remaining -= moved;
				added += moved;
				placedThisPass += moved;
			}
			chestIndex = (chestIndex + 1) % chests.size();
			if (placedThisPass == 0) {
				break;
			}
		}
		return added;
	}

	static int transferPlayerFuel(World world, Inventory inventory, List<Inventory> chests, int limit) {
		int remaining = limit;
		int added = 0;
		int nextChest = 0;
		for (int slot = 0; slot < inventory.size() && remaining > 0; slot++) {
			ItemStack stack = inventory.getStack(slot);
			if (!isSolidFuel(world, stack)) {
				continue;
			}
			int takeMax = Math.min(stack.getCount(), remaining);
			int split = Math.max(1, (takeMax + chests.size() - 1) / chests.size());
			int movedFromSlot = 0;
			for (int i = 0; i < chests.size() && movedFromSlot < takeMax; i++) {
				Inventory chest = chests.get((nextChest + i) % chests.size());
				ItemStack copy = stack.copy();
				copy.setCount(Math.min(split, takeMax - movedFromSlot));
				movedFromSlot += insertInto(chest, copy);
			}
			for (int i = 0; i < chests.size() && movedFromSlot < takeMax; i++) {
				Inventory chest = chests.get((nextChest + i) % chests.size());
				ItemStack copy = stack.copy();
				copy.setCount(takeMax - movedFromSlot);
				movedFromSlot += insertInto(chest, copy);
			}
			if (movedFromSlot > 0) {
				stack.decrement(movedFromSlot);
				remaining -= movedFromSlot;
				added += movedFromSlot;
				nextChest = (nextChest + 1) % chests.size();
			}
		}
		if (added > 0) {
			inventory.markDirty();
		}
		return added;
	}

	/** Inserts as many items from {@code stack} as fit into {@code target}, honoring {@link Inventory#isValid}. */
	static int insertInto(Inventory target, ItemStack stack) {
		int before = stack.getCount();
		for (int slot = 0; slot < target.size() && !stack.isEmpty(); slot++) {
			if (!target.isValid(slot, stack)) {
				continue;
			}
			ItemStack existing = target.getStack(slot);
			//? if <1.21 {
			/*boolean same = !existing.isEmpty() && ItemStack.canCombine(existing, stack);
			*///?} else {
			boolean same = !existing.isEmpty() && ItemStack.areItemsAndComponentsEqual(existing, stack);
			//?}
			if (same) {
				int room = FarmStorage.slotRoom(target, existing) - existing.getCount();
				if (room > 0) {
					int move = Math.min(room, stack.getCount());
					existing.increment(move);
					stack.decrement(move);
				}
			}
		}
		for (int slot = 0; slot < target.size() && !stack.isEmpty(); slot++) {
			if (target.getStack(slot).isEmpty() && target.isValid(slot, stack)) {
				int move = Math.min(FarmStorage.slotRoom(target, stack), stack.getCount());
				ItemStack placed = stack.copy();
				placed.setCount(move);
				target.setStack(slot, placed);
				stack.decrement(move);
			}
		}
		int moved = before - stack.getCount();
		if (moved > 0) {
			target.markDirty();
		}
		return moved;
	}

	private static Layout inspectLayout(FarmTemplate template) {
		List<FarmStep> furnaces = new ArrayList<>();
		List<FarmStep> chests = new ArrayList<>();
		int minFurnaceY = Integer.MAX_VALUE;
		for (FarmStep step : template.steps()) {
			if (step.isEntity() || step.state() == null) {
				continue;
			}
			if (step.state().getBlock() instanceof AbstractFurnaceBlock) {
				furnaces.add(step);
				minFurnaceY = Math.min(minFurnaceY, step.y());
			} else if (step.state().getBlock() instanceof ChestBlock) {
				chests.add(step);
			}
		}
		if (furnaces.isEmpty()) {
			return new Layout(List.of(), List.of(), List.of(), List.of());
		}
		List<FarmStep> outputChests = new ArrayList<>();
		TreeSet<Integer> upperY = new TreeSet<>();
		for (FarmStep chest : chests) {
			if (chest.y() < minFurnaceY) {
				outputChests.add(chest);
			} else if (chest.y() > minFurnaceY) {
				upperY.add(chest.y());
			}
		}
		Integer fuelY = upperY.isEmpty() ? null : upperY.first();
		Integer inputY = upperY.size() >= 2 ? upperY.last() : null;
		List<FarmStep> fuelChests = new ArrayList<>();
		List<FarmStep> inputChests = new ArrayList<>();
		for (FarmStep chest : chests) {
			if (fuelY != null && chest.y() == fuelY) {
				fuelChests.add(chest);
			} else if (inputY != null && chest.y() == inputY) {
				inputChests.add(chest);
			}
		}
		return new Layout(List.copyOf(furnaces), List.copyOf(fuelChests), List.copyOf(inputChests), List.copyOf(outputChests));
	}
}
