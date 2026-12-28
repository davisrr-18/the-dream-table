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
 * Groups wood and stone building palettes so players can swap an entire family (e.g. Oak -> Spruce, Cobblestone ->
 * Deepslate Bricks) in one click. Every candidate replacement is still checked through {@link MaterialSwaps#options}.
 */
public final class MaterialFamilies {
	public enum Kind {
		WOOD,
		STONE
	}

	public record Family(String id, Kind kind, Item icon, String prefix, String blockPath, String singularPrefix) {
		/** Whether this family's icon block exists in the running Minecraft version. */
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

	private static List<Family> cached;

	private MaterialFamilies() {
	}

	/** Every wood and stone family available in this Minecraft version. */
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
		addStone(list, "stone", "stone", "stone");
		addStone(list, "stone_bricks", "stone_bricks", "stone_brick");
		addStone(list, "cobbled_deepslate", "cobbled_deepslate", "cobbled_deepslate");
		addStone(list, "polished_deepslate", "polished_deepslate", "polished_deepslate");
		addStone(list, "deepslate_bricks", "deepslate_bricks", "deepslate_brick");
		addStone(list, "deepslate_tiles", "deepslate_tiles", "deepslate_tile");
		addStone(list, "blackstone", "blackstone", "blackstone");
		addStone(list, "polished_blackstone_bricks", "polished_blackstone_bricks", "polished_blackstone_brick");
		addStone(list, "bricks", "bricks", "brick");
		addStone(list, "mud_bricks", "mud_bricks", "mud_brick");
		addStone(list, "sandstone", "sandstone", "sandstone");
		addStone(list, "red_sandstone", "red_sandstone", "red_sandstone");
		addStone(list, "prismarine", "prismarine", "prismarine");
		addStone(list, "nether_bricks", "nether_bricks", "nether_brick");
		addStone(list, "quartz_block", "quartz_block", "quartz");
		addStone(list, "purpur_block", "purpur_block", "purpur");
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
		String[] parts = family.kind() == Kind.WOOD ? WOOD_PARTS : STONE_PARTS;
		for (String role : parts) {
			if (path.equals(pathForRole(family, role))) {
				return role;
			}
		}
		return null;
	}

	private static Item itemForRole(Family family, String role) {
		String path = pathForRole(family, role);
		if (path == null) {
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
		if (family.kind() == Kind.STONE) {
			return "block".equals(role) ? family.blockPath() : family.singularPrefix() + "_" + role;
		}
		String prefix = family.prefix();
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

	private static Item item(String path) {
		Identifier id = Ids.of("minecraft", path);
		return Registries.ITEM.containsId(id) ? Registries.ITEM.get(id) : Items.AIR;
	}

	/** All distinct material items in {@code swaps} keys that belong to a known family; used in tests. */
	static Set<String> familyIds(FarmTemplate template) {
		Set<String> ids = new LinkedHashSet<>();
		for (Detected d : detect(template)) {
			ids.add(d.family().id());
		}
		return ids;
	}
}
