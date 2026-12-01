package com.davisr.thedreamtable.screen.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.function.IntUnaryOperator;

/**
 * Rounded rectangles in screen pixels, not in the current drawing units, so corners stay smooth at every GUI scale and
 * under the menu's own scale: one fill per corner row, with a partly transparent pixel where the curve crosses it.
 * Borders and rings are measured in screen pixels too ({@link #edge}), so they stay as thin as the design's at any size.
 */
public final class Rounded {
	private Rounded() {
	}

	public static void fill(DrawContext context, int x, int y, int width, int height, int radius, int color) {
		scaled(context, scale -> shape(context, px(x, scale), px(y, scale), px(x + width, scale), px(y + height, scale), px(radius, scale), row -> color));
	}

	/** A fill that fades from {@code top} to {@code bottom}. */
	public static void gradient(DrawContext context, int x, int y, int width, int height, int radius, int top, int bottom) {
		scaled(context, scale -> {
			int first = px(y, scale);
			int rows = Math.max(1, px(y + height, scale) - first);
			shape(context, px(x, scale), first, px(x + width, scale), first + rows, px(radius, scale),
					row -> mix(top, bottom, (row - first) / (float) rows));
		});
	}

	/** A right triangle: nothing wide at the top, {@code width} wide at the bottom, its straight side on the left. */
	public static void slope(DrawContext context, int x, int y, int width, int height, int color) {
		scaled(context, scale -> {
			int left = px(x, scale);
			int top = px(y, scale);
			int rows = px(y + height, scale) - top;
			float wide = width * scale;
			for (int row = 0; row < rows; row++) {
				span(context, left, left + wide * (row + 0.5F) / rows, top + row, color);
			}
		});
	}

	/** A filled box with a thin border. */
	public static void box(DrawContext context, int x, int y, int width, int height, int radius, int fill, int edge) {
		box(context, x, y, width, height, radius, fill, edge, 1);
	}

	/** A filled box whose border is {@code weight} thin borders wide, as a chosen card's. */
	public static void box(DrawContext context, int x, int y, int width, int height, int radius, int fill, int edge, int weight) {
		scaled(context, scale -> {
			int left = px(x, scale);
			int top = px(y, scale);
			int right = px(x + width, scale);
			int bottom = px(y + height, scale);
			int r = px(radius, scale);
			int e = edge(scale) * weight;
			shape(context, left, top, right, bottom, r, row -> edge);
			shape(context, left + e, top + e, right - e, bottom - e, Math.max(0, r - e), row -> fill);
		});
	}

	/** A ring {@code weight} thin borders wide, inside the bounds and {@code inset} thin borders in from them. */
	public static void ring(DrawContext context, int x, int y, int width, int height, int radius, int inset, int weight, int color) {
		scaled(context, scale -> {
			int e = edge(scale);
			int left = px(x, scale) + inset * e;
			int top = px(y, scale) + inset * e;
			ringPixels(context, left, top, px(x + width, scale) - inset * e - left, px(y + height, scale) - inset * e - top,
					Math.max(0, px(radius, scale) - inset * e), weight * e, color);
		});
	}

	/** The border only, {@code thickness} units wide, inside the bounds. */
	public static void outline(DrawContext context, int x, int y, int width, int height, int radius, int thickness, int color) {
		scaled(context, scale -> {
			int left = px(x, scale);
			int top = px(y, scale);
			ringPixels(context, left, top, px(x + width, scale) - left, px(y + height, scale) - top, px(radius, scale), Math.max(1, px(thickness, scale)), color);
		});
	}

	/** A window's soft shadow: wide and faint. */
	public static void shadow(DrawContext context, int x, int y, int width, int height, int radius) {
		shadow(context, x, y, width, height, radius, 7, 3, 0.16F);
	}

	/** A card's soft shadow, as in the design: short and faint. */
	public static void cardShadow(DrawContext context, int x, int y, int width, int height, int radius) {
		shadow(context, x, y, width, height, radius, 3, 1, 0.09F);
	}

	/**
	 * A blurred shadow under a box, {@code offset} units lower: a faint copy of the box, then rings one pixel wide that
	 * fade out over {@code spread} units, as the design's blurred shadows do.
	 */
	public static void shadow(DrawContext context, int x, int y, int width, int height, int radius, int spread, int offset, float strength) {
		scaled(context, scale -> {
			int left = px(x, scale);
			int top = px(y + offset, scale);
			int right = px(x + width, scale);
			int bottom = px(y + offset + height, scale);
			int r = px(radius, scale);
			int reach = Math.max(1, px(spread, scale));
			shape(context, left, top, right, bottom, r, row -> shade(strength));
			for (int ring = 1; ring <= reach; ring++) {
				float fade = 1.0F - ring / (reach + 1.0F);
				ringPixels(context, left - ring, top - ring, right - left + 2 * ring, bottom - top + 2 * ring, r + ring, 1, shade(strength * fade * fade));
			}
		});
	}

	/** One thin border in screen pixels for a drawing unit of {@code scale} screen pixels: about two at the usual sizes. */
	static int edge(float scale) {
		return Math.max(1, Math.round(scale * 0.7F));
	}

	private static int shade(float strength) {
		return Math.round(255 * Math.max(0, Math.min(1, strength))) << 24 | 0x2C1E0C;
	}

	/** How far from the straight side a corner of {@code radius} starts on {@code row}, counted from the flat edge. */
	static float inset(int radius, int row) {
		float fromCentre = radius - row - 0.5F;
		return radius - (float) Math.sqrt(Math.max(0.0F, radius * (float) radius - fromCentre * fromCentre));
	}

	private static int px(int units, float scale) {
		return Math.round(units * scale);
	}

	private static void shape(DrawContext context, int left, int top, int right, int bottom, int radius, IntUnaryOperator color) {
		int r = Math.max(0, Math.min(radius, Math.min(right - left, bottom - top) / 2));
		for (int line = top; line < bottom; line++) {
			int fromEdge = Math.min(line - top, bottom - 1 - line);
			float inset = fromEdge < r ? inset(r, fromEdge) : 0;
			span(context, left + inset, right - inset, line, color.applyAsInt(line));
		}
	}

	/** A ring in screen pixels: straight sides as single fills, curved rows as spans. */
	private static void ringPixels(DrawContext context, int left, int top, int w, int h, int radius, int thickness, int color) {
		if (w <= 0 || h <= 0) {
			return;
		}
		int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
		int t = Math.max(1, Math.min(thickness, Math.min(w, h) / 2));
		int inner = Math.max(0, r - t);
		int edge = Math.max(r, t);
		context.fill(left, top + edge, left + t, top + h - edge, color);
		context.fill(left + w - t, top + edge, left + w, top + h - edge, color);
		for (int row = 0; row < edge; row++) {
			float outer = row < r ? inset(r, row) : 0;
			for (int line : new int[] {top + row, top + h - 1 - row}) {
				if (row < t) {
					span(context, left + outer, left + w - outer, line, color);
				} else {
					float hole = t + (row - t < inner ? inset(inner, row - t) : 0);
					span(context, left + outer, left + hole, line, color);
					span(context, left + w - hole, left + w - outer, line, color);
				}
			}
		}
	}

	/** One screen row from {@code from} to {@code to}; a pixel only partly covered gets that much of the color's alpha. */
	private static void span(DrawContext context, float from, float to, int row, int color) {
		int first = (int) Math.ceil(from);
		int last = (int) Math.floor(to);
		if (last < first) {
			context.fill(last, row, first, row + 1, faded(color, to - from));
			return;
		}
		context.fill(first, row, last, row + 1, color);
		if (first > from) {
			context.fill(first - 1, row, first, row + 1, faded(color, first - from));
		}
		if (to > last) {
			context.fill(last, row, last + 1, row + 1, faded(color, to - last));
		}
	}

	static int faded(int color, float part) {
		int alpha = Math.round((color >>> 24) * Math.max(0.0F, Math.min(1.0F, part)));
		return alpha << 24 | color & 0xFFFFFF;
	}

	static int mix(int from, int to, float part) {
		int mixed = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int a = from >>> shift & 0xFF;
			int b = to >>> shift & 0xFF;
			mixed |= Math.round(a + (b - a) * part) << shift;
		}
		return mixed;
	}

	private interface Drawing {
		/** @param scale screen pixels per current drawing unit */
		void draw(float scale);
	}

	/** Runs the fills with one unit per screen pixel, batched into one draw. */
	@SuppressWarnings("deprecation")
	private static void scaled(DrawContext context, Drawing drawing) {
		float current = Math.abs(context.getMatrices().peek().getPositionMatrix().m00());
		float scale = current * (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
		if (scale <= 0) {
			return;
		}
		context.getMatrices().push();
		// On top of the current scale, so one unit becomes one screen pixel.
		context.getMatrices().scale(1.0F / scale, 1.0F / scale, 1.0F);
		context.draw(() -> drawing.draw(scale));
		context.getMatrices().pop();
	}
}
