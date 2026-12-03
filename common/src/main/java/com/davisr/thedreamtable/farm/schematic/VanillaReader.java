package com.davisr.thedreamtable.farm.schematic;

import com.davisr.thedreamtable.Nbts;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtList;

/** Structure block files ({@code .nbt}): a palette and a list of positioned blocks. */
final class VanillaReader {
	private VanillaReader() {
	}

	static boolean accepts(NbtCompound root) {
		return Nbts.hasList(root, "blocks");
	}

	static void read(NbtCompound root, StepCollector steps) {
		NbtList palette = palette(root);
		NbtList blocks = Nbts.list(root, "blocks", NbtCompound.class);
		for (int index = 0; index < blocks.size(); index++) {
			NbtCompound entry = Nbts.getCompound(blocks, index);
			NbtList pos = Nbts.list(entry, "pos", NbtInt.class);
			if (pos.size() < 3) {
				continue;
			}
			NbtCompound nbt = Nbts.hasCompound(entry, "nbt") ? Nbts.getCompound(entry, "nbt") : null;
			NbtCompound paletteEntry = Nbts.getCompound(palette, Nbts.getInt(entry, "state"));
			//? if <1.21.11 {
			BlockState state = NbtReading.state(paletteEntry);
			//?} else {
			/*BlockState state = NbtReading.state(paletteEntry, steps.dataVersion());
			*///?}
			if (state == null) {
				steps.unknown(Nbts.getString(paletteEntry, "Name"));
			} else {
				steps.block(Nbts.getInt(pos, 0), Nbts.getInt(pos, 1), Nbts.getInt(pos, 2), state, nbt);
			}
		}
		steps.entities(Nbts.list(root, "entities", NbtCompound.class));
	}

	private static NbtList palette(NbtCompound root) {
		if (Nbts.hasList(root, "palette")) {
			return Nbts.list(root, "palette", NbtCompound.class);
		}
		NbtList palettes = Nbts.list(root, "palettes", NbtList.class);
		//? if <1.21.11 {
		return palettes.isEmpty() ? new NbtList() : palettes.getList(0);
		//?} else {
		/*return palettes.isEmpty() ? new NbtList() : palettes.getListOrEmpty(0);
		*///?}
	}
}
