package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.registry.ModItems;
import com.davisr.thedreamtable.screen.ui.layout.HomeLayout;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** The pieces the Build home page draws beyond the shared cards and buttons, in the same pixel style. */
public final class HomeArt {
	private static final int BOX_EDGE = 0xFF6F95BA;
	/** Lines of a big card's description; a longer translation is cut, never drawn over the art. */
	private static final int HERO_LINES = 4;
	private static final int LINE = 10;

	private HomeArt() {
	}

	/** Draws an item at {@code scale} times its size; pixel art stays sharp at whole scales. */
	public static void item(DrawContext context, ItemStack stack, int x, int y, int scale) {
		var matrices = context.getMatrices();
		matrices.push();
		matrices.translate(x, y, 0);
		matrices.scale(scale, scale, 1);
		context.drawItem(stack, 0, 0);
		matrices.pop();
	}

	/** The header's contents: the table, the name in capitals beside it, and the gear button. */
	public static void header(Painter painter, DrawContext context, HomeLayout layout, boolean gearHovered, boolean gearFocused) {
		UiRect logo = layout.logo();
		item(context, new ItemStack(ModItems.DREAM_TABLE.get()), logo.x(), logo.y(), 2);
		Text title = Text.literal(Text.translatable("gui.the_dream_table.title").getString().toUpperCase(Locale.ROOT)).formatted(Formatting.BOLD);
		int width = layout.gear().x() - layout.titleX() - 8;
		if (painter.fits(title, width)) {
			context.drawText(painter.text(), title, layout.titleX(), layout.titleY(), TITLE, true);
		} else {
			painter.fitted(context, title, layout.titleX(), layout.titleY(), width, TITLE, false);
		}
		UiRect gear = layout.gear();
		painter.buttonFrame(context, gear.x(), gear.y(), gear.width(), gear.height(), gearHovered, true, false);
		painter.gear(context, gear.x() + (gear.width() - 16) / 2, gear.y() + (gear.height() - 16) / 2);
		if (gearFocused) {
			painter.focusRing(context, gear.x(), gear.y(), gear.width(), gear.height());
		}
	}

	/**
	 * A section's name: one style for every box, plain text at the font's own size in the darkest blue, since bold draws each
	 * letter twice and reads as smudged at this size.
	 */
	public static void title(Painter painter, DrawContext context, Text title, int x, int y, int width) {
		painter.fitted(context, title, x, y, width, NAVY, false);
	}

	/** A section box: a light panel with a thin outline and its name on top. */
	public static void box(Painter painter, DrawContext context, HomeLayout layout, UiRect bounds, Text heading) {
		painter.ring(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), BOX_EDGE);
		context.fill(bounds.x() + 1, bounds.y() + 1, bounds.right() - 1, bounds.bottom() - 1, CARD_FILL_HOVER);
		context.fill(bounds.x() + 1, bounds.bottom() - 2, bounds.right() - 1, bounds.bottom() - 1, CARD_SHADE);
		int band = layout.heading();
		context.fill(bounds.x() + layout.pad(), bounds.y() + band - 3, bounds.right() - layout.pad(), bounds.y() + band - 2, CARD_SHADE);
		title(painter, context, heading, bounds.x() + layout.pad(), bounds.y() + (band - 3 - 8) / 2 + 1, bounds.width() - layout.pad() * 2);
	}

	/** A small outlined square, such as the number of a queue row or a project's picture. */
	public static void well(Painter painter, DrawContext context, UiRect bounds) {
		painter.ring(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), BOX_EDGE);
		context.fill(bounds.x() + 1, bounds.y() + 1, bounds.right() - 1, bounds.bottom() - 1, PANEL);
	}

	/**
	 * A big choice card with its name, a short description and two items drawn at double size. {@code slate} picks the
	 * dark look; the other is the theme blue.
	 */
	public static void hero(Painter painter, DrawContext context, HomeLayout layout, UiRect bounds, boolean hovered, boolean slate, Text title,
			Text description, ItemStack first, ItemStack second) {
		if (slate) {
			painter.frame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), NAVY, hovered ? 0xFF8DA0BF : 0xFF6B7C99, NAVY,
					0xFF3B4A63, 0xFF2A364B, 0xFF5B6B86);
		} else {
			painter.frame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), NAVY, hovered ? 0xFF5BB8F0 : 0xFF3F86C6, NAVY,
					BLUE, 0xFF1F5E98, 0xFF63A8E0);
		}
		int pad = layout.pad();
		int width = bounds.width() - 12;
		int x = bounds.x() + 6;
		int top = bounds.y() + pad + 2;
		// White on the card's blue reads best with the game's own shadow, which the cream panel does without.
		int titleWidth = painter.text().getWidth(title);
		if (titleWidth <= width) {
			context.drawText(painter.text(), title, x + (width - titleWidth) / 2, top, TITLE, true);
		} else {
			painter.fitted(context, title, x, top, width, TITLE, true);
		}
		List<OrderedText> lines = painter.text().wrapLines(description, width);
		for (int line = 0; line < Math.min(HERO_LINES, lines.size()); line++) {
			OrderedText text = lines.get(line);
			context.drawText(painter.text(), text, x + (width - painter.text().getWidth(text)) / 2, top + 16 + line * LINE, SUBTITLE, false);
		}
		int art = bounds.bottom() - pad - 32;
		item(context, first, bounds.x() + bounds.width() / 2 - 34, art, 2);
		item(context, second, bounds.x() + bounds.width() / 2 + 2, art, 2);
	}

	/** A progress bar, 8 px tall: a light track in a thin outline, filled with the theme blue. */
	public static void bar(Painter painter, DrawContext context, int x, int y, int width, int done, int total) {
		painter.ring(context, x, y, width, 8, BOX_EDGE);
		context.fill(x + 1, y + 1, x + width - 1, y + 7, CARD_SHADE);
		if (total > 0 && done > 0) {
			context.fill(x + 1, y + 1, x + 1 + Math.min(width - 2, (width - 2) * done / total), y + 7, BLUE);
		}
	}
}
