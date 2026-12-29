package com.davisr.thedreamtable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The true or false settings: a value nobody meant as false must not silently switch an option off. */
class ConfigFlagTest {
	@Test
	void trueAndFalseAreReadInAnyCaseWithSpaces() {
		assertTrue(DreamTableConfig.flag("k", " TRUE ", false));
		assertFalse(DreamTableConfig.flag("k", "False", true));
	}

	@Test
	void aMissingValueIsTheDefault() {
		assertTrue(DreamTableConfig.flag("k", null, true));
		assertFalse(DreamTableConfig.flag("k", null, false));
	}

	@Test
	void anUnrecognizedValueIsTheDefaultNotFalse() {
		assertTrue(DreamTableConfig.flag("farm_protection_enabled", "yes", true));
		assertTrue(DreamTableConfig.flag("farm_protection_enabled", "", true));
		assertFalse(DreamTableConfig.flag("load_farms_while_offline", "1", false));
	}

	@Test
	void malformedConfigUsesDefaultsAndLeavesFileUntouched(@TempDir Path dir) throws IOException {
		Path file = dir.resolve(DreamTableConfig.FILE);
		String broken = "max_loaded_farms_per_player=1\nbad=\\uZZZZ\n";
		Files.writeString(file, broken);

		DreamTableConfig.load(file);

		assertEquals(DreamTableConfig.MAX_LOADED_DEFAULT, DreamTableConfig.maxLoadedFarms());
		assertEquals(broken, Files.readString(file));
	}

	@Test
	void captureAreaForAllDefaultsFalseAndLoadsTrue(@TempDir Path dir) throws IOException {
		Path file = dir.resolve(DreamTableConfig.FILE);
		DreamTableConfig.load(file);
		assertFalse(DreamTableConfig.captureAreaForAll());

		Files.writeString(file, "capture_area_for_all=true\n");
		DreamTableConfig.load(file);
		assertTrue(DreamTableConfig.captureAreaForAll());

		// Restore default so later tests see a clean config state.
		Files.writeString(file, "capture_area_for_all=false\n");
		DreamTableConfig.load(file);
	}

	@Test
	void trustedPlayersDefaultsTrueAndLoadsFalse(@TempDir Path dir) throws IOException {
		Path file = dir.resolve(DreamTableConfig.FILE);
		DreamTableConfig.load(file);
		assertTrue(DreamTableConfig.trustedPlayersEnabled());

		Files.writeString(file, "trusted_players_enabled=false\n");
		DreamTableConfig.load(file);
		assertFalse(DreamTableConfig.trustedPlayersEnabled());

		// Restore default so later tests see a clean config state.
		Files.writeString(file, "trusted_players_enabled=true\n");
		DreamTableConfig.load(file);
	}
}
