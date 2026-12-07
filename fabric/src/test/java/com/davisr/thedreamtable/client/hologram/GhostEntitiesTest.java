package com.davisr.thedreamtable.client.hologram;

import com.davisr.thedreamtable.client.hologram.GhostEntities.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GhostEntitiesTest {
	@Test
	void partsWithQuadsAlwaysTakeTheQuadPath() {
		assertEquals(Path.QUADS, GhostEntities.path(true, false, false));
		assertEquals(Path.QUADS, GhostEntities.path(true, false, true));
		assertEquals(Path.QUADS, GhostEntities.path(true, true, true));
	}

	@Test
	void animatedPartsWithARendererTakeTheBlockEntityPath() {
		assertEquals(Path.BLOCK_ENTITY, GhostEntities.path(false, true, true));
	}

	@Test
	void partsWithoutQuadsOrRendererFallBackToGhostCube() {
		assertEquals(Path.FALLBACK_CUBE, GhostEntities.path(false, true, false));
		assertEquals(Path.FALLBACK_CUBE, GhostEntities.path(false, false, false));
		assertEquals(Path.FALLBACK_CUBE, GhostEntities.path(false, false, true));
	}

	@Test
	void visibilityFollowsBuiltProgressAndLayerWindow() {
		assertFalse(GhostEntities.visible(2, 0, 3, 5), "already built");
		assertTrue(GhostEntities.visible(3, 0, 3, 5), "next step");
		assertTrue(GhostEntities.visible(4, 5, 3, 5), "on the top visible layer");
		assertFalse(GhostEntities.visible(4, 6, 3, 5), "above the visible layer window");
	}

	@Test
	void tintArgbMultipliesColorAndAlpha() {
		GhostRenderer.Tint normal = GhostRenderer.Tint.of(false, false, false, 0.0F);
		int white = 0xFFFFFFFF;
		int tinted = GhostEntities.tintArgb(white, normal);

		assertEquals(normal.alpha(), (tinted >>> 24) & 255);
		assertEquals((int) (255 * normal.red()), (tinted >>> 16) & 255);
		assertEquals((int) (255 * normal.green()), (tinted >>> 8) & 255);
		assertEquals((int) (255 * normal.blue()), tinted & 255);

		GhostRenderer.Tint refused = GhostRenderer.Tint.of(false, false, true, 0.5F);
		int redBed = 0xFFCC3333;
		int refusedBed = GhostEntities.tintArgb(redBed, refused);
		assertEquals(refused.alpha(), (refusedBed >>> 24) & 255);
		assertTrue(((refusedBed >>> 16) & 255) > ((refusedBed >>> 8) & 255));
	}
}
