package com.davisr.thedreamtable.farm.schematic;

//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.Nbts;
*///?}
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
//? if <1.21.11 {
import net.minecraft.nbt.NbtElement;
//?} else {
/*import net.minecraft.nbt.NbtInt;
*///?}
import net.minecraft.nbt.NbtList;

/** Structure block files ({@code .nbt}): a palette and a list of positioned blocks. */
final class VanillaReader {
	private VanillaReader() {
	}

	static boolean accepts(NbtCompound root) {
		//? if <1.21.11 {
		return root.contains("blocks", NbtElement.LIST_TYPE);
		//?} else {
		/*return Nbts.hasList(root, "blocks");
		*///?}
	}

	static void read(NbtCompound root, StepCollector steps) {
		NbtList palette = palette(root);
		//? if <1.21.11 {
		NbtList blocks = root.getList("blocks", NbtElement.COMPOUND_TYPE);
		//?} else {
		/*NbtList blocks = Nbts.list(root, "blocks", NbtCompound.class);
		*///?}
		for (int index = 0; index < blocks.size(); index++) {
			//? if <1.21.11 {
			NbtCompound entry = blocks.getCompound(index);
			NbtList pos = entry.getList("pos", NbtElement.INT_TYPE);
			//?} else {
			/*NbtCompound entry = blocks.getCompoundOrEmpty(index);
			NbtList pos = Nbts.list(entry, "pos", NbtInt.class);
			*///?}
			if (pos.size() < 3) {
				continue;
			}
			//? if <1.21.11 {
			NbtCompound nbt = entry.contains("nbt", NbtElement.COMPOUND_TYPE) ? entry.getCompound("nbt") : null;
			NbtCompound paletteEntry = palette.getCompound(entry.getInt("state"));
			BlockState state = NbtReading.state(paletteEntry);
			//?} else {
			/*NbtCompound nbt = Nbts.hasCompound(entry, "nbt") ? entry.getCompoundOrEmpty("nbt") : null;
			NbtCompound paletteEntry = palette.getCompoundOrEmpty(entry.getInt("state", 0));
			BlockState state = NbtReading.state(paletteEntry, steps.dataVersion());
			*///?}
			if (state == null) {
				//? if <1.21.11 {
				steps.unknown(paletteEntry.getString("Name"));
				//?} else {
				/*steps.unknown(paletteEntry.getString("Name", ""));
				*///?}
			} else {
				//? if <1.21.11 {
				steps.block(pos.getInt(0), pos.getInt(1), pos.getInt(2), state, nbt);
				//?} else {
				/*steps.block(pos.getInt(0, 0), pos.getInt(1, 0), pos.getInt(2, 0), state, nbt);
				*///?}
			}
		}
		//? if <1.21.11 {
		steps.entities(root.getList("entities", NbtElement.COMPOUND_TYPE));
		//?} else {
		/*steps.entities(Nbts.list(root, "entities", NbtCompound.class));
		*///?}
	}

	private static NbtList palette(NbtCompound root) {
		//? if <1.21.11 {
		if (root.contains("palette", NbtElement.LIST_TYPE)) {
			return root.getList("palette", NbtElement.COMPOUND_TYPE);
		//?} else {
		/*if (Nbts.hasList(root, "palette")) {
			return Nbts.list(root, "palette", NbtCompound.class);
		*///?}
		}
		//? if <1.21.11 {
		NbtList palettes = root.getList("palettes", NbtElement.LIST_TYPE);
		return palettes.isEmpty() ? new NbtList() : palettes.getList(0);
		//?} else {
		/*NbtList palettes = Nbts.list(root, "palettes", NbtList.class);
		return palettes.isEmpty() ? new NbtList() : palettes.getListOrEmpty(0);
		*///?}
	}
}
