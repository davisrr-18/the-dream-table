package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwapPresetsTest {
	@TempDir
	Path dir;

	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void presetsSaveLoadResolveAndDelete() {
		Path file = dir.resolve(SwapPresets.FILE);
		SwapPresets.load(file);
		assertTrue(SwapPresets.list().isEmpty());

		assertTrue(SwapPresets.save(file, "Dark Spruce", Map.of(Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.COBBLESTONE, Items.DEEPSLATE_BRICKS)));
		SwapPresets.load(file);
		assertEquals(1, SwapPresets.list().size());
		SwapPresets.Preset loaded = SwapPresets.list().get(0);
		assertEquals("dark_spruce", loaded.name());
		assertEquals(Map.of(Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.COBBLESTONE, Items.DEEPSLATE_BRICKS), loaded.resolve());

		assertTrue(SwapPresets.delete(file, "dark_spruce"));
		assertFalse(SwapPresets.delete(file, "missing"));
		SwapPresets.load(file);
		assertTrue(SwapPresets.list().isEmpty());
	}
}
