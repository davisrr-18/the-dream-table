package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.Ids;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Groups wood, stone, glass and dyed color palettes so players can swap an entire material family (e.g. Oak -> Spruce,
 * Stone Bricks -> Deepslate Bricks, Glass -> Black Stained Glass, White -> Blue) in one click. Every candidate
 * replacement is still checked through {@link MaterialSwaps#options}.
 */
public final class MaterialFamilies {
	public enum Kind {
		WOOD,
		STONE,
		GLASS,
		COLOR
	}

	public record Family(String id, Kind kind, Item icon, String prefix, String blockPath, String singularPrefix) {
		boolean available() {
			return icon != Items.AIR;
		}
	}

	public record Detected(Family family, int materialCount) {
	}

	private static final String[] WOOD_PARTS = {
			"planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "button", "pressure_plate",
			"sign", "hanging_sign", "log", "wood", "stripped_log", "stripped_wood"
	};

	private static final String[] STONE_PARTS = {
			"block", "stairs", "slab", "wall", "button", "pressure_plate"
	};

	private static final String[] GLASS_PARTS = {
			"glass", "pane"
	};

	private static final String[] COLOR_PARTS = {
			"wool", "carpet", "concrete", "terracotta", "bed"
	};

	private static final String[] DYE_COLORS = {
			"white", "light_gray", "gray", "black", "brown", "red", "orange", "yellow",
			"lime", "green", "cyan", "light_blue", "blue", "purple", "magenta", "pink"
	};

	private static List<Family> cached;

	private MaterialFamilies() {
	}

	/** Every wood, stone, glass and color family available in this Minecraft version. */
	public static synchronized List<Family> all() {
		if (cached != null) {
			return cached;
		}
		List<Family> list = new ArrayList<>();
		addWood(list, "oak", "oak_planks");
		addWood(list, "spruce", "spruce_planks");
		addWood(list, "birch", "birch_planks");
		addWood(list, "jungle", "jungle_planks");
		addWood(list, "acacia", "acacia_planks");
		addWood(list, "dark_oak", "dark_oak_planks");
		addWood(list, "mangrove", "mangrove_planks");
		addWood(list, "cherry", "cherry_planks");
		addWood(list, "pale_oak", "pale_oak_planks");
		addWood(list, "bamboo", "bamboo_planks");
		addWood(list, "crimson", "crimson_planks");
		addWood(list, "warped", "warped_planks");

		addStone(list, "cobblestone", "cobblestone", "cobblestone");
		addStone(list, "mossy_cobblestone", "mossy_cobblestone", "mossy_cobblestone");
		addStone(list, "stone", "stone", "stone");
		addStone(list, "smooth_stone", "smooth_stone", "smooth_stone");
		addStone(list, "stone_bricks", "stone_bricks", "stone_brick");
		addStone(list, "mossy_stone_bricks", "mossy_stone_bricks", "mossy_stone_brick");
		addStone(list, "granite", "granite", "granite");
		addStone(list, "polished_granite", "polished_granite", "polished_granite");
		addStone(list, "diorite", "diorite", "diorite");
		addStone(list, "polished_diorite", "polished_diorite", "polished_diorite");
		addStone(list, "andesite", "andesite", "andesite");
		addStone(list, "polished_andesite", "polished_andesite", "polished_andesite");
		addStone(list, "cobbled_deepslate", "cobbled_deepslate", "cobbled_deepslate");
		addStone(list, "polished_deepslate", "polished_deepslate", "polished_deepslate");
		addStone(list, "deepslate_bricks", "deepslate_bricks", "deepslate_brick");
		addStone(list, "deepslate_tiles", "deepslate_tiles", "deepslate_tile");
		addStone(list, "tuff", "tuff", "tuff");
		addStone(list, "polished_tuff", "polished_tuff", "polished_tuff");
		addStone(list, "tuff_bricks", "tuff_bricks", "tuff_brick");
		addStone(list, "blackstone", "blackstone", "blackstone");
		addStone(list, "polished_blackstone", "polished_blackstone", "polished_blackstone");
		addStone(list, "polished_blackstone_bricks", "polished_blackstone_bricks", "polished_blackstone_brick");
		addStone(list, "bricks", "bricks", "brick");
		addStone(list, "mud_bricks", "mud_bricks", "mud_brick");
		addStone(list, "sandstone", "sandstone", "sandstone");
		addStone(list, "smooth_sandstone", "smooth_sandstone", "smooth_sandstone");
		addStone(list, "red_sandstone", "red_sandstone", "red_sandstone");
		addStone(list, "smooth_red_sandstone", "smooth_red_sandstone", "smooth_red_sandstone");
		addStone(list, "prismarine", "prismarine", "prismarine");
		addStone(list, "prismarine_bricks", "prismarine_bricks", "prismarine_brick");
		addStone(list, "dark_prismarine", "dark_prismarine", "dark_prismarine");
		addStone(list, "nether_bricks", "nether_bricks", "nether_brick");
		addStone(list, "red_nether_bricks", "red_nether_bricks", "red_nether_brick");
		addStone(list, "quartz_block", "quartz_block", "quartz");
		addStone(list, "smooth_quartz", "smooth_quartz", "smooth_quartz");
		addStone(list, "purpur_block", "purpur_block", "purpur");
		addStone(list, "end_stone_bricks", "end_stone_bricks", "end_stone_brick");

		addGlass(list, "glass", "glass", "glass_pane");
		addGlass(list, "tinted_glass", "tinted_glass", "");
		for (String color : DYE_COLORS) {
			addGlass(list, color + "_stained_glass", color + "_stained_glass", color + "_stained_glass_pane");
		}
		for (String color : DYE_COLORS) {
			addColor(list, color);
		}
		cached = List.copyOf(list);
		return cached;
	}

	public static List<Family> targetsFor(Kind kind) {
		return all().stream().filter(family -> family.kind() == kind).toList();
	}

	/** Families that have at least one swappable material in {@code template}, in order of first appearance. */
	public static List<Detected> detect(FarmTemplate template) {
		if (template == null) {
			return List.of();
		}
		Map<Family, Integer> counts = new LinkedHashMap<>();
		for (MaterialSpec spec : template.materials()) {
			Family family = familyOf(spec.item());
			if (family != null && !MaterialSwaps.options(template, spec.item()).isEmpty()) {
				counts.merge(family, 1, Integer::sum);
			}
		}
		List<Detected> out = new ArrayList<>();
		for (Map.Entry<Family, Integer> entry : counts.entrySet()) {
			out.add(new Detected(entry.getKey(), entry.getValue()));
		}
		return out;
	}

	/** Validated original -> replacement pairs for swapping {@code from} into {@code to} on {@code template}. */
	public static Map<Item, Item> swapsFor(FarmTemplate template, Family from, Family to) {
		if (template == null || from == null || to == null || from.kind() != to.kind()) {
			return Map.of();
		}
		Map<Item, Item> result = new LinkedHashMap<>();
		for (MaterialSpec spec : template.materials()) {
			Item original = spec.item();
			String role = roleOf(from, original);
			if (role == null) {
				continue;
			}
			Item replacement = itemForRole(to, role);
			if (replacement == null) {
				continue;
			}
			List<Item> options = MaterialSwaps.options(template, original);
			if (options.contains(replacement)) {
				result.put(original, replacement);
			}
		}
		return result;
	}

	public static Family familyOf(Item item) {
		if (item == null || item == Items.AIR) {
			return null;
		}
		for (Family family : all()) {
			if (roleOf(family, item) != null) {
				return family;
			}
		}
		return null;
	}

	private static String roleOf(Family family, Item item) {
		Identifier id = Registries.ITEM.getId(item);
		if (!"minecraft".equals(id.getNamespace())) {
			return null;
		}
		String path = id.getPath();
		String[] parts = switch (family.kind()) {
			case WOOD -> WOOD_PARTS;
			case STONE -> STONE_PARTS;
			case GLASS -> GLASS_PARTS;
			case COLOR -> COLOR_PARTS;
		};
		for (String role : parts) {
			String expected = pathForRole(family, role);
			if (expected != null && !expected.isEmpty() && path.equals(expected)) {
				return role;
			}
		}
		return null;
	}

	private static Item itemForRole(Family family, String role) {
		String path = pathForRole(family, role);
		if (path == null || path.isEmpty()) {
			return null;
		}
		Identifier id = Ids.of("minecraft", path);
		if (!Registries.ITEM.containsId(id)) {
			return null;
		}
		Item item = Registries.ITEM.get(id);
		return item == Items.AIR ? null : item;
	}

	private static String pathForRole(Family family, String role) {
		return switch (family.kind()) {
			case STONE -> "block".equals(role) ? family.blockPath() : family.singularPrefix() + "_" + role;
			case GLASS -> "glass".equals(role) ? family.blockPath() : family.singularPrefix();
			case COLOR -> family.prefix() + "_" + role;
			case WOOD -> woodPath(family.prefix(), role);
		};
	}

	private static String woodPath(String prefix, String role) {
		boolean nether = "crimson".equals(prefix) || "warped".equals(prefix);
		boolean bamboo = "bamboo".equals(prefix);
		return switch (role) {
			case "log" -> bamboo ? "bamboo_block" : nether ? prefix + "_stem" : prefix + "_log";
			case "wood" -> bamboo ? "bamboo_block" : nether ? prefix + "_hyphae" : prefix + "_wood";
			case "stripped_log" -> bamboo ? "stripped_bamboo_block" : nether ? "stripped_" + prefix + "_stem" : "stripped_" + prefix + "_log";
			case "stripped_wood" -> bamboo ? "stripped_bamboo_block" : nether ? "stripped_" + prefix + "_hyphae" : "stripped_" + prefix + "_wood";
			default -> prefix + "_" + role;
		};
	}

	private static void addWood(List<Family> list, String id, String iconPath) {
		Item icon = item(iconPath);
		if (icon != Items.AIR) {
			list.add(new Family(id, Kind.WOOD, icon, id, iconPath, id));
		}
	}

	private static void addStone(List<Family> list, String id, String blockPath, String singularPrefix) {
		Item icon = item(blockPath);
		if (icon != Items.AIR) {
			list.add(new Family(id, Kind.STONE, icon, singularPrefix, blockPath, singularPrefix));
		}
	}

	private static void addGlass(List<Family> list, String id, String glassPath, String panePath) {
		Item icon = item(glassPath);
		if (icon != Items.AIR) {
			list.add(new Family(id, Kind.GLASS, icon, id, glassPath, panePath));
		}
	}

	private static void addColor(List<Family> list, String color) {
		Item icon = item(color + "_wool");
		if (icon != Items.AIR) {
			list.add(new Family("color_" + color, Kind.COLOR, icon, color, color + "_wool", color));
		}
	}

	private static Item item(String path) {
		Identifier id = Ids.of("minecraft", path);
		return Registries.ITEM.containsId(id) ? Registries.ITEM.get(id) : Items.AIR;
	}

	static Set<String> familyIds(FarmTemplate template) {
		Set<String> ids = new LinkedHashSet<>();
		for (Detected d : detect(template)) {
			ids.add(d.family().id());
		}
		return ids;
	}
}
