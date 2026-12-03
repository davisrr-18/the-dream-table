package com.davisr.thedreamtable.farm.schematic;

//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.DataFixes;
import com.davisr.thedreamtable.Nbts;
*///?}
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.AbstractNbtNumber;
import net.minecraft.nbt.NbtCompound;
//? if <1.21.11 {
import net.minecraft.nbt.NbtElement;
//?} else {
/*import net.minecraft.nbt.NbtInt;
*///?}
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;

/** Small readers shared by the schematic formats: block states, numbers, and coordinate arrays. */
final class NbtReading {
	private static final String[] AXES = {"x", "y", "z"};

	private NbtReading() {
	}

	//? if <1.21.11 {
	/** Reads a vanilla or Litematica palette entry: {@code {Name: "...", Properties: {...}}}. Null when the block isn't in this game. */
	static BlockState state(NbtCompound entry) {
		Block block = block(entry.getString("Name"));
	//?} else {
	/*/^*
	 * Reads a vanilla or Litematica palette entry: {@code {Name: "...", Properties: {...}}} written at data version
	 * {@code from}, updated to this game's names first. Null when the block isn't in this game.
	 ^/
	static BlockState state(NbtCompound saved, int from) {
		NbtCompound entry = DataFixes.blockState(saved, from);
		Block block = block(entry.getString("Name", ""));
	*///?}
		if (block == null) {
			return null;
		}
		BlockState state = block.getDefaultState();
		//? if <1.21.11 {
		if (!entry.contains("Properties", NbtElement.COMPOUND_TYPE)) {
		//?} else {
		/*if (!Nbts.hasCompound(entry, "Properties")) {
		*///?}
			return state;
		}
		//? if <1.21.11 {
		NbtCompound properties = entry.getCompound("Properties");
		//?} else {
		/*NbtCompound properties = entry.getCompoundOrEmpty("Properties");
		*///?}
		for (String key : properties.getKeys()) {
			//? if <1.21.11 {
			state = with(state, block, key, properties.getString(key));
			//?} else {
			/*state = with(state, block, key, properties.getString(key, ""));
			*///?}
		}
		return state;
	}

	//? if <1.21.11 {
	/** Reads a Sponge palette key: {@code minecraft:stairs[facing=east,half=bottom]}. Null when the block isn't in this game. */
	static BlockState state(String raw) {
		Block block = block(name(raw));
		if (block == null) {
			return null;
		}
	//?} else {
	/*/^*
	 * Reads a Sponge palette key: {@code minecraft:stairs[facing=east,half=bottom]}, written at data version {@code from}.
	 * Null when the block isn't in this game.
	 ^/
	static BlockState state(String raw, int from) {
		NbtCompound entry = new NbtCompound();
		entry.putString("Name", name(raw));
	*///?}
		int bracket = raw.indexOf('[');
		//? if <1.21.11 {
		BlockState state = block.getDefaultState();
		if (bracket < 0) {
			return state;
		}
		String properties = raw.substring(bracket + 1, raw.endsWith("]") ? raw.length() - 1 : raw.length());
		for (String part : properties.split(",")) {
			String[] pair = part.split("=", 2);
			if (pair.length == 2) {
				state = with(state, block, pair[0], pair[1]);
		//?} else {
		/*if (bracket >= 0) {
			NbtCompound properties = new NbtCompound();
			String list = raw.substring(bracket + 1, raw.endsWith("]") ? raw.length() - 1 : raw.length());
			for (String part : list.split(",")) {
				String[] pair = part.split("=", 2);
				if (pair.length == 2) {
					properties.putString(pair[0], pair[1]);
				}
			}
			if (!properties.isEmpty()) {
				entry.put("Properties", properties);
		*///?}
			}
		}
		//? if <1.21.11 {
		return state;
		//?} else {
		/*return state(entry, from);
		*///?}
	}

	/** The block id of a Sponge palette key, without its properties. */
	static String name(String raw) {
		int bracket = raw.indexOf('[');
		return bracket >= 0 ? raw.substring(0, bracket) : raw;
	}

	/** Null for a malformed id or a block this game doesn't have; air is a real block. */
	private static Block block(String name) {
		Identifier id = Identifier.tryParse(name);
		return id == null || !Registries.BLOCK.containsId(id) ? null : Registries.BLOCK.get(id);
	}

	static int number(NbtCompound compound, String key) {
		return compound.get(key) instanceof AbstractNbtNumber number ? number.intValue() : 0;
	}

	/** One coordinate of a position or size stored as an int array, an int list, or Litematica's {@code {x, y, z}} compound. */
	static int numberAt(NbtCompound compound, String key, int index) {
		//? if <1.21.11 {
		if (compound.contains(key, NbtElement.COMPOUND_TYPE)) {
			return index < 3 ? number(compound.getCompound(key), AXES[index]) : 0;
		//?} else {
		/*if (Nbts.hasCompound(compound, key)) {
			return index < 3 ? number(compound.getCompoundOrEmpty(key), AXES[index]) : 0;
		*///?}
		}
		//? if <1.21.11 {
		if (compound.contains(key, NbtElement.INT_ARRAY_TYPE)) {
			int[] values = compound.getIntArray(key);
		//?} else {
		/*if (Nbts.hasIntArray(compound, key)) {
			int[] values = Nbts.ints(compound, key);
		*///?}
			return index < values.length ? values[index] : 0;
		}
		//? if <1.21.11 {
		NbtList list = compound.getList(key, NbtElement.INT_TYPE);
		return index < list.size() ? list.getInt(index) : 0;
		//?} else {
		/*NbtList list = Nbts.list(compound, key, NbtInt.class);
		return index < list.size() ? list.getInt(index, 0) : 0;
		*///?}
	}

	private static BlockState with(BlockState state, Block block, String key, String value) {
		Property<?> property = block.getStateManager().getProperty(key);
		return property == null ? state : apply(state, property, value);
	}

	private static <T extends Comparable<T>> BlockState apply(BlockState state, Property<T> property, String value) {
		return property.parse(value).map(parsed -> state.with(property, parsed)).orElse(state);
	}
}
