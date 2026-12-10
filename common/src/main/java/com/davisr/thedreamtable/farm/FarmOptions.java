package com.davisr.thedreamtable.farm;

import net.minecraft.item.Item;
import net.minecraft.item.Items;

import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.List;
import java.util.Optional;

public final class FarmOptions {
	/**
	 * A farm in the menu. {@code intendedDimension} is the dimension the farm is designed for, or null when it works
	 * anywhere; the table refuses to place it in any other one (see {@code SessionAreas.problemAt}), and it is never saved.
	 */
	public record FarmOption(String id, Item icon, String translationKey, String literalName, RegistryKey<World> intendedDimension) {
		public FarmOption(String id, Item icon, String translationKey) {
			this(id, icon, translationKey, null, null);
		}

		public FarmOption(String id, Item icon, String translationKey, String literalName) {
			this(id, icon, translationKey, literalName, null);
		}

		public FarmOption intendedIn(RegistryKey<World> dimension) {
			return new FarmOption(id, icon, translationKey, literalName, dimension);
		}

		/** True when the farm names a dimension and the player is placing it in another one. */
		public boolean outsideIntendedDimension(RegistryKey<World> current) {
			return intendedDimension != null && !intendedDimension.equals(current);
		}

		public Text title() {
			if (literalName != null && !literalName.isBlank()) {
				return Text.literal(literalName);
			}
			return Text.translatable(translationKey);
		}
	}

	public static final FarmOption SUGAR_CANE = new FarmOption("sugarcane", Items.SUGAR_CANE, "farm.the_dream_table.sugarcane");
	public static final FarmOption BAMBOO = new FarmOption("bamboo", Items.BAMBOO, "farm.the_dream_table.bamboo");
	public static final FarmOption CACTUS = new FarmOption("cactus", Items.CACTUS, "farm.the_dream_table.cactus");
	public static final FarmOption CROP = new FarmOption("crop", Items.WHEAT, "farm.the_dream_table.crop");
	public static final FarmOption HONEY = new FarmOption("honey", Items.HONEY_BOTTLE, "farm.the_dream_table.honey");
	public static final FarmOption MOB_DARK_ROOM = new FarmOption("mob_dark_room", Items.ZOMBIE_HEAD, "farm.the_dream_table.mob_dark_room");
	public static final FarmOption CREEPER = new FarmOption("creeper", Items.CREEPER_HEAD, "farm.the_dream_table.creeper");
	public static final FarmOption GOLD = new FarmOption("gold", Items.GOLD_INGOT, "farm.the_dream_table.gold").intendedIn(World.NETHER);
	public static final FarmOption IRON_GOLEM = new FarmOption("iron_golem", Items.IRON_INGOT, "farm.the_dream_table.iron_golem");
	public static final FarmOption ANIMAL = new FarmOption("animal", Items.BEEF, "farm.the_dream_table.animal");
	public static final FarmOption CHICKEN = new FarmOption("chicken", Items.FEATHER, "farm.the_dream_table.chicken");
	public static final FarmOption LAVA = new FarmOption("lava", Items.LAVA_BUCKET, "farm.the_dream_table.lava");
	public static final FarmOption FURNACE_SMELTER = new FarmOption("furnace_smelter", Items.FURNACE, "farm.the_dream_table.furnace_smelter");
	public static final FarmOption BLAST_SMELTER = new FarmOption("blast_smelter", Items.BLAST_FURNACE, "farm.the_dream_table.blast_smelter");

	public static final FarmOption TREE = new FarmOption("tree", Items.OAK_SAPLING, "farm.the_dream_table.tree");
	public static final FarmOption SMOKER_SMELTER = new FarmOption("smoker_smelter", Items.SMOKER, "farm.the_dream_table.smoker_smelter");
	public static final FarmOption RAID = new FarmOption("raid", Items.TOTEM_OF_UNDYING, "farm.the_dream_table.raid");
	public static final FarmOption XP = new FarmOption("xp", Items.EXPERIENCE_BOTTLE, "farm.the_dream_table.xp");

	/** The essential vanilla farms, one design each. Bigger or other versions belong in My Schematics. */
	public static final List<FarmOption> ALL = List.of(SUGAR_CANE, BAMBOO, CACTUS, CROP, HONEY, MOB_DARK_ROOM, CREEPER, IRON_GOLEM, GOLD, ANIMAL, CHICKEN, LAVA, FURNACE_SMELTER, BLAST_SMELTER, TREE, SMOKER_SMELTER, RAID, XP);

	/** The first menu page, by what the farms produce; the categories from SMELTERS on are utilities, not farms. A new built-in farm goes in {@link #ALL} and one category. */
	public enum Category {
		PLANTS(Items.SUGAR_CANE, "category.the_dream_table.plants", List.of(SUGAR_CANE, BAMBOO, CACTUS, CROP, TREE)),
		//? if <1.21 {
		/*// RAID, XP and HONEY stay in ALL for saved farms, but are not offered: their designs need blocks 1.20.1 lacks.
		MOBS(Items.BONE, "category.the_dream_table.mobs", List.of(MOB_DARK_ROOM, CREEPER, ANIMAL, CHICKEN)),
		RESOURCES(Items.IRON_INGOT, "category.the_dream_table.resources", List.of(IRON_GOLEM, GOLD, LAVA)),
		*///?} else {
		MOBS(Items.BONE, "category.the_dream_table.mobs", List.of(MOB_DARK_ROOM, CREEPER, ANIMAL, CHICKEN, RAID, XP)),
		RESOURCES(Items.IRON_INGOT, "category.the_dream_table.resources", List.of(HONEY, IRON_GOLEM, GOLD, LAVA)),
		//?}
		SMELTERS(Items.FURNACE, "category.the_dream_table.smelters", List.of(FURNACE_SMELTER, BLAST_SMELTER, SMOKER_SMELTER));

		private final Item icon;
		private final String translationKey;
		private final List<FarmOption> farms;

		Category(Item icon, String translationKey, List<FarmOption> farms) {
			this.icon = icon;
			this.translationKey = translationKey;
			this.farms = farms;
		}

		public Item icon() {
			return icon;
		}

		public Text title() {
			return Text.translatable(translationKey);
		}

		public List<FarmOption> farms() {
			return farms;
		}

		public static Optional<Category> byIndex(int index) {
			Category[] all = values();
			return index >= 0 && index < all.length ? Optional.of(all[index]) : Optional.empty();
		}

		public static Optional<Category> of(String farmId) {
			for (Category category : values()) {
				if (category.farms.stream().anyMatch(farm -> farm.id().equals(farmId))) {
					return Optional.of(category);
				}
			}
			return Optional.empty();
		}
	}

	private FarmOptions() {
	}

	public static Optional<FarmOption> byIndex(int index) {
		if (index < 0 || index >= ALL.size()) {
			return Optional.empty();
		}
		return Optional.of(ALL.get(index));
	}

	public static Optional<FarmOption> byId(String id) {
		String farm = FarmTemplates.baseId(id);
		return FarmTemplates.options().stream().filter(option -> option.id().equals(farm)).findFirst();
	}
}
