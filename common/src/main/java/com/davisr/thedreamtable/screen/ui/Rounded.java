package com.davisr.thedreamtable.screen.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * Rounded rectangles in screen pixels, not GUI pixels, so corners stay smooth at every GUI scale: one fill per corner
 * row, with a partly transparent pixel where the curve crosses it. Sizes are given in GUI pixels.
 */
public final class Rounded {
	private Rounded() {
	}

	public static void fill(DrawContext context, int x, int y, int width, int height, int radius, int color) {
		scaled(context, scale -> {
			int w = width * scale;
			int h = height * scale;
			int r = Math.max(0, Math.min(radius * scale, Math.min(w, h) / 2));
			int left = x * scale;
			int top = y * scale;
			context.fill(left, top + r, left + w, top + h - r, color);
			for (int row = 0; row < r; row++) {
				float inset = inset(r, row);
				span(context, left + inset, left + w - inset, top + row, color);
				span(context, left + inset, left + w - inset, top + h - 1 - row, color);
			}
		});
	}

	/** The border only, {@code thickness} GUI pixels wide, inside the bounds. */
	public static void outline(DrawContext context, int x, int y, int width, int height, int radius, int thickness, int color) {
		scaled(context, scale -> {
			int w = width * scale;
			int h = height * scale;
			int t = thickness * scale;
			int r = Math.max(0, Math.min(radius * scale, Math.min(w, h) / 2));
			int inner = Math.max(0, r - t);
			int left = x * scale;
			int top = y * scale;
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

	/** A filled box with a one pixel border. */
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

	/** Runs the fills with one unit per screen pixel, batched into one draw. */
	@SuppressWarnings("deprecation")
	private static void scaled(DrawContext context, java.util.function.IntConsumer drawing) {
		int scale = Math.max(1, (int) MinecraftClient.getInstance().getWindow().getScaleFactor());
		context.getMatrices().push();
		context.getMatrices().scale(1.0F / scale, 1.0F / scale, 1.0F);
		context.draw(() -> drawing.accept(scale));
		context.getMatrices().pop();
	}
}
