package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.TheDreamTableMod;
import com.mojang.blaze3d.platform.TextureUtil;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.Font;
import net.minecraft.client.font.FontFilterType;
import net.minecraft.client.font.FontStorage;
import net.minecraft.client.font.FreeTypeUtil;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.font.TrueTypeFont;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FreeType;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The menu's text. Glyphs are rasterized at the exact size they have on the screen and drawn one texel to one screen
 * pixel, snapped to whole pixels: a font prepared at a fixed size and scaled to the screen loses and doubles pixel
 * columns, which makes uneven letters. A line with a character the menu's font lacks is drawn with the game's font.
 */
public final class ScreenFont {
	public enum Weight {
		REGULAR("inter_regular"), MEDIUM("inter"), SEMIBOLD("inter_semibold"), BOLD("inter_bold"), EXTRABOLD("inter_extrabold");

		private final String file;

		Weight(String file) {
			this.file = file;
		}

		/** The font file, under the mod's assets. */
		public String path() {
			return "font/" + file + ".ttf";
		}
	}

	/** How far above the baseline the middle of a capital sits, as a share of the font size. */
	private static final float MIDDLE = 0.364F;
	/** The game puts a font's baseline this many units under the position it is given. */
	private static final int BASELINE = 7;
	/** More prepared sizes than this (a window resized many times) are all dropped when a menu opens. */
	private static final int KEPT = 48;

	private record Sized(TextRenderer renderer, FontStorage storage, TrueTypeFont font, IntSet glyphs) {
		/** A storage closes only its glyph textures, so the font, which owns the face and the file's bytes, is closed here. */
		void close() {
			storage.close();
			font.close();
		}
	}

	private static final Map<String, Sized> SIZES = new HashMap<>();

	private ScreenFont() {
	}

	/** Draws a line whose capitals are centred on {@code middle}; size and position are in the current drawing units. */
	public static void draw(DrawContext context, Weight weight, float size, OrderedText line, float x, float middle, int color) {
		Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
		float scale = matrix.m00();
		float screen = guiScale();
		float pixelsPerUnit = scale * screen;
		Sized sized = covering(weight, Math.max(4, Math.round(size * pixelsPerUnit)), line);
		context.getMatrices().push();
		if (sized == null) {
			TextRenderer game = MinecraftClient.getInstance().textRenderer;
			context.getMatrices().translate(x, middle, 0);
			context.getMatrices().scale(size / 9.0F, size / 9.0F, 1.0F);
			context.drawText(game, line, 0, -4, color, false);
		} else {
			int pixels = Math.max(4, Math.round(size * pixelsPerUnit));
			float left = Math.round((matrix.m30() + x * scale) * screen);
			float baseline = Math.round((matrix.m31() + middle * scale) * screen + pixels * MIDDLE);
			context.getMatrices().translate((left / screen - matrix.m30()) / scale, ((baseline - BASELINE) / screen - matrix.m31()) / scale, 0);
			context.getMatrices().scale(1.0F / pixelsPerUnit, 1.0F / pixelsPerUnit, 1.0F);
			context.drawText(sized.renderer(), line, 0, 0, color, false);
		}
		context.getMatrices().pop();
	}

	/** The width of a line of that size, in units of which {@code pixelsPerUnit} make one screen pixel each. */
	public static float width(Weight weight, float size, OrderedText line, float pixelsPerUnit) {
		Sized sized = covering(weight, Math.max(4, Math.round(size * pixelsPerUnit)), line);
		return sized == null ? MinecraftClient.getInstance().textRenderer.getWidth(line) * size / 9.0F
				: sized.renderer().getWidth(line) / pixelsPerUnit;
	}

	/** The text cut into lines at most {@code width} units wide. */
	public static List<OrderedText> wrap(Weight weight, float size, StringVisitable text, int width, float pixelsPerUnit) {
		// The same choice of font as drawing, or a line measured with one and drawn with the other would run past its box.
		StringBuilder characters = new StringBuilder();
		text.visit(part -> {
			characters.append(part);
			return Optional.empty();
		});
		Sized prepared = sized(weight, Math.max(4, Math.round(size * pixelsPerUnit)));
		boolean covered = prepared != null && characters.toString().codePoints().allMatch(codePoint -> codePoint == '\n' || prepared.glyphs().contains(codePoint));
		Sized sized = covered ? prepared : null;
		return sized == null ? MinecraftClient.getInstance().textRenderer.wrapLines(text, Math.round(width * 9.0F / size))
				: sized.renderer().wrapLines(text, Math.round(width * pixelsPerUnit));
	}

	/** Screen pixels in one GUI unit. */
	public static float guiScale() {
		return (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
	}

	/** Frees the prepared sizes once there are too many; called between frames, when none is being drawn. */
	public static void trim() {
		if (SIZES.size() > KEPT) {
			SIZES.values().forEach(sized -> {
				if (sized != null) {
					sized.close();
				}
			});
			SIZES.clear();
		}
	}

	/** The prepared size, or null when it has no glyph for some character of the line. */
	private static Sized covering(Weight weight, int pixels, OrderedText line) {
		Sized sized = sized(weight, pixels);
		if (sized == null) {
			return null;
		}
		return line.accept((index, style, codePoint) -> sized.glyphs().contains(codePoint)) ? sized : null;
	}

	private static Sized sized(Weight weight, int pixels) {
		String name = "screen_font/" + weight.name().toLowerCase(Locale.ROOT) + "/" + pixels;
		// A failed load is remembered as null, so it is logged once and the game's font is used.
		if (!SIZES.containsKey(name)) {
			SIZES.put(name, load(weight, pixels, Identifier.of(TheDreamTableMod.MOD_ID, name)));
		}
		return SIZES.get(name);
	}

	/** The same steps as the game's own TrueType provider, at the size asked for. */
	private static Sized load(Weight weight, int pixels, Identifier id) {
		MinecraftClient client = MinecraftClient.getInstance();
		// Whoever owns the memory at the moment of a failure frees it: the bytes, then the face, then the font, then the storage.
		ByteBuffer buffer = null;
		FT_Face face = null;
		TrueTypeFont font = null;
		FontStorage storage = null;
		try (InputStream stream = client.getResourceManager().open(Identifier.of(TheDreamTableMod.MOD_ID, weight.path()))) {
			buffer = TextureUtil.readResource(stream);
			buffer.flip();
			synchronized (FreeTypeUtil.LOCK) {
				try (MemoryStack stack = MemoryStack.stackPush()) {
					PointerBuffer pointer = stack.mallocPointer(1);
					FreeTypeUtil.checkFatalError(FreeType.FT_New_Memory_Face(FreeTypeUtil.initialize(), buffer, 0L, pointer), "Initializing font face");
					face = FT_Face.create(pointer.get());
					FreeTypeUtil.checkFatalError(FreeType.FT_Select_Charmap(face, FreeType.FT_ENCODING_UNICODE), "Finding unicode charmap");
				}
			}
			font = new TrueTypeFont(buffer, face, pixels, 1.0F, 0.0F, 0.0F, "");
			IntSet glyphs = font.getProvidedGlyphs();
			storage = new FontStorage(client.getTextureManager(), id);
			storage.setFonts(new ArrayList<>(List.of(new Font.FontFilterPair(font, FontFilterType.FilterMap.NO_FILTER))), Set.of());
			FontStorage prepared = storage;
			return new Sized(new TextRenderer(anyFont -> prepared, false), storage, font, glyphs);
		} catch (IOException | RuntimeException failure) {
			TheDreamTableMod.LOGGER.error("Could not prepare the menu font {}; using the game's font", id, failure);
			if (storage != null) {
				storage.close();
			}
			if (font != null) {
				font.close();
			} else {
				if (face != null) {
					synchronized (FreeTypeUtil.LOCK) {
						FreeType.FT_Done_Face(face);
					}
				}
				if (buffer != null) {
					MemoryUtil.memFree(buffer);
				}
			}
			return null;
		}
	}
}
