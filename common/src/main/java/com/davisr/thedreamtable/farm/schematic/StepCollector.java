package com.davisr.thedreamtable.farm.schematic;

import com.davisr.thedreamtable.Nbts;
//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.DataFixes;
*///?}
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.block.DreamTableBlock;
import com.davisr.thedreamtable.farm.FarmStep;
import com.davisr.thedreamtable.farm.ImportNote;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.InfestedBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtInt;
//? if <1.21.11 {
import net.minecraft.nbt.NbtElement;
//?} else {
//?}
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Gathers the build steps while a format is read, skipping what the table never places, and notes what it couldn't
 * use: blocks of mods that aren't installed, and blocks a survival player can't get.
 */
final class StepCollector {
	/** Blocks with no survival way to get them, besides infested ones. */
	private static final Set<Block> CREATIVE_ONLY = Set.of(
			Blocks.BEDROCK, Blocks.BARRIER, Blocks.LIGHT, Blocks.COMMAND_BLOCK, Blocks.CHAIN_COMMAND_BLOCK, Blocks.REPEATING_COMMAND_BLOCK,
			//? if <1.21 {
			/*Blocks.SPAWNER, Blocks.REINFORCED_DEEPSLATE, Blocks.END_PORTAL_FRAME, Blocks.BUDDING_AMETHYST,
			*///?} else {
			Blocks.SPAWNER, Blocks.TRIAL_SPAWNER, Blocks.VAULT, Blocks.REINFORCED_DEEPSLATE, Blocks.END_PORTAL_FRAME, Blocks.BUDDING_AMETHYST,
			//?}
			Blocks.PETRIFIED_OAK_SLAB, Blocks.CHORUS_PLANT, Blocks.FROGSPAWN, Blocks.SUSPICIOUS_SAND, Blocks.SUSPICIOUS_GRAVEL, Blocks.END_PORTAL,
			Blocks.END_GATEWAY);
	/** Blocks that only exist while something else is happening, so placing them alone makes no sense. */
	private static final Set<Block> TECHNICAL = Set.of(Blocks.MOVING_PISTON);

	/** Block entity keys that hold items; a player's file loses them so a built chest, hopper or lectern isn't a free stack. */
	private static final List<String> CONTENT_KEYS = List.of("Items", "RecordItem", "Book", "item");

	private static final String TABLE_ID = TheDreamTableMod.MOD_ID + ":dream_table";

	private final boolean stripContents;
	private final List<FarmStep> steps = new ArrayList<>();
	/** Where each block step is in {@link #steps}, so block data finds its block at once in big files. */
	private final Map<Long, Integer> blockAt = new HashMap<>();
	private final Set<String> unknownNames = new LinkedHashSet<>();
	private int unknownBlocks;
	/** Every step the file asked for, kept or not: only the first {@link SchematicReader#MAX_BLOCKS} are stored, so a crafted file can't fill memory. */
	private long requested;
	/** The cells the file's regions declare to hold, summed, checked before any of them is walked. */
	private long cells;
	private boolean oversized;
	/** The longest side the file declared past {@link SchematicReader#MAX_SPAN}, 0 while none did. */
	private long widest;
	private int tableBlocks;
	private final Set<String> creativeNames = new LinkedHashSet<>();

	/** @param stripContents true for a player's file; bundled farms keep the items their designer put in. */
	StepCollector(boolean stripContents) {
		this.stripContents = stripContents;
	}

	//? if <1.21.11 {
	//?} else {
	/*/^* The data version the file was written in; block, item and entity ids are updated from it to the game's names. ^/
	private int dataVersion = DataFixes.ASSUMED;

	void dataVersion(int version) {
		this.dataVersion = version > 0 ? version : DataFixes.ASSUMED;
	}

	int dataVersion() {
		return dataVersion;
	}

	*///?}
	/** A copy of the data, without the held items when this collector strips them. */
	private NbtCompound copyOf(NbtCompound data) {
		NbtCompound copy = data.copy();
		if (stripContents) {
			CONTENT_KEYS.forEach(copy::remove);
			// Sign click events run commands for whoever clicks the sign.
			//? if <1.21.11 {
			SignText.strip(copy);
			//?} else {
			/*SignText.strip(copy, dataVersion);
			*///?}
		}
		return copy;
	}

	List<FarmStep> steps() {
		return steps;
	}

	/** How many steps the file holds, for the block limit; a file that is too big to walk reports more than the limit. */
	int total() {
		long count = oversized ? Math.max(Math.max(requested, cells), SchematicReader.MAX_BLOCKS + 1L) : requested;
		return (int) Math.min(Integer.MAX_VALUE, count);
	}

	/** True once the file declared more than the readers will walk; they stop at once. */
	boolean oversized() {
		return oversized;
	}

	/** Declares a region's cells before they are walked. Returns false, and marks the file too big, when the file's total passes the limit. */
	boolean reserve(long sizeX, long sizeY, long sizeZ) {
		long limit = SchematicReader.MAX_CELLS;
		// Each step stays far below overflow because every factor is checked against the limit first.
		if (sizeX > limit || sizeY > limit || sizeZ > limit || sizeX * sizeY > limit) {
			oversized = true;
			cells = Math.max(cells, limit + 1);
		} else {
			cells += sizeX * sizeY * sizeZ;
			oversized |= cells > limit;
		}
		return !oversized;
	}

	/** Checks one declared side against {@link SchematicReader#MAX_SPAN}. Returns false, and marks the file too wide, when it is longer. */
	boolean side(long length) {
		if (length <= SchematicReader.MAX_SPAN) {
			return true;
		}
		widest = Math.max(widest, length);
		oversized = true;
		return false;
	}

	/** The longest side that passed the span limit, 0 when none did. */
	long widest() {
		return widest;
	}

	/** Dream Table blocks left out of the file. */
	int tableBlocks() {
		return tableBlocks;
	}

	/** Marks the file too big for a limit other than its cells, like regions or palette entries. */
	void overflow() {
		oversized = true;
	}

	private boolean store(FarmStep step) {
		requested++;
		if (steps.size() >= SchematicReader.MAX_BLOCKS) {
			return false;
		}
		steps.add(step);
		return true;
	}

	int unknownBlocks() {
		return unknownBlocks;
	}

	Set<String> unknownNames() {
		return unknownNames;
	}

	Set<String> creativeNames() {
		return creativeNames;
	}

	/** A cell whose block isn't in this game, like one from a mod that isn't installed. It is left out. */
	void unknown(String name) {
		if (TABLE_ID.equals(NbtReading.name(name).trim())) {
			// A game that lacks the mod's own registry entry must still not list its table as a foreign block.
			tableBlocks++;
			return;
		}
		unknownBlocks++;
		// A palette name can be as long as the file; the notes only ever show the start.
		unknownNames.add(ImportNote.clean(name));
	}

	/** Air and structure helpers are skipped, and so is flowing liquid: it comes from the source block. A null state is an unknown block. */
	void block(int x, int y, int z, BlockState state, NbtCompound blockNbt) {
		if (state == null || state.isAir() || state.isOf(Blocks.STRUCTURE_VOID) || state.isOf(Blocks.JIGSAW) || state.isOf(Blocks.STRUCTURE_BLOCK)
				|| TECHNICAL.contains(state.getBlock())) {
			return;
		}
		if (state.getBlock() instanceof DreamTableBlock) {
			// Its block entity data could carry delivered materials, and a farm never places another table.
			tableBlocks++;
			return;
		}
		boolean liquid = state.isOf(Blocks.WATER) || state.isOf(Blocks.LAVA);
		if (liquid && state.contains(Properties.LEVEL_15) && state.get(Properties.LEVEL_15) != 0) {
			return;
		}
		state = BlockItems.normalize(state);
		if (state == null) {
			return;
		}
		if (CREATIVE_ONLY.contains(state.getBlock()) || state.getBlock() instanceof InfestedBlock) {
			creativeNames.add(Registries.BLOCK.getId(state.getBlock()).toString());
		}
		int index = steps.size();
		//? if <1.21.11 {
		if (store(FarmStep.block(x, y, z, state, BlockItems.itemFor(state), blockNbt == null ? null : copyOf(blockNbt)))) {
		//?} else {
		/*// A block over the limit is only counted, so its data is not cleaned (sign lines go through the data fixer, about 75 µs each).
		NbtCompound data = blockNbt == null || index >= SchematicReader.MAX_BLOCKS ? null : copyOf(blockNbt);
		if (store(FarmStep.block(x, y, z, state, BlockItems.itemFor(state), data))) {
		*///?}
			blockAt.put(BlockPos.asLong(x, y, z), index);
		}
	}

	/** Attaches block entity data to the block at that spot. Returns false when no block is there. */
	boolean blockData(int x, int y, int z, NbtCompound data) {
		Integer index = blockAt.get(BlockPos.asLong(x, y, z));
		if (index == null) {
			return false;
		}
		FarmStep step = steps.get(index);
		steps.set(index, FarmStep.block(x, y, z, step.state(), step.item(), copyOf(data)));
		return true;
	}

	/** Block entity lists keep the position either in {@code Pos} or in separate x, y and z keys. */
	void blockEntities(NbtList blockEntities) {
		for (int index = 0; index < blockEntities.size(); index++) {
			NbtCompound data = Nbts.getCompound(blockEntities, index);
			int[] pos = Nbts.hasIntArray(data, "Pos") ? Nbts.ints(data, "Pos") : new int[]{Nbts.getInt(data, "x"), Nbts.getInt(data, "y"), Nbts.getInt(data, "z")};
			if (pos.length >= 3) {
				blockData(pos[0], pos[1], pos[2], data);
			}
		}
	}

	void entities(NbtList entities) {
		entities(entities, 0, 0, 0);
	}

	/** Entities whose positions are relative to a corner that sits at this offset in the farm. */
	void entities(NbtList entities, int offsetX, int offsetY, int offsetZ) {
		for (int index = 0; index < entities.size(); index++) {
			FarmStep step = entity(Nbts.getCompound(entities, index), offsetX, offsetY, offsetZ);
			if (step != null) {
				store(step);
			}
		}
	}

	//? if <1.21.11 {
	private static FarmStep entity(NbtCompound entry, int offsetX, int offsetY, int offsetZ) {
		NbtCompound data = entry.contains("nbt", NbtElement.COMPOUND_TYPE) ? entry.getCompound("nbt")
				: entry.contains("Data", NbtElement.COMPOUND_TYPE) ? entry.getCompound("Data") : entry;
		Optional<EntityType<?>> type = EntityType.get(data.contains("id") ? data.getString("id") : entry.getString("Id"));
	//?} else {
	/*private FarmStep entity(NbtCompound entry, int offsetX, int offsetY, int offsetZ) {
		NbtCompound data = Nbts.hasCompound(entry, "nbt") ? entry.getCompoundOrEmpty("nbt")
				: Nbts.hasCompound(entry, "Data") ? entry.getCompoundOrEmpty("Data") : entry;
		String rawId = data.contains("id") ? data.getString("id", "") : entry.getString("Id", "");
		Optional<EntityType<?>> type = EntityType.get(DataFixes.entityName(rawId, dataVersion));
	*///?}
		Direction paintingFacing = type.get() == EntityType.PAINTING ? readPaintingFacing(data) : null;
		int[] pos = paintingFacing != null ? paintingCenterPos(entry) : entityPos(entry);
		if (pos == null) {
			return null;
		}
		FarmStep step = FarmStep.entity(pos[0] + offsetX, pos[1] + offsetY, pos[2] + offsetZ, type.get(), false).withItem(BlockItems.cost(type.get()));
		return withHangingData(step, data, paintingFacing);
	}

	private static FarmStep withHangingData(FarmStep step, NbtCompound data, @Nullable Direction paintingFacing) {
		EntityType<?> type = step.entity();
		if (type == EntityType.ITEM_FRAME || type == EntityType.GLOW_ITEM_FRAME) {
			Direction facing = readFrameFacing(data);
			return facing == null ? step : step.withHanging(facing, null);
		}
		if (type == EntityType.PAINTING) {
			if (paintingFacing == null) {
				return step;
			}
			return step.withHanging(paintingFacing, readPaintingVariant(data));
		}
		return step;
	}

	private static @Nullable Direction readFrameFacing(NbtCompound data) {
		if (!Nbts.hasNumber(data, "Facing")) {
			return null;
		}
		int id = Nbts.getInt(data, "Facing");
		if (id < 0 || id >= 6) {
			return null;
		}
		//? if <1.21.11 {
		return Direction.byId(id);
		//?} else {
		/*return Direction.byIndex(id);
		*///?}
	}

	private static @Nullable Direction readPaintingFacing(NbtCompound data) {
		if (!Nbts.hasNumber(data, "facing")) {
			return null;
		}
		int id = Nbts.getInt(data, "facing");
		if (id < 0 || id >= 4) {
			return null;
		}
		//? if <1.21.11 {
		return Direction.fromHorizontal(id);
		//?} else {
		/*return Direction.fromHorizontalQuarterTurns(id);
		*///?}
	}

	private static @Nullable String readPaintingVariant(NbtCompound data) {
		if (!Nbts.hasString(data, "variant")) {
			return null;
		}
		String raw = Nbts.getString(data, "variant");
		Identifier id = raw.isEmpty() ? null : Identifier.tryParse(raw);
		return id == null ? null : id.toString();
	}

	private static int[] paintingCenterPos(NbtCompound entry) {
		if (Nbts.hasList(entry, "Pos")) {
			NbtList pos = Nbts.list(entry, "Pos", NbtDouble.class);
			return pos.size() < 3 ? null : new int[]{(int) Math.floor(Nbts.getDouble(pos, 0)), (int) Math.floor(Nbts.getDouble(pos, 1)), (int) Math.floor(Nbts.getDouble(pos, 2))};
		}
		if (Nbts.hasList(entry, "pos")) {
			NbtList pos = Nbts.list(entry, "pos", NbtDouble.class);
			return pos.size() < 3 ? null : new int[]{(int) Math.floor(Nbts.getDouble(pos, 0)), (int) Math.floor(Nbts.getDouble(pos, 1)), (int) Math.floor(Nbts.getDouble(pos, 2))};
		}
		return entityPos(entry);
	}

	private static int[] entityPos(NbtCompound entry) {
		if (Nbts.hasList(entry, "blockPos")) {
			NbtList pos = Nbts.list(entry, "blockPos", NbtInt.class);
			return pos.size() < 3 ? null : new int[]{Nbts.getInt(pos, 0), Nbts.getInt(pos, 1), Nbts.getInt(pos, 2)};
		}
		if (Nbts.hasList(entry, "Pos")) {
			NbtList pos = Nbts.list(entry, "Pos", NbtDouble.class);
			return pos.size() < 3 ? null : new int[]{(int) Math.floor(Nbts.getDouble(pos, 0)), (int) Math.floor(Nbts.getDouble(pos, 1)), (int) Math.floor(Nbts.getDouble(pos, 2))};
		}
		if (Nbts.hasList(entry, "pos")) {
			NbtList pos = Nbts.list(entry, "pos", NbtDouble.class);
			return pos.size() < 3 ? null : new int[]{(int) Math.floor(Nbts.getDouble(pos, 0)), (int) Math.floor(Nbts.getDouble(pos, 1)), (int) Math.floor(Nbts.getDouble(pos, 2))};
		}
		return null;
	}
}
