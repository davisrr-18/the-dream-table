package com.davisr.thedreamtable.screen.ui;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.font.EmptyGlyphRenderer;
import net.minecraft.client.font.Font;
import net.minecraft.client.font.FreeTypeUtil;
import net.minecraft.client.font.Glyph;
import net.minecraft.client.font.GlyphRenderer;
import net.minecraft.client.font.RenderableGlyph;
import net.minecraft.client.texture.NativeImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FreeType;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.function.Function;

/**
 * A TrueType font for the menu, drawn the way the design was: outlines without hinting (the game hints its TrueType
 * glyphs, which thins small text and bends its shapes), coverage slightly darkened as text on a light ground needs,
 * and whole-pixel advances so letters keep even gaps. One instance serves one size in screen pixels.
 */
final class SmoothFont implements Font {
	/** Coverage is raised to this power: below one darkens the edges, like the design's rendering. */
	static final float COVERAGE_GAMMA = 0.8F;
	private static final byte[] CURVE = new byte[256];

	static {
		for (int value = 0; value < 256; value++) {
			CURVE[value] = (byte) Math.round(255 * Math.pow(value / 255.0, COVERAGE_GAMMA));
		}
	}

	private final ByteBuffer buffer;
	private final FT_Face face;
	private final IntSet provided = new IntOpenHashSet();
	private final Int2ObjectOpenHashMap<Glyph> glyphs = new Int2ObjectOpenHashMap<>();
	private boolean closed;

	/** Takes ownership of the bytes and the face: {@link #close} frees both. */
	SmoothFont(ByteBuffer buffer, FT_Face face, int pixels) {
		this.buffer = buffer;
		this.face = face;
		FreeTypeUtil.checkFatalError(FreeType.FT_Set_Pixel_Sizes(face, 0, pixels), "Setting font size");
		try (MemoryStack stack = MemoryStack.stackPush()) {
			IntBuffer index = stack.mallocInt(1);
			for (long code = FreeType.FT_Get_First_Char(face, index); index.get(0) != 0; code = FreeType.FT_Get_Next_Char(face, code, index)) {
				provided.add((int) code);
			}
		}
	}

	@Override
	public IntSet getProvidedGlyphs() {
		return provided;
	}

	@Override
	public Glyph getGlyph(int codePoint) {
		if (closed || !provided.contains(codePoint)) {
			return null;
		}
		return glyphs.computeIfAbsent(codePoint, this::load);
	}

	/** Metrics only ({@code checkError} is true on an error); the outline is rendered when the glyph is first drawn. */
	private Glyph load(int codePoint) {
		int index = FreeType.FT_Get_Char_Index(face, codePoint);
		if (index == 0 || FreeTypeUtil.checkError(FreeType.FT_Load_Glyph(face, index, FreeType.FT_LOAD_NO_HINTING), "Loading glyph")) {
			return null;
		}
		float advance = Math.round(face.glyph().advance().x() / 64.0F);
		return new Glyph() {
			@Override
			public float getAdvance() {
				return advance;
			}

			@Override
			public GlyphRenderer bake(Function<RenderableGlyph, GlyphRenderer> baker) {
				Raster raster = render(index);
				return raster == null ? EmptyGlyphRenderer.INSTANCE : baker.apply(raster);
			}
		};
	}

	private Raster render(int index) {
		if (closed || FreeTypeUtil.checkError(FreeType.FT_Load_Glyph(face, index, FreeType.FT_LOAD_NO_HINTING), "Loading glyph")) {
			return null;
		}
		FT_GlyphSlot slot = face.glyph();
		if (FreeTypeUtil.checkError(FreeType.FT_Render_Glyph(slot, FreeType.FT_RENDER_MODE_NORMAL), "Rendering glyph")) {
			return null;
		}
		FT_Bitmap bitmap = slot.bitmap();
		int width = bitmap.width();
		int height = bitmap.rows();
		if (width <= 0 || height <= 0) {
			return null;
		}
		int pitch = bitmap.pitch();
		ByteBuffer source = bitmap.buffer(Math.abs(pitch) * height);
		byte[] pixels = new byte[width * height];
		for (int row = 0; row < height; row++) {
			int from = pitch >= 0 ? row * pitch : (height - 1 - row) * -pitch;
			for (int column = 0; column < width; column++) {
				pixels[row * width + column] = CURVE[source.get(from + column) & 0xFF];
			}
		}
		return new Raster(width, height, slot.bitmap_left(), slot.bitmap_top(), pixels);
	}

	private record Raster(int width, int height, int left, int top, byte[] pixels) implements RenderableGlyph {
		@Override
		public int getWidth() {
			return width;
		}

		@Override
		public int getHeight() {
			return height;
		}

		@Override
		public void upload(int x, int y) {
			NativeImage image = new NativeImage(NativeImage.Format.LUMINANCE, width, height, false);
			for (int row = 0; row < height; row++) {
				for (int column = 0; column < width; column++) {
					image.setLuminance(column, row, pixels[row * width + column]);
				}
			}
			// Same arguments as the game's own TrueType glyphs; the last one closes the image.
			image.upload(0, x, y, 0, 0, width, height, false, true);
		}

		@Override
		public boolean hasColor() {
			return false;
		}

		@Override
		public float getOversample() {
			return 1.0F;
		}

		@Override
		public float getBearingX() {
			return left;
		}

		@Override
		public float getAscent() {
			return top;
		}
	}

	@Override
	public void close() {
		if (closed) {
			return;
		}
		closed = true;
		glyphs.clear();
		synchronized (FreeTypeUtil.LOCK) {
			FreeType.FT_Done_Face(face);
		}
		MemoryUtil.memFree(buffer);
	}
}
