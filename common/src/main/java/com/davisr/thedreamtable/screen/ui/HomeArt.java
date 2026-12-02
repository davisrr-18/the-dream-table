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

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** The pieces the Build home page draws beyond the shared cards and buttons, in the same pixel style. */
public final class HomeArt {
	private static final int BOX_EDGE = 0xFF6F95BA;
	/** Lines of a big card's description; a longer translation is cut, never drawn over the art. */
	private static final int HERO_LINES = 4;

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

	/** The header's contents: the table, the name in two lines and the gear button. */
	public static void header(Painter painter, DrawContext context, HomeLayout layout, boolean gearHovered, boolean gearFocused) {
		UiRect logo = layout.logo();
		item(context, new ItemStack(ModItems.DREAM_TABLE.get()), logo.x(), logo.y(), 2);
		painter.fitted(context, bold(Text.translatable("gui.the_dream_table.title").getString()), layout.titleX(), layout.titleY(),
				layout.gear().x() - layout.titleX() - 8, TITLE, false);
		UiRect gear = layout.gear();
		painter.buttonFrame(context, gear.x(), gear.y(), gear.width(), gear.height(), gearHovered, true, false);
		painter.gear(context, gear.x() + 4, gear.y() + 4);
		if (gearFocused) {
			painter.focusRing(context, gear.x(), gear.y(), gear.width(), gear.height());
		}
	}

	/** A section box: a light panel with a thin outline and its name in capitals on top. */
	public static void box(Painter painter, DrawContext context, UiRect bounds, Text heading) {
		painter.ring(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), BOX_EDGE);
		context.fill(bounds.x() + 1, bounds.y() + 1, bounds.right() - 1, bounds.bottom() - 1, CARD_FILL_HOVER);
		context.fill(bounds.x() + 1, bounds.bottom() - 2, bounds.right() - 1, bounds.bottom() - 1, CARD_SHADE);
		context.fill(bounds.x() + HomeLayout.PAD, bounds.y() + HomeLayout.HEADING - 4, bounds.right() - HomeLayout.PAD, bounds.y() + HomeLayout.HEADING - 3, CARD_SHADE);
		painter.fitted(context, bold(heading.getString()), bounds.x() + HomeLayout.PAD, bounds.y() + 7, bounds.width() - HomeLayout.PAD * 2, NAME, false);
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
	public static void hero(Painter painter, DrawContext context, UiRect bounds, boolean hovered, boolean slate, Text title, Text description,
			ItemStack first, ItemStack second) {
		if (slate) {
			painter.frame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), NAVY, hovered ? 0xFF8DA0BF : 0xFF6B7C99, NAVY,
					0xFF3B4A63, 0xFF2A364B, 0xFF5B6B86);
		} else {
			painter.frame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), NAVY, hovered ? 0xFF5BB8F0 : 0xFF3F86C6, NAVY,
					BLUE, 0xFF1F5E98, 0xFF63A8E0);
		}
		int width = bounds.width() - 12;
		int x = bounds.x() + 6;
		painter.fitted(context, bold(title.getString()), x, bounds.y() + 10, width, TITLE, true);
		List<OrderedText> lines = painter.text().wrapLines(description, width);
		for (int line = 0; line < Math.min(HERO_LINES, lines.size()); line++) {
			OrderedText text = lines.get(line);
			context.drawText(painter.text(), text, x + (width - painter.text().getWidth(text)) / 2, bounds.y() + 25 + line * 10, SUBTITLE, false);
		}
		int art = bounds.bottom() - HomeLayout.PAD - 32;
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

	private static Text bold(String text) {
		return Text.literal(text).formatted(Formatting.BOLD);
	}
}
