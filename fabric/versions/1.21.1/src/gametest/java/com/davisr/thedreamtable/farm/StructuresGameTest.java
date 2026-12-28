package com.davisr.thedreamtable.farm;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.ComposterBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.EnchantingTableBlock;
import net.minecraft.block.HopperBlock;
import net.minecraft.block.KelpBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BrewingStandBlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.vehicle.HopperMinecartEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.village.VillagerProfession;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Real Minecraft 1.21.1 ServerWorld integration tests for all 11 Milestone 2 built-in structures.
 * Places every structure using the exact placement/settle sequence of {@link FarmBuilder} and ticks
 * the real Minecraft game engine to verify redstone, fluids, hoppers, minecarts, mobs, brewing,
 * enchanting, composting, and watertight roofs.
 */
public final class StructuresGameTest implements FabricGameTest {
	private static final int PLACE_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

	private record Placed(FarmTemplate template, FarmSite site, BlockPos origin, Box footprint) {
		BlockPos at(int x, int y, int z) {
			return origin.add(x, y, z);
		}
	}

	private Placed placeStructure(TestContext context, String farmId) {
		ServerWorld world = context.getWorld();
		FarmTemplate template = FarmTemplates.get(farmId);
		if (template == null) {
			throw fail(context, "Missing built-in template: " + farmId);
		}
		// Place cleanly above the GameTest floor with generous clearance.
		BlockPos origin = context.getAbsolutePos(new BlockPos(2, 2, 2));
		BlockPos tablePos = origin.offset(Direction.NORTH, FarmGeometry.FORWARD_GAP);
		FarmSite site = new FarmSite(tablePos, null, Direction.SOUTH, false);
		Box box = site.footprint(template);

		int minX = (int) Math.floor(box.minX) - 2;
		int maxX = (int) Math.ceil(box.maxX) + 2;
		int minY = (int) Math.floor(box.minY);
		int maxY = (int) Math.ceil(box.maxY) + 4;
		int minZ = (int) Math.floor(box.minZ) - 2;
		int maxZ = (int) Math.ceil(box.maxZ) + 2;

		// Force-load all chunks covering the structure so entity ticking never freezes across chunk borders.
		for (int cx = Math.floorDiv(minX, 16) - 1; cx <= Math.floorDiv(maxX, 16) + 1; cx++) {
			for (int cz = Math.floorDiv(minZ, 16) - 1; cz <= Math.floorDiv(maxZ, 16) + 1; cz++) {
				world.setChunkForced(cx, cz, true);
			}
		}

		// Clear entities & air space, build solid stone floor at minY - 1.
		Box clearBox = new Box(minX, minY - 1, minZ, maxX + 1, maxY + 1, maxZ + 1);
		for (var entity : world.getOtherEntities(null, clearBox)) {
			entity.discard();
		}
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				world.setBlockState(new BlockPos(x, minY - 1, z), Blocks.STONE.getDefaultState(), PLACE_FLAGS);
				for (int y = minY; y <= maxY; y++) {
					world.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState(), PLACE_FLAGS);
				}
			}
		}

		// Place every step identically to FarmBuilder.
		for (FarmStep step : template.steps()) {
			BlockPos target = site.target(template, step);
			if (step.isEntity()) {
				FarmSpawns.Result result = FarmSpawns.spawn(world, template, site, target, step);
				if (result != FarmSpawns.Result.PLACED && result != FarmSpawns.Result.PRESENT) {
					throw fail(context, farmId + ": entity spawn failed at " + target + " -> " + result);
				}
			} else if (step.state() != null) {
				world.setBlockState(target, site.orient(step.state()), PLACE_FLAGS);
			}
		}

		// Settle pass identically to FarmBuilder.settle.
		for (FarmStep step : template.steps()) {
			if (step.isEntity() || step.state() == null) {
				continue;
			}
			BlockPos pos = site.target(template, step);
			BlockState state = world.getBlockState(pos);
			if (!state.isAir()) {
				world.updateNeighbors(pos, state.getBlock());
			}
		}
		return new Placed(template, site, origin, box);
	}

	private static List<ItemEntity> droppedItems(ServerWorld world, Box box) {
		return world.getEntitiesByClass(ItemEntity.class, box, e -> !e.isRemoved());
	}

	private static int countItemInChest(ServerWorld world, BlockPos pos, Item item) {
		BlockState state = world.getBlockState(pos);
		if (state.getBlock() instanceof ChestBlock chestBlock) {
			Inventory inv = ChestBlock.getInventory(chestBlock, state, world, pos, true);
			if (inv != null) {
				int total = 0;
				for (int i = 0; i < inv.size(); i++) {
					ItemStack stack = inv.getStack(i);
					if (stack.isOf(item)) {
						total += stack.getCount();
					}
				}
				return total;
			}
		}
		BlockEntity be = world.getBlockEntity(pos);
		if (be instanceof Inventory inv) {
			int total = 0;
			for (int i = 0; i < inv.size(); i++) {
				ItemStack stack = inv.getStack(i);
				if (stack.isOf(item)) {
					total += stack.getCount();
				}
			}
			return total;
		}
		return 0;
	}

	private static int countAllItemsInCart(HopperMinecartEntity cart) {
		int total = 0;
		for (int i = 0; i < cart.size(); i++) {
			total += cart.getStack(i).getCount();
		}
		return total;
	}

	private static int countAllItemsInChest(ServerWorld world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		Inventory inv = state.getBlock() instanceof ChestBlock chestBlock
				? ChestBlock.getInventory(chestBlock, state, world, pos, true)
				: (world.getBlockEntity(pos) instanceof Inventory i ? i : null);
		if (inv == null) {
			return 0;
		}
		int total = 0;
		for (int i = 0; i < inv.size(); i++) {
			total += inv.getStack(i).getCount();
		}
		return total;
	}

	private static GameTestException fail(TestContext context, String message) {
		return new GameTestException(message);
	}

	private static void assertNoPoppedBlocks(TestContext context, ServerWorld world, Placed placed, String label) {
		List<ItemEntity> drops = droppedItems(world, placed.footprint());
		if (!drops.isEmpty()) {
			StringBuilder sb = new StringBuilder();
			for (ItemEntity drop : drops) {
				sb.append(drop.getStack()).append("@").append(drop.getBlockPos().subtract(placed.origin())).append(" ");
			}
			throw fail(context, label + ": blocks popped off after placement/settle: " + sb);
		}
	}

	private static void flipLever(TestContext context, ServerWorld world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		if (!(state.getBlock() instanceof LeverBlock lever)) {
			throw fail(context, "Expected lever at " + pos + " but found " + state);
		}
		lever.togglePower(state, world, pos, null);
	}

	// =========================================================================
	// 1. PUMPKIN & MELON FARM
	// =========================================================================
	@GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "01_pumpkin_melon", tickLimit = 500)
	public void pumpkinMelonFarmProducesAndCollects(TestContext context) {
		ServerWorld world = context.getWorld();
		Placed placed = placeStructure(context, "pumpkin_melon");
		BlockPos outputChest = placed.at(4, 0, 0);

		context.waitAndRun(15, () -> {
			assertNoPoppedBlocks(context, world, placed, "pumpkin_melon");
			// Mature all stems to age 7 so randomTicks attempt fruit growth immediately.
			for (FarmStep step : placed.template().steps()) {
				if (step.isEntity() || step.state() == null) {
					continue;
				}
				BlockPos pos = placed.site().target(placed.template(), step);
				BlockState st = world.getBlockState(pos);
				if (st.getBlock() instanceof StemBlock) {
					world.setBlockState(pos, st.with(StemBlock.AGE, 7), Block.NOTIFY_ALL);
				}
			}
		});

		// Fire randomTick on stems in 2 short waves, then let the hopper chain drain completely into the chest.
		for (int t = 20; t <= 40; t += 20) {
			context.waitAndRun(t, () -> {
				for (FarmStep step : placed.template().steps()) {
					if (step.isEntity() || step.state() == null) {
						continue;
					}
					BlockPos pos = placed.site().target(placed.template(), step);
					BlockState st = world.getBlockState(pos);
					if (st.getBlock() instanceof StemBlock) {
						for (int k = 0; k < 25; k++) {
							st = world.getBlockState(pos);
							if (st.getBlock() instanceof StemBlock) {
								st.randomTick(world, pos, world.random);
							}
						}
					}
				}
			});
		}

		context.waitAndRun(450, () -> {
			// Count pumpkins and melon slices in front chest (plus any still in transit inside central collector hoppers).
			int pumpkins = countItemInChest(world, outputChest, Items.PUMPKIN);
			int melons = countItemInChest(world, outputChest, Items.MELON_SLICE);
			for (int x = 1; x <= 8; x++) {
				pumpkins += countItemInChest(world, placed.at(x, 1, 1), Items.PUMPKIN);
				pumpkins += countItemInChest(world, placed.at(x, 1, 2), Items.PUMPKIN);
				melons += countItemInChest(world, placed.at(x, 1, 1), Items.MELON_SLICE);
				melons += countItemInChest(world, placed.at(x, 1, 2), Items.MELON_SLICE);
			}
			pumpkins += countItemInChest(world, placed.at(4, 0, 1), Items.PUMPKIN);
			melons += countItemInChest(world, placed.at(4, 0, 1), Items.MELON_SLICE);
			List<ItemEntity> stray = droppedItems(world, placed.footprint());
			if (pumpkins < 1 || melons < 1) {
				StringBuilder sb = new StringBuilder();
				for (int x = 1; x <= 8; x++) {
					sb.append("x").append(x).append("=[")
							.append(world.getBlockState(placed.at(x, 3, 1)).getBlock().getTranslationKey().replace("block.minecraft.", ""))
							.append("/")
							.append(world.getBlockState(placed.at(x, 3, 2)).getBlock().getTranslationKey().replace("block.minecraft.", ""))
							.append("] ");
				}
				throw fail(context, "pumpkin_melon: expected pumpkins>=1 and melon_slices>=1 in front chest, got pumpkins="
						+ pumpkins + ", melons=" + melons + ", stray=" + stray.size() + " rows=" + sb);
			}
			if (!stray.isEmpty()) {
				StringBuilder sb = new StringBuilder();
				for (ItemEntity e : stray) {
					sb.append(e.getStack()).append("@").append(e.getBlockPos().subtract(placed.origin())).append(" ");
				}
				throw fail(context, "pumpkin_melon: items stranded outside hoppers: " + sb);
			}
			context.complete();
		});
	}

	// =========================================================================
	// 2. KELP FARM
	// =========================================================================
	@GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "02_kelp", tickLimit = 350)
	public void kelpFarmHarvestsAndKeepsWaterSources(TestContext context) {
		ServerWorld world = context.getWorld();
		Placed placed = placeStructure(context, "kelp");
		BlockPos outputChest = placed.at(1, 0, 0);

		context.waitAndRun(15, () -> {
			assertNoPoppedBlocks(context, world, placed, "kelp");
		});

		// Grow kelp upwards realistically (y=2..3 -> reaches observer at y=4, which fires piston in 2 ticks!).
		for (int t = 25; t <= 160; t += 15) {
			context.waitAndRun(t, () -> {
				for (int x = 2; x <= 7; x++) {
					for (int y = 2; y <= 3; y++) {
						BlockPos pos = placed.at(x, y, 3);
						BlockState st = world.getBlockState(pos);
						if (st.getBlock() instanceof KelpBlock) {
							for (int k = 0; k < 20; k++) {
								st = world.getBlockState(pos);
								if (st.getBlock() instanceof KelpBlock) {
									st.randomTick(world, pos, world.random);
								}
							}
						}
					}
				}
			});
		}

		context.waitAndRun(290, () -> {
			int chestKelp = countItemInChest(world, outputChest, Items.KELP);
			int kelp = chestKelp;
			// Add any kelp currently riding down the top hopper line (2..7, 4, 2) and vertical chute at x=1.
			for (int x = 1; x <= 7; x++) {
				kelp += countItemInChest(world, placed.at(x, 4, 2), Items.KELP);
			}
			for (int y = 0; y <= 4; y++) {
				kelp += countItemInChest(world, placed.at(1, y, 1), Items.KELP);
			}
			List<ItemEntity> stray = droppedItems(world, placed.footprint());
			StringBuilder sb = new StringBuilder();
			for (ItemEntity e : stray) {
				sb.append(e.getStack()).append("@(")
						.append(String.format("%.2f,%.2f,%.2f", e.getX() - placed.origin().getX(), e.getY() - placed.origin().getY(), e.getZ() - placed.origin().getZ()))
						.append(") ");
			}
			if (chestKelp < 10 || kelp < 30) {
				throw fail(context, "kelp: chest=" + chestKelp + " totalCollected=" + kelp + " stray=" + stray.size() + " [" + sb + "]");
			}
			// Verify water tank sources at z=3 (y=2..4) did NOT disappear!
			for (int x = 2; x <= 7; x++) {
				for (int y = 2; y <= 4; y++) {
					BlockPos p = placed.at(x, y, 3);
					if (!world.getFluidState(p).isOf(Fluids.WATER) || !world.getFluidState(p).isStill()) {
						throw fail(context, "kelp: lost water source at rel " + p.subtract(placed.origin())
								+ " state=" + world.getBlockState(p) + " fluid=" + world.getFluidState(p));
					}
				}
			}
			context.complete();
		});
	}

	// =========================================================================
	// 3. WOOL FARM
	// =========================================================================
	@GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "03_wool", tickLimit = 260)
	public void woolFarmShearsAndCollectsViaStationaryCarts(TestContext context) {
		ServerWorld world = context.getWorld();
		Placed placed = placeStructure(context, "wool");
		BlockPos outputChest = placed.at(6, 0, 0);
		List<SheepEntity> sheepList = new ArrayList<>();

		context.waitAndRun(15, () -> {
			assertNoPoppedBlocks(context, world, placed, "wool");
			List<HopperMinecartEntity> carts = world.getEntitiesByClass(HopperMinecartEntity.class, placed.footprint().expand(1.0), e -> !e.isRemoved());
			if (carts.size() != 6) {
				throw fail(context, "wool: expected 6 stationary hopper minecarts, found " + carts.size());
			}
			// Spawn 6 blue sheep at the exact FarmMobs spots and load shears into all 6 dispensers.
			List<BlockPos> spots = FarmMobs.spots(placed.template(), FarmMobs.Mob.WOOL_SHEEP);
			if (spots.size() != 6) {
				throw fail(context, "wool: expected 6 FarmMobs spots, got " + spots.size());
			}
			for (BlockPos rel : spots) {
				BlockPos spot = placed.at(rel.getX(), rel.getY(), rel.getZ());
				SheepEntity sheep = EntityType.SHEEP.create(world);
				sheep.refreshPositionAndAngles(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0, 0);
				sheep.setColor(DyeColor.BLUE);
				sheep.setSheared(false);
				world.spawnEntity(sheep);
				sheepList.add(sheep);
			}
			int dispensersLoaded = 0;
			for (FarmStep step : placed.template().steps()) {
				if (!step.isEntity() && step.state() != null && step.state().getBlock() instanceof DispenserBlock) {
					BlockPos dp = placed.site().target(placed.template(), step);
					if (world.getBlockEntity(dp) instanceof DispenserBlockEntity dbe) {
						dbe.setStack(0, new ItemStack(Items.SHEARS));
						dispensersLoaded++;
					}
				}
			}
			if (dispensersLoaded != 6) {
				throw fail(context, "wool: expected 6 dispensers, found " + dispensersLoaded);
			}
		});

		// Simulate all 6 sheep eating their grass block (exactly what EatGrassGoal does: GRASS_BLOCK -> DIRT).
		context.waitAndRun(35, () -> {
			for (SheepEntity sheep : sheepList) {
				BlockPos under = sheep.getBlockPos().down();
				if (!world.getBlockState(under).isOf(Blocks.GRASS_BLOCK)) {
					throw fail(context, "wool: sheep not standing on grass_block at rel "
							+ under.subtract(placed.origin()) + " found " + world.getBlockState(under));
				}
				world.setBlockState(under, Blocks.DIRT.getDefaultState(), Block.NOTIFY_ALL);
			}
		});

		context.waitAndRun(200, () -> {
			int shearedCount = 0;
			for (SheepEntity sheep : sheepList) {
				if (sheep.isSheared()) {
					shearedCount++;
				}
			}
			int wool = countItemInChest(world, outputChest, Items.BLUE_WOOL);
			List<HopperMinecartEntity> carts = world.getEntitiesByClass(HopperMinecartEntity.class, placed.footprint().expand(1.0), e -> !e.isRemoved());
			List<ItemEntity> stray = droppedItems(world, placed.footprint());
			if (shearedCount != 6) {
				throw fail(context, "wool: expected all 6 sheep sheared by dispensers, got " + shearedCount);
			}
			if (wool < 6) {
				StringBuilder sb = new StringBuilder();
				for (ItemEntity e : stray) {
					sb.append(e.getStack()).append("@(")
							.append(String.format("%.2f,%.2f,%.2f", e.getX() - placed.origin().getX(), e.getY() - placed.origin().getY(), e.getZ() - placed.origin().getZ()))
							.append(") ");
				}
				StringBuilder cb = new StringBuilder();
				for (HopperMinecartEntity c : carts) {
					cb.append(String.format("(%.2f,%.2f,%.2f,inv=%d)", c.getX() - placed.origin().getX(), c.getY() - placed.origin().getY(), c.getZ() - placed.origin().getZ(), countAllItemsInCart(c))).append(" ");
				}
				throw fail(context, "wool: expected >=6 blue wool in front double chest, got " + wool
						+ " stray=[" + sb + "] carts=[" + cb + "]");
			}
			if (carts.size() != 6) {
				throw fail(context, "wool: lost hopper minecarts, remaining=" + carts.size());
			}
			context.complete();
		});
	}

	// =========================================================================
	// 4. MOSS & BONE MEAL FARM (ZERO water bucket setup, 2-sided 2-pulse 16-block, NET-POSITIVE!)
	// =========================================================================
	@GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "04_moss_bonemeal", tickLimit = 1850)
	public void mossBonemealFarmIsSelfFlushingAndNetPositive(TestContext context) {
		ServerWorld world = context.getWorld();
		Placed placed = placeStructure(context, "moss_bonemeal");
		BlockPos outputChest = placed.at(3, 1, 0);
		BlockPos starterChest = placed.at(4, 4, 0);
		BlockPos mossDispenserPos = placed.at(4, 3, 6);
		BlockPos refillDropperPos = placed.at(4, 2, 6);
		BlockPos leverPos = placed.at(8, 1, 0);

		context.waitAndRun(25, () -> {
			assertNoPoppedBlocks(context, world, placed, "moss_bonemeal");
			// Sticky pistons should already have closed the 5 water gates on settle (chamber dry at rest!).
			if (!world.getFluidState(placed.at(4, 5, 6)).isEmpty()) {
				throw fail(context, "moss_bonemeal: chamber flooded while idle! fluid=" + world.getFluidState(placed.at(4, 5, 6)));
			}
			// Load ONLY 16 starter bone meal into the front chest — ZERO water buckets needed!
			if (!(world.getBlockEntity(starterChest) instanceof ChestBlockEntity starter)) {
				throw fail(context, "moss_bonemeal: missing starter chest at " + starterChest);
			}
			starter.setStack(0, new ItemStack(Items.BONE_MEAL, 16));
		});

		// Turn ON lever after bone meal reaches the upward moss dispenser.
		context.waitAndRun(95, () -> {
			int loadedMeal = countItemInChest(world, mossDispenserPos, Items.BONE_MEAL);
			if (loadedMeal < 1) {
				throw fail(context, "moss_bonemeal: starter bone meal did not transfer to moss dispenser!");
			}
			flipLever(context, world, leverPos);
		});

		// Run 10 full cycles (72+72=144 ticks/cycle -> 1440 ticks), then turn OFF lever so water gates close cleanly.
		context.waitAndRun(1535, () -> {
			flipLever(context, world, leverPos);
		});

		context.waitAndRun(1750, () -> {
			// Check BOTH lava strips did NOT turn into obsidian!
			for (int gz : new int[]{2, 10}) {
				for (int x : new int[]{2, 3, 5, 6}) {
					BlockState lavaState = world.getBlockState(placed.at(x, 5, gz));
					if (lavaState.isOf(Blocks.OBSIDIAN) || lavaState.isOf(Blocks.COBBLESTONE)) {
						throw fail(context, "moss_bonemeal: lava source ruined at (" + x + ",5," + gz + "): " + lavaState);
					}
				}
			}
			// Check ALL FOUR stone rows (z=4,5,7,8) replenished cleanly!
			int stoneOrMoss = 0;
			for (int z : new int[]{4, 5, 7, 8}) {
				for (int x : new int[]{2, 3, 5, 6}) {
					BlockState st = world.getBlockState(placed.at(x, 4, z));
					if (st.isOf(Blocks.STONE) || st.isOf(Blocks.MOSS_BLOCK)) {
						stoneOrMoss++;
					}
				}
			}
			if (stoneOrMoss < 12) {
				throw fail(context, "moss_bonemeal: stone generators failed to replenish 16-block bed, count=" + stoneOrMoss);
			}
			// Check sticky-piston water gates closed cleanly when lever turned OFF!
			if (!world.getFluidState(placed.at(4, 5, 6)).isEmpty()) {
				StringBuilder powered = new StringBuilder();
				for (int y = 0; y <= 7; y++) {
					for (int z = 0; z <= 12; z++) {
						for (int x = 0; x <= 9; x++) {
							BlockState st = world.getBlockState(placed.at(x, y, z));
							if ((st.contains(Properties.POWER) && st.get(Properties.POWER) > 0)
									|| (st.contains(Properties.POWERED) && st.get(Properties.POWERED))
									|| (st.contains(Properties.LIT) && st.get(Properties.LIT))) {
								powered.append("(").append(x).append(",").append(y).append(",").append(z).append(")=")
										.append(st.getBlock().getTranslationKey().replace("block.minecraft.", ""))
										.append(st.contains(Properties.POWER) ? ":" + st.get(Properties.POWER) : "")
										.append(" ");
							}
						}
					}
				}
				throw fail(context, "moss_bonemeal: flush water did not shut off after lever OFF! fluid="
						+ world.getFluidState(placed.at(4, 5, 6))
						+ " powered=[" + powered + "]"
						+ " outChest=" + countItemInChest(world, outputChest, Items.BONE_MEAL));
			}
			// Count ALL bone meal across the entire system to prove NET-POSITIVE production + real front output!
			int outputMeal = countItemInChest(world, outputChest, Items.BONE_MEAL);
			int totalMeal = outputMeal
					+ countItemInChest(world, starterChest, Items.BONE_MEAL)
					+ countItemInChest(world, mossDispenserPos, Items.BONE_MEAL)
					+ countItemInChest(world, refillDropperPos, Items.BONE_MEAL)
					+ countItemInChest(world, placed.at(3, 1, 1), Items.BONE_MEAL);
			for (int z = 0; z <= 5; z++) {
				totalMeal += countItemInChest(world, placed.at(4, 3, z), Items.BONE_MEAL);
			}
			for (int z = 1; z <= 8; z++) {
				totalMeal += countItemInChest(world, placed.at(1, 2, z), Items.BONE_MEAL);
			}
			totalMeal += countItemInChest(world, placed.at(2, 2, 1), Items.BONE_MEAL);
			totalMeal += countItemInChest(world, placed.at(3, 2, 1), Items.BONE_MEAL);
			totalMeal += countItemInChest(world, placed.at(2, 2, 6), Items.BONE_MEAL);
			totalMeal += countItemInChest(world, placed.at(3, 2, 6), Items.BONE_MEAL);

			int compLevels = 0;
			int compHoppers = 0;
			for (int z : new int[]{4, 5, 6, 7, 8}) {
				BlockState comp = world.getBlockState(placed.at(1, 3, z));
				if (comp.getBlock() instanceof ComposterBlock) {
					compLevels += comp.get(ComposterBlock.LEVEL);
				}
				compHoppers += countAllItemsInChest(world, placed.at(1, 4, z));
			}
			if (outputMeal < 2) {
				throw fail(context, "moss_bonemeal: expected >=2 bone meal in front output chest, got " + outputMeal
						+ " (totalMeal=" + totalMeal + ", compLevels=" + compLevels + ", compHoppers=" + compHoppers
						+ ", aboveMoss=" + world.getBlockState(placed.at(4, 5, 6)) + ")");
			}
			if (totalMeal <= 16) {
				List<ItemEntity> stray = droppedItems(world, placed.footprint());
				int mossLeft = 0;
				int stoneLeft = 0;
				for (int z : new int[]{4, 5, 7, 8}) {
					for (int x : new int[]{2, 3, 5, 6}) {
						BlockState st = world.getBlockState(placed.at(x, 4, z));
						if (st.isOf(Blocks.MOSS_BLOCK)) mossLeft++;
						else if (st.isOf(Blocks.STONE)) stoneLeft++;
					}
				}
				throw fail(context, "moss_bonemeal: NOT net-positive! Started with 16 bone meal, ended with totalMeal="
						+ totalMeal + " (outputChest=" + outputMeal + ", dispenser=" + countItemInChest(world, mossDispenserPos, Items.BONE_MEAL)
						+ ", dropper=" + countItemInChest(world, refillDropperPos, Items.BONE_MEAL)
						+ ", compLevels=" + compLevels + ", compHoppers=" + compHoppers
						+ ", stray=" + stray.size() + ", stoneLeft=" + stoneLeft + ", mossLeft=" + mossLeft + ")");
			}
			// Verify no redstone components were washed away!
			for (FarmStep step : placed.template().steps()) {
				if (!step.isEntity() && step.state() != null) {
					Block b = step.state().getBlock();
					if (b == Blocks.REDSTONE_WIRE || b == Blocks.REPEATER || b == Blocks.COMPARATOR || b == Blocks.LEVER) {
						BlockPos p = placed.site().target(placed.template(), step);
						if (!world.getBlockState(p).isOf(b)) {
							throw fail(context, "moss_bonemeal: redstone component " + b + " lost at rel "
									+ p.subtract(placed.origin()) + " (now " + world.getBlockState(p) + ")");
						}
					}
				}
			}
			context.complete();
		});
	}

	// =========================================================================
	// 5. VILLAGER TRADING HALL
	// =========================================================================
	@GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "05_trading_hall", tickLimit = 300)
	public void villagerTradingHallHas8WorkstationsAndClaimsProfessions(TestContext context) {
		ServerWorld world = context.getWorld();
		Placed placed = placeStructure(context, "villager_trading_hall");
		List<VillagerEntity> villagers = new ArrayList<>();

		context.waitAndRun(15, () -> {
			assertNoPoppedBlocks(context, world, placed, "villager_trading_hall");
			// Verify 8 distinct workstations.
			Set<Block> workstations = new HashSet<>();
			Set<Block> expected = Set.of(
					Blocks.LECTERN, Blocks.FLETCHING_TABLE, Blocks.COMPOSTER, Blocks.SMITHING_TABLE,
					Blocks.BLAST_FURNACE, Blocks.GRINDSTONE, Blocks.BREWING_STAND, Blocks.STONECUTTER);
			for (FarmStep step : placed.template().steps()) {
				if (!step.isEntity() && step.state() != null && expected.contains(step.state().getBlock())) {
					workstations.add(step.state().getBlock());
				}
			}
			if (workstations.size() != 8) {
				throw fail(context, "villager_trading_hall: expected 8 distinct workstations, got " + workstations);
			}
			// Verify watertight roof over interior (x=1..9, z=1..7).
			for (int x = 1; x <= 9; x++) {
				for (int z = 1; z <= 7; z++) {
					if (world.isSkyVisible(placed.at(x, 1, z))) {
						throw fail(context, "villager_trading_hall: sky visible (roof hole) at rel (" + x + ",1," + z + ")");
					}
				}
			}
			// Spawn 8 villagers at FarmMobs spots during daytime.
			world.setTimeOfDay(6000);
			List<BlockPos> spots = FarmMobs.spots(placed.template(), FarmMobs.Mob.TRADING_VILLAGER);
			if (spots.size() != 8) {
				throw fail(context, "villager_trading_hall: expected 8 spots, got " + spots.size());
			}
			for (BlockPos rel : spots) {
				BlockPos spot = placed.at(rel.getX(), rel.getY(), rel.getZ());
				VillagerEntity v = EntityType.VILLAGER.create(world);
				v.refreshPositionAndAngles(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0, 0);
				world.spawnEntity(v);
				villagers.add(v);
			}
		});

		context.waitAndRun(240, () -> {
			Set<VillagerProfession> professions = new HashSet<>();
			int aliveInside = 0;
			for (VillagerEntity v : villagers) {
				if (v.isAlive() && placed.footprint().expand(0.5).contains(v.getPos())) {
					aliveInside++;
				}
				VillagerProfession prof = v.getVillagerData().getProfession();
				if (prof != VillagerProfession.NONE) {
					professions.add(prof);
				}
			}
			if (aliveInside != 8) {
				throw fail(context, "villager_trading_hall: expected 8 villagers alive inside stalls, got " + aliveInside);
			}
			if (professions.size() < 4) {
				throw fail(context, "villager_trading_hall: villagers failed to claim distinct workstations, claimed=" + professions);
			}
			context.complete();
		});
	}

	// =========================================================================
	// 6. STORAGE ROOM
	// =========================================================================
	@GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "06_storage_room", tickLimit = 60)
	public void storageRoomIsRainproofAndEveryChestOpens(TestContext context) {
		ServerWorld world = context.getWorld();
		Placed placed = placeStructure(context, "storage_room");

		context.waitAndRun(35, () -> {
			assertNoPoppedBlocks(context, world, placed, "storage_room");
			for (int x = 1; x <= 9; x++) {
				for (int z = 1; z <= 7; z++) {
					BlockPos p = placed.at(x, 1, z);
					if (world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, p.getX(), p.getZ()) <= p.getY()) {
						throw fail(context, "storage_room: roof hole (rain enters) at rel (" + x + ",1," + z + ")");
					}
				}
			}
			int chests = 0;
			for (FarmStep step : placed.template().steps()) {
				if (!step.isEntity() && step.state() != null && step.state().getBlock() instanceof ChestBlock) {
					BlockPos p = placed.site().target(placed.template(), step);
					chests++;
					if (ChestBlock.isChestBlocked(world, p)) {
						throw fail(context, "storage_room: chest blocked at rel " + p.subtract(placed.origin())
								+ " above=" + world.getBlockState(p.up()));
					}
				}
			}
			if (chests < 48) {
				throw fail(context, "storage_room: expected >=48 chest blocks (24 double chests), got " + chests);
			}
			for (FarmStep step : placed.template().steps()) {
				if (!step.isEntity() && step.state() != null && step.state().isOf(Blocks.ENDER_CHEST)) {
					throw fail(context, "storage_room: ender chest should not be present");
				}
			}
			context.complete();
		});
	}

	// =========================================================================
	// 7. AUTO POTION BREWER
	// =========================================================================
	@GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "07_auto_brewer", tickLimit = 600)
	public void autoBrewerBrewsPotionsWithOpenInfiniteWaterAndCauldrons(TestContext context) {
		ServerWorld world = context.getWorld();
		Placed placed = placeStructure(context, "auto_brewer");
		BlockPos standPos = placed.at(5, 2, 2);
		BlockPos bottlesChest = placed.at(4, 3, 2);
		BlockPos blazeChest = placed.at(6, 3, 2);
		BlockPos ingredientChest = placed.at(5, 4, 2);
		BlockPos outputChest = placed.at(5, 1, 1);
		BlockPos leverPos = placed.at(7, 1, 1);

		context.waitAndRun(15, () -> {
			assertNoPoppedBlocks(context, world, placed, "auto_brewer");
			// Verify open 2x2 infinite water source at (1..2, 1, 1..2) with air above (no blocking cauldron!)
			for (int wx : new int[]{1, 2}) {
				for (int wz : new int[]{1, 2}) {
					BlockPos wp = placed.at(wx, 1, wz);
					if (!world.getFluidState(wp).isOf(Fluids.WATER) || !world.getFluidState(wp).isStill()) {
						throw fail(context, "auto_brewer: missing still water at rel (" + wx + ",1," + wz + ")");
					}
					if (!world.getBlockState(wp.up()).isAir()) {
						throw fail(context, "auto_brewer: infinite water blocked above at rel (" + wx + ",2," + wz + ") by " + world.getBlockState(wp.up()));
					}
				}
			}
			// Verify 2 visible cauldrons cleanly placed behind the water pool at (1,2,3) and (2,2,3)!
			for (int cx : new int[]{1, 2}) {
				if (!world.getBlockState(placed.at(cx, 2, 3)).isOf(Blocks.CAULDRON) || !world.getBlockState(placed.at(cx, 3, 3)).isAir()) {
					throw fail(context, "auto_brewer: missing open visible cauldron at rel (" + cx + ",2,3)");
				}
			}
			// Load 3 water bottles, blaze powder, and nether wart.
			ChestBlockEntity bottles = (ChestBlockEntity) world.getBlockEntity(bottlesChest);
			for (int i = 0; i < 3; i++) {
				bottles.setStack(i, PotionContentsComponent.createStack(Items.POTION, Potions.WATER));
			}
			((ChestBlockEntity) world.getBlockEntity(blazeChest)).setStack(0, new ItemStack(Items.BLAZE_POWDER, 4));
			((ChestBlockEntity) world.getBlockEntity(ingredientChest)).setStack(0, new ItemStack(Items.NETHER_WART, 1));
		});

		// Vanilla brewing takes 400 ticks; check at tick 470 that potions brewed & stayed locked while lever OFF.
		context.waitAndRun(470, () -> {
			if (countItemInChest(world, outputChest, Items.POTION) != 0) {
				throw fail(context, "auto_brewer: output drained prematurely while drain lever was OFF!");
			}
			BrewingStandBlockEntity stand = (BrewingStandBlockEntity) world.getBlockEntity(standPos);
			int awkward = 0;
			for (int i = 0; i < 3; i++) {
				ItemStack st = stand.getStack(i);
				PotionContentsComponent contents = st.get(DataComponentTypes.POTION_CONTENTS);
				if (st.isOf(Items.POTION) && contents != null && contents.matches(Potions.AWKWARD)) {
					awkward++;
				}
			}
			if (awkward != 3) {
				throw fail(context, "auto_brewer: expected 3 awkward potions in brewing stand, got " + awkward
						+ " (slots=" + stand.getStack(0) + ", " + stand.getStack(1) + ", " + stand.getStack(2)
						+ ", ing=" + stand.getStack(3) + ", fuel=" + stand.getStack(4) + ")");
			}
			// Flip lever ON to drain finished potions!
			flipLever(context, world, leverPos);
		});

		context.waitAndRun(540, () -> {
			int out = countItemInChest(world, outputChest, Items.POTION);
			if (out != 3) {
				throw fail(context, "auto_brewer: expected 3 finished potions drained to output chest, got " + out);
			}
			context.complete();
		});
	}

	// =========================================================================
	// 8. ENCHANTING ROOM
	// =========================================================================
	@GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "08_enchanting_room", tickLimit = 60)
	public void enchantingRoomReachesLevel30AndIsRainproof(TestContext context) {
		ServerWorld world = context.getWorld();
		Placed placed = placeStructure(context, "enchanting_room");
		BlockPos tablePos = placed.at(3, 1, 3);

		context.waitAndRun(25, () -> {
			assertNoPoppedBlocks(context, world, placed, "enchanting_room");
			if (!world.getBlockState(tablePos).isOf(Blocks.ENCHANTING_TABLE)) {
				throw fail(context, "enchanting_room: missing enchanting table at " + tablePos);
			}
			int power = 0;
			for (BlockPos offset : EnchantingTableBlock.POWER_PROVIDER_OFFSETS) {
				if (EnchantingTableBlock.canAccessPowerProvider(world, tablePos, offset)) {
					power++;
				}
			}
			if (power < 15) {
				throw fail(context, "enchanting_room: expected >=15 unobstructed bookshelves (level 30), got " + power);
			}
			for (int x = 1; x <= 5; x++) {
				for (int z = 1; z <= 5; z++) {
					BlockPos p = placed.at(x, 1, z);
					if (world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, p.getX(), p.getZ()) <= p.getY()) {
						throw fail(context, "enchanting_room: roof hole at rel (" + x + ",1," + z + ")");
					}
				}
			}
			context.complete();
		});
	}

	// =========================================================================
	// 9. SUPER COMPOSTER
	// =========================================================================
	@GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "09_super_composter", tickLimit = 320)
	public void superComposterTurnsOrganicsIntoBoneMeal(TestContext context) {
		ServerWorld world = context.getWorld();
		Placed placed = placeStructure(context, "super_composter");
		BlockPos outputChest = placed.at(2, 0, 0);
		BlockPos inputLeft = placed.at(1, 4, 2);
		BlockPos inputRight = placed.at(4, 4, 2);

		context.waitAndRun(15, () -> {
			assertNoPoppedBlocks(context, world, placed, "super_composter");
			Inventory left = ChestBlock.getInventory((ChestBlock) world.getBlockState(inputLeft).getBlock(),
					world.getBlockState(inputLeft), world, inputLeft, true);
			Inventory right = ChestBlock.getInventory((ChestBlock) world.getBlockState(inputRight).getBlock(),
					world.getBlockState(inputRight), world, inputRight, true);
			left.setStack(0, new ItemStack(Items.MOSS_BLOCK, 64));
			right.setStack(0, new ItemStack(Items.MOSS_BLOCK, 64));
		});

		context.waitAndRun(280, () -> {
			int boneMeal = countItemInChest(world, outputChest, Items.BONE_MEAL);
			if (boneMeal < 6) {
				throw fail(context, "super_composter: expected >=6 bone meal in front output chest, got " + boneMeal);
			}
			context.complete();
		});
	}

	// =========================================================================
	// 10. STARTER HOUSE
	// =========================================================================
	@GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "10_starter_house", tickLimit = 60)
	public void starterHouseIsRainproofAndIntact(TestContext context) {
		ServerWorld world = context.getWorld();
		Placed placed = placeStructure(context, "starter_house");

		context.waitAndRun(35, () -> {
			assertNoPoppedBlocks(context, world, placed, "starter_house");
			// Check every interior column (x=2..6, z=2..6) has solid overhead roof (zero rain leaks!).
			for (int x = 2; x <= 6; x++) {
				for (int z = 2; z <= 6; z++) {
					BlockPos p = placed.at(x, 1, z);
					if (world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, p.getX(), p.getZ()) <= p.getY()) {
						throw fail(context, "starter_house: roof hole (rain enters) at rel (" + x + ",1," + z + ")");
					}
				}
			}
			// Check beds, chests, crafting table, furnace exist.
			int beds = 0;
			int chests = 0;
			for (FarmStep step : placed.template().steps()) {
				if (!step.isEntity() && step.state() != null) {
					BlockPos p = placed.site().target(placed.template(), step);
					BlockState st = world.getBlockState(p);
					if (st.getBlock() instanceof BedBlock) {
						beds++;
					} else if (st.getBlock() instanceof ChestBlock) {
						chests++;
					}
				}
			}
			if (beds < 2 || chests < 4) {
				throw fail(context, "starter_house: missing interior furniture, beds=" + beds + ", chests=" + chests);
			}
			context.complete();
		});
	}
}
