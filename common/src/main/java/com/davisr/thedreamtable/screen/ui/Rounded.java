package com.davisr.thedreamtable.screen.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.function.IntUnaryOperator;

/**
 * Rounded rectangles in screen pixels, not in the current drawing units, so corners stay smooth at every GUI scale and
 * under the menu's own scale: one fill per corner row, with a partly transparent pixel where the curve crosses it.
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

	/** The border only, {@code thickness} units wide, inside the bounds. */
	public static void outline(DrawContext context, int x, int y, int width, int height, int radius, int thickness, int color) {
		scaled(context, scale -> {
			int left = px(x, scale);
			int top = px(y, scale);
			int w = px(x + width, scale) - left;
			int h = px(y + height, scale) - top;
			int t = Math.max(1, px(thickness, scale));
			int r = Math.max(0, Math.min(px(radius, scale), Math.min(w, h) / 2));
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
		});
	}

	/** A filled box with a one unit border. */
	public static void box(DrawContext context, int x, int y, int width, int height, int radius, int fill, int edge) {
		fill(context, x, y, width, height, radius, edge);
		fill(context, x + 1, y + 1, width - 2, height - 2, Math.max(0, radius - 1), fill);
	}

	public static void shadow(DrawContext context, int x, int y, int width, int height, int radius) {
		for (int spread = 3; spread > 0; spread--) {
			fill(context, x - spread + 1, y - spread + 3, width + 2 * spread - 2, height + 2 * spread - 2, radius + spread, Theme.SHADOW);
		}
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
