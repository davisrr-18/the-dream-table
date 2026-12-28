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
	public static final FarmOption PUMPKIN_MELON = new FarmOption("pumpkin_melon", Items.PUMPKIN, "farm.the_dream_table.pumpkin_melon");
	public static final FarmOption KELP = new FarmOption("kelp", Items.KELP, "farm.the_dream_table.kelp");
	public static final FarmOption WOOL = new FarmOption("wool", Items.WHITE_WOOL, "farm.the_dream_table.wool");
	public static final FarmOption MOSS_BONEMEAL = new FarmOption("moss_bonemeal", Items.MOSS_BLOCK, "farm.the_dream_table.moss_bonemeal");
	public static final FarmOption VILLAGER_TRADING_HALL = new FarmOption("villager_trading_hall", Items.EMERALD, "farm.the_dream_table.villager_trading_hall");
	public static final FarmOption ITEM_SORTER = new FarmOption("item_sorter", Items.CHEST, "farm.the_dream_table.item_sorter");
	public static final FarmOption AUTO_BREWER = new FarmOption("auto_brewer", Items.BREWING_STAND, "farm.the_dream_table.auto_brewer");
	public static final FarmOption ENCHANTING_ROOM = new FarmOption("enchanting_room", Items.ENCHANTING_TABLE, "farm.the_dream_table.enchanting_room");
	public static final FarmOption SUPER_COMPOSTER = new FarmOption("super_composter", Items.COMPOSTER, "farm.the_dream_table.super_composter");
	public static final FarmOption STARTER_HOUSE = new FarmOption("starter_house", Items.OAK_DOOR, "farm.the_dream_table.starter_house");
	public static final FarmOption WORKSHOP_BASE = new FarmOption("workshop_base", Items.CRAFTING_TABLE, "farm.the_dream_table.workshop_base");

	/** The essential vanilla builds, one design each. Bigger or other versions belong in My Schematics. */
	public static final List<FarmOption> ALL = List.of(
			SUGAR_CANE, BAMBOO, CACTUS, CROP, HONEY, MOB_DARK_ROOM, CREEPER, IRON_GOLEM, GOLD, ANIMAL, CHICKEN, LAVA,
			FURNACE_SMELTER, BLAST_SMELTER, TREE, SMOKER_SMELTER,
			PUMPKIN_MELON, KELP, WOOL, MOSS_BONEMEAL,
			VILLAGER_TRADING_HALL, ITEM_SORTER, AUTO_BREWER, ENCHANTING_ROOM, SUPER_COMPOSTER,
			STARTER_HOUSE, WORKSHOP_BASE);

	/** Top-level headings on the Build page, in display order. */
	public enum Group {
		FARMS("gui.the_dream_table.group_farms"),
		UTILITIES("gui.the_dream_table.group_utilities"),
		BUILDINGS("gui.the_dream_table.group_buildings");

		private final String headingKey;

		Group(String headingKey) {
			this.headingKey = headingKey;
		}

		public String headingKey() {
			return headingKey;
		}
	}

	/** The first menu page, grouped by Farms, Utilities and Buildings. A new built-in build goes in {@link #ALL} and one category. */
	public enum Category {
		PLANTS(Group.FARMS, Items.SUGAR_CANE, "category.the_dream_table.plants", "gui.the_dream_table.farm_count",
				List.of(SUGAR_CANE, BAMBOO, CACTUS, CROP, TREE, PUMPKIN_MELON, KELP, MOSS_BONEMEAL)),
		MOBS(Group.FARMS, Items.BONE, "category.the_dream_table.mobs", "gui.the_dream_table.farm_count",
				List.of(MOB_DARK_ROOM, CREEPER, ANIMAL, CHICKEN)),
		//? if <1.21 {
		/*// HONEY stays in ALL for saved farms, but is not offered here: its design needs copper bulbs, which 1.20.1 lacks.
		RESOURCES(Group.FARMS, Items.IRON_INGOT, "category.the_dream_table.resources", "gui.the_dream_table.farm_count",
				List.of(IRON_GOLEM, GOLD, LAVA, WOOL)),
		*///?} else {
		RESOURCES(Group.FARMS, Items.IRON_INGOT, "category.the_dream_table.resources", "gui.the_dream_table.farm_count",
				List.of(HONEY, IRON_GOLEM, GOLD, LAVA, WOOL)),
		//?}
		SMELTERS(Group.UTILITIES, Items.FURNACE, "category.the_dream_table.smelters", "gui.the_dream_table.machine_count",
				List.of(FURNACE_SMELTER, BLAST_SMELTER, SMOKER_SMELTER)),
		STATIONS(Group.UTILITIES, Items.ENCHANTING_TABLE, "category.the_dream_table.stations", "gui.the_dream_table.station_count",
				List.of(VILLAGER_TRADING_HALL, ITEM_SORTER, AUTO_BREWER, ENCHANTING_ROOM, SUPER_COMPOSTER)),
		BUILDINGS(Group.BUILDINGS, Items.OAK_DOOR, "category.the_dream_table.buildings", "gui.the_dream_table.building_count",
				List.of(STARTER_HOUSE, WORKSHOP_BASE));

		private final Group group;
		private final Item icon;
		private final String translationKey;
		private final String countKey;
		private final List<FarmOption> farms;

		Category(Group group, Item icon, String translationKey, String countKey, List<FarmOption> farms) {
			this.group = group;
			this.icon = icon;
			this.translationKey = translationKey;
			this.countKey = countKey;
			this.farms = farms;
		}

		public Group group() {
			return group;
		}

		public Item icon() {
			return icon;
		}

		public Text title() {
			return Text.translatable(translationKey);
		}

		public String countKey() {
			return countKey;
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
