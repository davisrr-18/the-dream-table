package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.Nbts;
//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.DataFixes;
import com.davisr.thedreamtable.farm.schematic.SignText;
*///?}
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
//? if <1.21.11 {
import net.minecraft.nbt.NbtElement;
//?} else {
//?}
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A farm as compact NBT: for sending a server's imported schematic to clients that don't have the file, and for keeping
 * a finished farm's design in the world. Block states and items are listed once and steps point into those lists.
 * Block entity data, like a hopper's filter items, is kept only when asked, for the world copy; clients only draw farms.
 */
public final class TemplateCodec {
	private static final int NONE = -1;
	private static final int NO_AI = 1;
	private static final int MINECART = 2;

	private TemplateCodec() {
	}

	public static NbtCompound encode(FarmTemplate template) {
		return encode(template, false);
	}

	public static NbtCompound encode(FarmTemplate template, boolean withBlockData) {
		Map<BlockState, Integer> states = new HashMap<>();
		Map<Item, Integer> items = new HashMap<>();
		NbtList palette = new NbtList();
		NbtList itemIds = new NbtList();
		NbtList entities = new NbtList();
		NbtList blockData = new NbtList();
		List<FarmStep> steps = template.steps();
		int[] x = new int[steps.size()];
		int[] y = new int[steps.size()];
		int[] z = new int[steps.size()];
		int[] state = new int[steps.size()];
		int[] item = new int[steps.size()];
		for (int index = 0; index < steps.size(); index++) {
			FarmStep step = steps.get(index);
			x[index] = step.x();
			y[index] = step.y();
			z[index] = step.z();
			item[index] = step.item() == null ? NONE : items.computeIfAbsent(step.item(), added -> {
				itemIds.add(NbtString.of(Registries.ITEM.getId(added).toString()));
				return itemIds.size() - 1;
			});
			if (step.isEntity()) {
				state[index] = NONE;
				NbtCompound entity = new NbtCompound();
				entity.putString("Id", EntityType.getId(step.entity()).toString());
				entity.putInt("Flags", (step.noAi() ? NO_AI : 0) | (step.minecart() ? MINECART : 0));
				if (step.entityFacing() != null) {
					entity.putString("Facing", step.entityFacing().asString());
				}
				if (step.entityVariant() != null) {
					entity.putString("Variant", step.entityVariant());
				}
				entities.add(entity);
			} else {
				state[index] = states.computeIfAbsent(step.state(), added -> {
					palette.add(NbtHelper.fromBlockState(added));
					return palette.size() - 1;
				});
				if (withBlockData && step.blockNbt() != null) {
					NbtCompound data = new NbtCompound();
					data.putInt("Step", index);
					data.put("Nbt", step.blockNbt().copy());
					blockData.add(data);
				}
			}
		}
		NbtCompound nbt = new NbtCompound();
		//? if <1.21.11 {
		//?} else {
		/*// The game's data version at the time: ids are kept as written, and decode updates older ones by it. Designs
		// saved before 1.21.11 have none and read as written by 1.21.1.
		nbt.putInt("DataVersion", DataFixes.current());
		*///?}
		nbt.put("Palette", palette);
		nbt.put("Items", itemIds);
		nbt.put("Entities", entities);
		nbt.putIntArray("X", x);
		nbt.putIntArray("Y", y);
		nbt.putIntArray("Z", z);
		nbt.putIntArray("State", state);
		nbt.putIntArray("Item", item);
		if (!blockData.isEmpty()) {
			nbt.put("BlockData", blockData);
		}
		return nbt;
	}

	public static FarmTemplate decode(String id, NbtCompound nbt) {
		//? if <1.21.11 {
		NbtList palette = nbt.getList("Palette", NbtElement.COMPOUND_TYPE);
		//?} else {
		/*// The list readers throw on a wrong-typed entry: a malformed saved layout must fail whole (and be kept as it was
		// by the caller), never decode with placeholder entries.
		int stamped = nbt.getInt("DataVersion", DataFixes.ASSUMED);
		// A missing or non-positive stamp reads as 1.21.1, as the schematic readers do.
		int from = stamped > 0 ? stamped : DataFixes.ASSUMED;
		*///?}
		List<BlockState> states = new ArrayList<>();
		//? if <1.21.11 {
		for (int index = 0; index < palette.size(); index++) {
			NbtCompound entry = migrateBlock(palette.getCompound(index));
			requireBlock(entry);
			states.add(NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), entry));
		//?} else {
		/*for (NbtCompound entry : Nbts.compounds(nbt, "Palette")) {
			NbtCompound fixed = migrateBlock(DataFixes.blockState(entry, from));
			requireBlock(fixed);
			states.add(NbtHelper.toBlockState(Registries.BLOCK, fixed));
		*///?}
		}
		//? if <1.21.11 {
		NbtList itemIds = nbt.getList("Items", NbtElement.STRING_TYPE);
		//?} else {
		//?}
		List<Item> items = new ArrayList<>();
		//? if <1.21.11 {
		for (int index = 0; index < itemIds.size(); index++) {
			items.add(requireItem(migrateItem(itemIds.getString(index))));
		//?} else {
		/*for (String raw : Nbts.strings(nbt, "Items")) {
			items.add(requireItem(migrateItem(DataFixes.itemName(raw, from))));
		*///?}
		}
		//? if <1.21.11 {
		NbtList entities = Nbts.list(nbt, "Entities", NbtCompound.class);
		//?} else {
		/*List<NbtCompound> entities = Nbts.compounds(nbt, "Entities");
		*///?}
		int[] x = Nbts.ints(nbt, "X");
		int[] y = Nbts.ints(nbt, "Y");
		int[] z = Nbts.ints(nbt, "Z");
		int[] state = Nbts.ints(nbt, "State");
		int[] item = Nbts.ints(nbt, "Item");
		Map<Integer, NbtCompound> blockData = new HashMap<>();
		//? if <1.21.11 {
		NbtList dataList = nbt.getList("BlockData", NbtElement.COMPOUND_TYPE);
		for (int index = 0; index < dataList.size(); index++) {
			NbtCompound data = dataList.getCompound(index);
			blockData.put(data.getInt("Step"), data.getCompound("Nbt"));
		//?} else {
		/*for (NbtCompound data : Nbts.compounds(nbt, "BlockData")) {
			// A copy, as the saved design is not to be changed; sign lines are read as the design's version wrote them.
			NbtCompound block = data.getCompoundOrEmpty("Nbt").copy();
			SignText.strip(block, from);
			blockData.put(data.getInt("Step", 0), block);
		*///?}
		}
		List<FarmStep> steps = new ArrayList<>();
		int entity = 0;
		for (int index = 0; index < x.length; index++) {
			Item cost = item[index] == NONE ? null : items.get(item[index]);
			if (state[index] == NONE) {
				//? if <1.21.11 {
				NbtCompound data = entities.getCompound(entity++);
				EntityType<?> type = EntityType.get(data.getString("Id")).orElse(null);
				//?} else {
				/*// Past the end reads as an empty entry (the entity is skipped), as the old list getter did.
				NbtCompound data = entity < entities.size() ? entities.get(entity) : new NbtCompound();
				entity++;
				EntityType<?> type = EntityType.get(DataFixes.entityName(data.getString("Id", ""), from)).orElse(null);
				*///?}
				if (type == null) {
					continue;
				}
				int flags = Nbts.getInt(data, "Flags");
				FarmStep step = (flags & MINECART) != 0
						? FarmStep.minecart(x[index], y[index], z[index], type)
						: FarmStep.entity(x[index], y[index], z[index], type, (flags & NO_AI) != 0);
				Direction entityFacing = null;
				if (Nbts.hasString(data, "Facing")) {
					//? if <1.21.11 {
					entityFacing = Direction.byName(Nbts.getString(data, "Facing"));
					//?} else {
					/*entityFacing = Direction.byId(Nbts.getString(data, "Facing"));
					*///?}
				}
				String entityVariant = Nbts.hasString(data, "Variant") ? Nbts.getString(data, "Variant") : null;
				if (entityVariant != null && (entityVariant.isEmpty() || Identifier.tryParse(entityVariant) == null)) {
					entityVariant = null;
				}
				if (type == EntityType.PAINTING) {
					if (entityFacing != null && !entityFacing.getAxis().isHorizontal()) {
						entityFacing = null;
					}
					if (entityFacing == null) {
						entityVariant = null;
					}
				}
				if (entityFacing != null || entityVariant != null) {
					step = step.withHanging(entityFacing, entityVariant);
				}
				steps.add(step.withItem(cost));
			} else {
				NbtCompound data = blockData.get(index);
				steps.add(data == null
						? FarmStep.block(x[index], y[index], z[index], states.get(state[index]), cost)
						: FarmStep.block(x[index], y[index], z[index], states.get(state[index]), cost, data));
			}
		}
		return FarmTemplate.of(id, steps);
	}

	private static NbtCompound migrateBlock(NbtCompound entry) {
		//? if <1.21 {
		/*return entry;
		*///?} else {
		if ("minecraft:grass".equals(Nbts.getString(entry, "Name"))) {
			NbtCompound copy = entry.copy();
			copy.putString("Name", "minecraft:short_grass");
			return copy;
		}
		return entry;
		//?}
	}

	private static String migrateItem(String raw) {
		//? if <1.21 {
		/*return raw;
		*///?} else {
		return switch (raw) {
			case "minecraft:grass" -> "minecraft:short_grass";
			case "minecraft:scute" -> "minecraft:turtle_scute";
			default -> raw;
		};
		//?}
	}

	private static void requireBlock(NbtCompound entry) {
		String raw = Nbts.getString(entry, "Name");
		Identifier id = Identifier.tryParse(raw);
		if (id == null || !Registries.BLOCK.containsId(id)) {
			throw new IllegalArgumentException("Unknown block in palette: " + raw);
		}
	}

	private static Item requireItem(String raw) {
		Identifier id = Identifier.tryParse(raw);
		if (id == null || !Registries.ITEM.containsId(id)) {
			throw new IllegalArgumentException("Unknown item in palette: " + raw);
		}
		return Registries.ITEM.get(id);
	}
}
