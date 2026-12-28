package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.capture.CaptureBox;
import com.davisr.thedreamtable.farm.capture.CaptureScan;
import com.davisr.thedreamtable.farm.capture.CaptureStructure;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportedSubfoldersTest {
	@TempDir
	Path root;

	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void scansSubfoldersSkipsHiddenAndTracksOwnFiles() throws IOException {
		Path global = Files.createDirectories(root.resolve("global"));
		Path own = Files.createDirectories(root.resolve("own"));
		writeSimpleStructure(global.resolve("root_farm.nbt"));
		writeSimpleStructure(Files.createDirectories(own.resolve("houses")).resolve("cottage.nbt"));
		writeSimpleStructure(Files.createDirectories(own.resolve(".hidden")).resolve("secret.nbt"));
		writeSimpleStructure(own.resolve("root_farm.nbt"));

		ImportedStructures.Imports imports = ImportedStructures.reload(List.of(global, own), own);
		assertEquals(2, imports.loaded());
		assertTrue(imports.templates().containsKey("nbt:root_farm"));
		assertTrue(imports.templates().containsKey("nbt:houses_cottage"));
		// root_farm came from global (higher precedence), so it is not marked as an editable own file.
		assertFalse(imports.ownFiles().containsKey("nbt:root_farm"));
		assertTrue(imports.ownFiles().containsKey("nbt:houses_cottage"));
		assertEquals("houses/cottage", imports.options().stream()
				.filter(o -> o.id().equals("nbt:houses_cottage"))
				.findFirst().orElseThrow().literalName());
	}

	private static void writeSimpleStructure(Path file) throws IOException {
		NbtCompound nbt = CaptureStructure.toNbt(CaptureBox.of(BlockPos.ORIGIN, BlockPos.ORIGIN),
				List.of(new CaptureScan.Entry(0, 0, 0, Blocks.STONE.getDefaultState())), List.of(), 3955);
		//? if <1.21 {
		/*NbtIo.writeCompressed(nbt, file.toFile());
		*///?} else {
		NbtIo.writeCompressed(nbt, file);
		//?}
	}
}
