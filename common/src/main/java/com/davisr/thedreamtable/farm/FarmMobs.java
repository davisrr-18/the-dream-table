package com.davisr.thedreamtable.farm;

import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/** The mobs a built-in farm needs and a player can buy for a finished one: their price, limit and place in the design. */
public final class FarmMobs {
	/** How many food items feeding one animal costs (double the vanilla breeding cost). */
	public static final int FOOD_PER_ANIMAL = 2;

	public enum Mob {
		VILLAGER("iron_golem", EntityType.VILLAGER, Items.EMERALD, 16, 24, null),
		ZOMBIE("iron_golem", EntityType.ZOMBIE, Items.ROTTEN_FLESH, 32, 4, null),
		CHICKEN("chicken", EntityType.CHICKEN, Items.EGG, 8, 16, Items.WHEAT_SEEDS),
		BEE("honey", EntityType.BEE, Items.POPPY, 8, 10, null),
		COW("animal", EntityType.COW, Items.WHEAT, 16, 16, Items.WHEAT),
		SHEEP("animal", EntityType.SHEEP, Items.WHEAT, 16, 16, Items.WHEAT),
		PIG("animal", EntityType.PIG, Items.CARROT, 16, 16, Items.CARROT),
		TRADING_VILLAGER("villager_trading_hall", EntityType.VILLAGER, Items.EMERALD, 16, 8, null),
		WOOL_SHEEP("wool", EntityType.SHEEP, Items.WHEAT, 16, 6, null);

		private final String farmId;
		private final EntityType<?> type;
		private final Item item;
		private final int price;
		private final int max;
		private final Item food;

		Mob(String farmId, EntityType<?> type, Item item, int price, int max, Item food) {
			this.farmId = farmId;
			this.type = type;
			this.item = item;
			this.price = price;
			this.max = max;
			this.food = food;
		}

		public String farmId() {
			return farmId;
		}

		public EntityType<?> type() {
			return type;
		}

		/** Whether the farm takes only one of its animals at a time: with this one in it, the others are refused. */
		public boolean exclusive() {
			return farmId.equals("animal");
		}

		/** The item the player pays with. */
		public Item item() {
			return item;
		}

		/** How many of {@link #item} one mob costs. */
		public int price() {
			return price;
		}

		/** The most of this mob one farm takes. */
		public int max() {
			return max;
		}

		/** The item that breeds this mob, or null when the mob can't be fed from Farm Controls. */
		public Item food() {
			return food;
		}

		public boolean canFeed() {
			return food != null;
		}

		/** Whether each spawn spot is an individual stall that should be filled unoccupied stalls first. */
		public boolean onePerSpot() {
			return this == TRADING_VILLAGER || this == WOOL_SHEEP;
		}
	}

	private FarmMobs() {
	}

	/** How many animals to feed: what was asked, no more than are ready or than the room for their babies, always even. */
	public static int feedable(int wanted, int ready, int room) {
		return Math.min(Math.min(wanted, ready), Math.max(0, Math.min(room, Integer.MAX_VALUE / 2)) * 2) & ~1;
	}

	/** The mobs sold for a farm, by its id; empty for a farm that needs none. */
	public static List<Mob> of(String farmId) {
		List<Mob> mobs = new ArrayList<>();
		for (Mob mob : Mob.values()) {
			if (mob.farmId.equals(farmId)) {
				mobs.add(mob);
			}
		}
		return mobs;
	}

	/** The Animal Farm mob for a saved or wire key ("cow", "sheep", "pig"), or null when absent or unknown. */
	public static @Nullable Mob animalOf(@Nullable String key) {
		if (key == null || key.isEmpty()) {
			return null;
		}
		return switch (key.toLowerCase(Locale.ROOT)) {
			case "cow" -> Mob.COW;
			case "sheep" -> Mob.SHEEP;
			case "pig" -> Mob.PIG;
			default -> null;
		};
	}

	/** Saved/wire key for an Animal Farm mob, or null for any other mob. */
	public static @Nullable String animalKey(@Nullable Mob mob) {
		return mob != null && mob.exclusive() ? mob.name().toLowerCase(Locale.ROOT) : null;
	}

	/** Whether {@code mob} is a valid animal identity for a farm of {@code farmId}. */
	public static boolean isAnimalChoice(String farmId, @Nullable Mob mob) {
		return mob != null && mob.exclusive() && mob.farmId.equals(FarmTemplates.baseId(farmId));
	}

	/** Another Animal Farm kind currently alive inside the farm that blocks {@code mob}, or null when none does. */
	public static @Nullable Mob otherAnimalPresent(Mob mob, Collection<Mob> present) {
		for (Mob other : present) {
			if (other != null && other != mob && other.exclusive()) {
				return other;
			}
		}
		return null;
	}

	/** Whether {@code mob} may be chosen for a farm of {@code farmId} containing {@code present} animals. */
	public static boolean canChooseAnimal(String farmId, @Nullable Mob mob, Collection<Mob> present) {
		return isAnimalChoice(farmId, mob) && otherAnimalPresent(mob, present) == null;
	}

	/** Whether buying or feeding {@code mob} is allowed for a farm whose saved animal choice is {@code chosen}. */
	public static boolean allowedForChoice(Mob mob, @Nullable Mob chosen) {
		return !mob.exclusive() || chosen == null || chosen == mob;
	}

	/** The Animal Farm's title once {@code animal} is chosen ("Cow Farm", "Sheep Farm", "Pig Farm"). */
	public static Text farmTitle(Mob animal) {
		return Text.translatable("farm.the_dream_table.animal." + animal.name().toLowerCase(Locale.ROOT));
	}

	/** Finished farm display name: custom name wins, then chosen animal, then the farm's own name. */
	public static Text finishedName(@Nullable String customName, String farmId, @Nullable Mob animal) {
		if (customName != null && !customName.isBlank()) {
			return Text.literal(customName);
		}
		if (isAnimalChoice(farmId, animal)) {
			return farmTitle(animal);
		}
		FarmOptions.FarmOption option = FarmOptions.byId(farmId).orElse(null);
		return option != null ? option.title() : FarmTemplates.isImported(farmId)
				? Text.literal(farmId.substring(ImportedStructures.ID_PREFIX.length()))
				: Text.translatable("gui.the_dream_table.retired_name");
	}

	/** Where the mob stands, in the design's own coordinates; empty when the design has no such place. */
	public static List<BlockPos> spots(FarmTemplate template, Mob mob) {
		Map<BlockPos, FarmStep> blocks = new HashMap<>();
		for (FarmStep step : template.steps()) {
			if (!step.isEntity() && step.state() != null) {
				blocks.put(new BlockPos(step.x(), step.y(), step.z()), step);
			}
		}
		return switch (mob) {
			case VILLAGER -> bedPods(template);
			// The scare zombie floats on a water column under a slab roof, between two pods.
			case ZOMBIE -> above(template, step -> {
				BlockPos pos = new BlockPos(step.x(), step.y(), step.z());
				FarmStep roof = blocks.get(pos.up(3));
				return step.state().isOf(Blocks.WATER) && !blocks.containsKey(pos.up()) && !blocks.containsKey(pos.up(2))
						&& roof != null && roof.state().getBlock() instanceof SlabBlock;
			});
			case CHICKEN -> {
				int top = template.steps().stream().filter(step -> !step.isEntity() && step.state() != null && step.state().isOf(Blocks.HOPPER))
						.mapToInt(FarmStep::y).max().orElse(Integer.MIN_VALUE);
				yield above(template, step -> step.y() == top && step.state().isOf(Blocks.HOPPER));
			}
			// A poppy has no collision, so the bee spawns inside its block, in front of a nest.
			case BEE -> template.steps().stream().filter(step -> !step.isEntity() && step.state() != null && step.state().isOf(Blocks.POPPY))
					.map(step -> new BlockPos(step.x(), step.y(), step.z())).toList();
			// The adults stand on the chains over the kill chamber. Matched by name: the chain block was renamed in 1.21.9.
			case COW, SHEEP, PIG -> above(template, step -> Registries.BLOCK.getId(step.state().getBlock()).getPath().endsWith("chain"));
			// Each trading stall sits directly behind its top trapdoor counter (trapdoors face into the central walkway).
			case TRADING_VILLAGER -> template.steps().stream()
					.filter(step -> !step.isEntity() && step.state() != null && step.state().getBlock() instanceof TrapdoorBlock)
					.map(step -> new BlockPos(step.x(), step.y() - 1, step.z()).offset(step.state().get(TrapdoorBlock.FACING).getOpposite()))
					.sorted(Comparator.comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getY).thenComparingInt(BlockPos::getZ))
					.toList();
			// Each sheep pod sits directly in front of its shearing dispenser.
			case WOOL_SHEEP -> template.steps().stream()
					.filter(step -> !step.isEntity() && step.state() != null && step.state().getBlock() instanceof DispenserBlock)
					.map(step -> new BlockPos(step.x(), step.y(), step.z()).offset(step.state().get(DispenserBlock.FACING)))
					.sorted(Comparator.comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getY).thenComparingInt(BlockPos::getZ))
					.toList();
		};
	}

	private static List<BlockPos> above(FarmTemplate template, Predicate<FarmStep> match) {
		return template.steps().stream().filter(step -> !step.isEntity() && step.state() != null).filter(match)
				.map(step -> new BlockPos(step.x(), step.y() + 1, step.z())).toList();
	}

	/** The middle of each group of beds: beds within three blocks of each other share a pod. */
	private static List<BlockPos> bedPods(FarmTemplate template) {
		List<int[]> pods = new ArrayList<>();
		for (FarmStep step : template.steps()) {
			if (step.isEntity() || step.state() == null || !(step.state().getBlock() instanceof BedBlock)) {
				continue;
			}
			int[] pod = pods.stream()
					.filter(box -> step.x() >= box[0] - 3 && step.x() <= box[1] + 3 && step.z() >= box[2] - 3 && step.z() <= box[3] + 3)
					.findFirst().orElse(null);
			if (pod == null) {
				pods.add(new int[]{step.x(), step.x(), step.z(), step.z(), step.y()});
			} else {
				pod[0] = Math.min(pod[0], step.x());
				pod[1] = Math.max(pod[1], step.x());
				pod[2] = Math.min(pod[2], step.z());
				pod[3] = Math.max(pod[3], step.z());
			}
		}
		return pods.stream().map(box -> new BlockPos((box[0] + box[1]) / 2, box[4], (box[2] + box[3]) / 2)).toList();
	}
}
