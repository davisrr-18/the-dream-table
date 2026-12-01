package com.davisr.thedreamtable.screen.ui;

import net.minecraft.client.font.FreeTypeUtil;
import org.junit.jupiter.api.Test;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FreeType;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The menu font loads Inter, measures whole-pixel advances and renders a glyph; FreeType runs for real here. */
class SmoothFontTest {
	@Test
	void loadsMeasuresAndRendersALetter() throws Exception {
		byte[] bytes = SmoothFontTest.class.getResourceAsStream("/assets/the_dream_table/font/inter.ttf").readAllBytes();
		ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length).put(bytes).flip();
		FT_Face face;
		try (MemoryStack stack = MemoryStack.stackPush()) {
			PointerBuffer pointer = stack.mallocPointer(1);
			assertEquals(0, FreeType.FT_New_Memory_Face(FreeTypeUtil.initialize(), buffer, 0L, pointer));
			face = FT_Face.create(pointer.get());
			assertEquals(0, FreeType.FT_Select_Charmap(face, FreeType.FT_ENCODING_UNICODE));
		}
		SmoothFont font = new SmoothFont(buffer, face, 24);
		try {
			assertTrue(font.getProvidedGlyphs().contains('A'));
			var glyph = font.getGlyph('A');
			assertNotNull(glyph);
			assertEquals(Math.round(glyph.getAdvance()), glyph.getAdvance(), "whole-pixel advance");
			int[] size = new int[2];
			glyph.bake(raster -> {
				size[0] = raster.getWidth();
				size[1] = raster.getHeight();
				return null;
			});
			assertTrue(size[0] > 0 && size[1] > 10, "a 24 pixel A has a bitmap");
			assertNull(font.getGlyph(0x4E2D), "a character Inter lacks (a Chinese one) falls through");
		} finally {
			font.close();
		}
	}
}
