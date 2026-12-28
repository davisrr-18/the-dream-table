package com.davisr.thedreamtable.farm.capture;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchematicFilesTest {
	@TempDir
	Path root;

	@Test
	void renamePreservesExtensionAndSubfolder() throws IOException {
		Path own = Files.createDirectories(root.resolve("own"));
		Path sub = Files.createDirectories(own.resolve("houses"));
		Path file = sub.resolve("old_house.nbt");
		Files.writeString(file, "data");

		SchematicFiles.Result result = SchematicFiles.rename(own, List.of(), file, "Cozy Cottage");
		assertEquals(SchematicFiles.Outcome.OK, result.outcome());
		assertEquals("cozy_cottage.nbt", result.fileName());
		assertFalse(Files.exists(file));
		assertTrue(Files.isRegularFile(sub.resolve("cozy_cottage.nbt")));
	}

	@Test
	void renameRefusesCollisionInOtherFolder() throws IOException {
		Path own = Files.createDirectories(root.resolve("own"));
		Path other = Files.createDirectories(root.resolve("other"));
		Path file = own.resolve("mine.nbt");
		Files.writeString(file, "mine");
		Files.writeString(other.resolve("taken.schem"), "theirs");

		SchematicFiles.Result result = SchematicFiles.rename(own, List.of(other), file, "taken");
		assertEquals(SchematicFiles.Outcome.EXISTS, result.outcome());
		assertTrue(Files.isRegularFile(file));
	}

	@Test
	void deleteRemovesOwnFileAndRefusesFilesOutsideOwnFolder() throws IOException {
		Path own = Files.createDirectories(root.resolve("own"));
		Path outside = Files.createDirectories(root.resolve("outside"));
		Path ownFile = own.resolve("house.nbt");
		Path foreign = outside.resolve("keep.nbt");
		Files.writeString(ownFile, "a");
		Files.writeString(foreign, "b");

		assertEquals(SchematicFiles.Outcome.OK, SchematicFiles.delete(own, ownFile).outcome());
		assertFalse(Files.exists(ownFile));

		assertEquals(SchematicFiles.Outcome.NOT_FOUND, SchematicFiles.delete(own, foreign).outcome());
		assertTrue(Files.isRegularFile(foreign));
	}

	@Test
	void refusesSymlinkedOwnFolderRoot() throws IOException {
		Path targetDir = Files.createDirectories(root.resolve("real"));
		Path targetFile = targetDir.resolve("precious.nbt");
		Files.writeString(targetFile, "keep");
		Path symlinkRoot = root.resolve("link_own");
		try {
			Files.createSymbolicLink(symlinkRoot, targetDir);
		} catch (UnsupportedOperationException | IOException ignored) {
			return;
		}
		assertEquals(SchematicFiles.Outcome.NOT_FOUND, SchematicFiles.delete(symlinkRoot, symlinkRoot.resolve("precious.nbt")).outcome());
		assertTrue(Files.isRegularFile(targetFile));
	}
}
