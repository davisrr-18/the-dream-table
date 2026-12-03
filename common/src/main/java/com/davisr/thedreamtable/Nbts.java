package com.davisr.thedreamtable;

//? if <1.21.11 {
//?} else {
/*import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.MapCodec;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.AbstractNbtNumber;
*///?}
import net.minecraft.nbt.NbtByte;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtIntArray;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLong;
import net.minecraft.nbt.NbtLongArray;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.nbt.NbtOps;
*///?}
import net.minecraft.nbt.NbtString;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.registry.RegistryWrapper;

import java.util.ArrayList;
import java.util.List;
*///?}
import java.util.UUID;

/**
 * NBT reads and writes written once for every Minecraft version. Below 1.21.11 each helper is the 1.21.1 call it
 * replaces, unchanged. On 1.21.11, which removed those calls, each one keeps the 1.21.1 semantics, so saved data keeps
 * its format: UUIDs as an int array of four, typed {@code has*} checks, missing scalars read as zero or empty, and
 * item stacks as plain {id, count, components} compounds. A typed list is the one subtle case: 1.21.1's
 * {@code getList(key, TYPE)} returned an empty list when the elements had another type, and 1.21.11's
 * {@code getListOrEmpty} keeps them, so read a list through {@link #list} wherever the element type matters.
 */
public final class Nbts {
	//? if <1.21.11 {
	//?} else {
	/*/^* Any NBT element, untouched. Lets a view hand back a saved list exactly as it was written, even a malformed one. ^/
	public static final Codec<NbtElement> ELEMENT = Codec.PASSTHROUGH.xmap(
			dynamic -> dynamic.convert(NbtOps.INSTANCE).getValue(),
			element -> new Dynamic<>(NbtOps.INSTANCE, element)
	);

	/^*
	 * A block entity's whole data map as one compound. Lets a block entity keep reading and writing its own 1.21.1
	 * format through a {@code ReadView}/{@code WriteView}: {@code view.read(ROOT)} and {@code view.put(ROOT, nbt)}.
	 ^/
	public static final MapCodec<NbtCompound> ROOT = MapCodec.assumeMapUnsafe(NbtCompound.CODEC);

	*///?}
	private Nbts() {
	}

	//? if <1.21.11 {
	public static void putUuid(NbtCompound nbt, String key, UUID uuid) {
		nbt.putUuid(key, uuid);
	}

	public static boolean containsUuid(NbtCompound nbt, String key) {
		return nbt.containsUuid(key);
	}

	public static UUID getUuid(NbtCompound nbt, String key) {
		return nbt.getUuid(key);
	}

	public static boolean hasList(NbtCompound nbt, String key) {
		return nbt.contains(key, NbtElement.LIST_TYPE);
	}

	public static boolean hasCompound(NbtCompound nbt, String key) {
		return nbt.contains(key, NbtElement.COMPOUND_TYPE);
	}

	public static boolean hasString(NbtCompound nbt, String key) {
		return nbt.contains(key, NbtElement.STRING_TYPE);
	}

	public static boolean hasNumber(NbtCompound nbt, String key) {
		return nbt.contains(key, NbtElement.NUMBER_TYPE);
	}

	public static boolean hasInt(NbtCompound nbt, String key) {
		return nbt.contains(key, NbtElement.INT_TYPE);
	}

	public static boolean hasLong(NbtCompound nbt, String key) {
		return nbt.contains(key, NbtElement.LONG_TYPE);
	}

	public static boolean hasByte(NbtCompound nbt, String key) {
		return nbt.contains(key, NbtElement.BYTE_TYPE);
	}

	public static boolean hasIntArray(NbtCompound nbt, String key) {
		return nbt.contains(key, NbtElement.INT_ARRAY_TYPE);
	}

	public static boolean hasLongArray(NbtCompound nbt, String key) {
		return nbt.contains(key, NbtElement.LONG_ARRAY_TYPE);
	}

	public static boolean hasByteArray(NbtCompound nbt, String key) {
		return nbt.contains(key, NbtElement.BYTE_ARRAY_TYPE);
	}

	/** The key's list when its elements are {@code type}, else an empty list: {@code getList(key, TYPE)}. */
	public static NbtList list(NbtCompound nbt, String key, Class<? extends NbtElement> type) {
		return nbt.getList(key, typeId(type));
	}

	private static byte typeId(Class<? extends NbtElement> type) {
		if (type == NbtCompound.class) {
			return NbtElement.COMPOUND_TYPE;
		}
		if (type == NbtString.class) {
			return NbtElement.STRING_TYPE;
		}
		if (type == NbtList.class) {
			return NbtElement.LIST_TYPE;
		}
		if (type == NbtInt.class) {
			return NbtElement.INT_TYPE;
		}
		if (type == NbtDouble.class) {
			return NbtElement.DOUBLE_TYPE;
		}
		throw new IllegalArgumentException("No NBT list type for " + type);
	}

	public static NbtCompound getCompound(NbtCompound nbt, String key) {
		return nbt.getCompound(key);
	}

	public static NbtCompound getCompound(NbtList list, int index) {
		return list.getCompound(index);
	}

	public static int getInt(NbtCompound nbt, String key) {
		return nbt.getInt(key);
	}

	public static int getInt(NbtList list, int index) {
		return list.getInt(index);
	}

	public static long getLong(NbtCompound nbt, String key) {
		return nbt.getLong(key);
	}

	public static String getString(NbtCompound nbt, String key) {
		return nbt.getString(key);
	}

	public static String getString(NbtList list, int index) {
		return list.getString(index);
	}

	public static boolean getBoolean(NbtCompound nbt, String key) {
		return nbt.getBoolean(key);
	}

	public static float getFloat(NbtCompound nbt, String key) {
		return nbt.getFloat(key);
	}

	public static double getDouble(NbtCompound nbt, String key) {
		return nbt.getDouble(key);
	}

	public static double getDouble(NbtList list, int index) {
		return list.getDouble(index);
	}

	public static int[] ints(NbtCompound nbt, String key) {
		return nbt.getIntArray(key);
	}

	public static long[] longs(NbtCompound nbt, String key) {
		return nbt.getLongArray(key);
	}
	//?} else {
	/*/^* Writes a UUID as an int array of four (the 1.21.1 {@code putUuid} format; never the string form). ^/
	public static void putUuid(NbtCompound nbt, String key, UUID uuid) {
		long most = uuid.getMostSignificantBits();
		long least = uuid.getLeastSignificantBits();
		nbt.putIntArray(key, new int[] {(int) (most >> 32), (int) most, (int) (least >> 32), (int) least});
	}

	/^* Whether the key holds a readable UUID: an int array of exactly four. ^/
	public static boolean containsUuid(NbtCompound nbt, String key) {
		return nbt.get(key) instanceof NbtIntArray array && array.getIntArray().length == 4;
	}

	/^* Reads a UUID written by {@link #putUuid}. Throws on a missing or malformed value, like the old {@code getUuid}. ^/
	public static UUID getUuid(NbtCompound nbt, String key) {
		if (!(nbt.get(key) instanceof NbtIntArray array) || array.getIntArray().length != 4) {
			throw new IllegalArgumentException("Expected a UUID (int array of four) at '" + key + "'");
		}
		int[] ints = array.getIntArray();
		return new UUID((long) ints[0] << 32 | (ints[1] & 0xFFFFFFFFL), (long) ints[2] << 32 | (ints[3] & 0xFFFFFFFFL));
	}

	public static boolean hasList(NbtCompound nbt, String key) {
		return nbt.get(key) instanceof NbtList;
	}

	public static boolean hasCompound(NbtCompound nbt, String key) {
		return nbt.get(key) instanceof NbtCompound;
	}

	public static boolean hasString(NbtCompound nbt, String key) {
		return nbt.get(key) instanceof NbtString;
	}

	/^* Any numeric tag (byte to double), like the old {@code contains(key, NUMBER_TYPE)}. ^/
	public static boolean hasNumber(NbtCompound nbt, String key) {
		return nbt.get(key) instanceof AbstractNbtNumber;
	}

	public static boolean hasInt(NbtCompound nbt, String key) {
		return nbt.get(key) instanceof NbtInt;
	}

	public static boolean hasLong(NbtCompound nbt, String key) {
		return nbt.get(key) instanceof NbtLong;
	}

	public static boolean hasByte(NbtCompound nbt, String key) {
		return nbt.get(key) instanceof NbtByte;
	}

	public static boolean hasIntArray(NbtCompound nbt, String key) {
		return nbt.get(key) instanceof NbtIntArray;
	}

	public static boolean hasLongArray(NbtCompound nbt, String key) {
		return nbt.get(key) instanceof NbtLongArray;
	}

	public static boolean hasByteArray(NbtCompound nbt, String key) {
		return nbt.getByteArray(key).isPresent();
	}

	/^*
	 * The key's list the way 1.21.1's typed {@code getList(key, TYPE)} read it: the list when every element is a
	 * {@code type}, else an empty list. Use it on input that is not the mod's own (player schematics), so a list of
	 * the wrong tag type is skipped as before instead of being read element by element with fallbacks.
	 ^/
	public static NbtList list(NbtCompound nbt, String key, Class<? extends NbtElement> type) {
		NbtList list = nbt.getListOrEmpty(key);
		for (NbtElement element : list) {
			if (!type.isInstance(element)) {
				return new NbtList();
			}
		}
		return list;
	}

	public static NbtCompound getCompound(NbtCompound nbt, String key) {
		return nbt.getCompoundOrEmpty(key);
	}

	public static NbtCompound getCompound(NbtList list, int index) {
		return list.getCompoundOrEmpty(index);
	}

	public static int getInt(NbtCompound nbt, String key) {
		return nbt.getInt(key, 0);
	}

	public static int getInt(NbtList list, int index) {
		return list.getInt(index, 0);
	}

	public static long getLong(NbtCompound nbt, String key) {
		return nbt.getLong(key, 0L);
	}

	public static String getString(NbtCompound nbt, String key) {
		return nbt.getString(key, "");
	}

	public static String getString(NbtList list, int index) {
		return list.getString(index, "");
	}

	public static boolean getBoolean(NbtCompound nbt, String key) {
		return nbt.getBoolean(key, false);
	}

	public static float getFloat(NbtCompound nbt, String key) {
		return nbt.getFloat(key, 0.0F);
	}

	public static double getDouble(NbtCompound nbt, String key) {
		return nbt.getDouble(key, 0.0);
	}

	public static double getDouble(NbtList list, int index) {
		return list.getDouble(index, 0.0);
	}

	/^* The key's int array, or an empty one. ^/
	public static int[] ints(NbtCompound nbt, String key) {
		return nbt.getIntArray(key).orElseGet(() -> new int[0]);
	}

	/^* The key's long array, or an empty one: what the old {@code getLongArray} returned when it was missing. ^/
	public static long[] longs(NbtCompound nbt, String key) {
		return nbt.getLongArray(key).orElseGet(() -> new long[0]);
	}

	/^*
	 * The compounds of the key's list (empty when the key is missing). Throws when an element is not a compound, so a
	 * malformed record fails whole and is kept as it was, instead of being read with placeholders and saved altered.
	 ^/
	public static List<NbtCompound> compounds(NbtCompound nbt, String key) {
		NbtList list = nbt.getListOrEmpty(key);
		List<NbtCompound> compounds = new ArrayList<>(list.size());
		for (int index = 0; index < list.size(); index++) {
			compounds.add(list.getCompound(index).orElseThrow(() -> new IllegalArgumentException("'" + key + "' holds a non-compound entry")));
		}
		return compounds;
	}

	/^* The strings of the key's list (empty when the key is missing); throws when an element is not a string, like {@link #compounds}. ^/
	public static List<String> strings(NbtCompound nbt, String key) {
		NbtList list = nbt.getListOrEmpty(key);
		List<String> strings = new ArrayList<>(list.size());
		for (int index = 0; index < list.size(); index++) {
			strings.add(list.getString(index).orElseThrow(() -> new IllegalArgumentException("'" + key + "' holds a non-string entry")));
		}
		return strings;
	}

	/^* Encodes non-empty item stacks as a list of {id, count, components} compounds, the 1.21.1 inventory list format. ^/
	public static NbtList writeItems(List<ItemStack> stacks, RegistryWrapper.WrapperLookup registries) {
		NbtList list = new NbtList();
		for (ItemStack stack : stacks) {
			if (!stack.isEmpty()) {
				list.add(ItemStack.CODEC.encodeStart(registries.getOps(NbtOps.INSTANCE), stack).getOrThrow());
			}
		}
		return list;
	}

	/^*
	 * Decodes a list written by {@link #writeItems} at data version {@code from}: each stack is first updated to the
	 * game's current format (renamed items, changed components), so a stack saved by an older game still reads. An entry
	 * that no longer parses is logged and skipped, as the old reader did.
	 ^/
	public static List<ItemStack> readItems(NbtList list, RegistryWrapper.WrapperLookup registries, int from) {
		List<ItemStack> stacks = new ArrayList<>();
		for (NbtElement saved : list) {
			NbtElement entry = saved instanceof NbtCompound compound ? DataFixes.itemStack(compound, from) : saved;
			ItemStack.CODEC.parse(registries.getOps(NbtOps.INSTANCE), entry)
					.resultOrPartial(error -> TheDreamTableMod.LOGGER.warn("Skipping an item that no longer reads: {}", error))
					.ifPresent(stacks::add);
		}
		return stacks;
	}
	*///?}
}
