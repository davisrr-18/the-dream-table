package com.davisr.thedreamtable.screen.ui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.screen.ui.ScreenFont.Weight;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

public final class Painter {
	private final TextRenderer text;

	public Painter(TextRenderer text) {
		this.text = text;
	}

	public TextRenderer text() {
		return text;
	}

	/** The text size, and how far under a line's top the middle of its capitals sits, as with the game's font. */
	private static final float SIZE = 8.5F;
	private static final float MIDDLE = 3.9F;

	public int width(Text label) {
		return width(label.asOrderedText());
	}

	public int width(OrderedText line) {
		return (int) Math.ceil(ScreenFont.width(Weight.MEDIUM, SIZE, line, ScreenFont.guiScale()));
	}

	public List<OrderedText> wrap(Text label, int width) {
		return ScreenFont.wrap(Weight.MEDIUM, SIZE, label, width, ScreenFont.guiScale());
	}

	public void draw(DrawContext context, Text label, int x, int y, int color) {
		draw(context, label.asOrderedText(), x, y, color);
	}

	/** A line already wrapped by {@link #wrap}. */
	public void draw(DrawContext context, OrderedText line, int x, int y, int color) {
		ScreenFont.draw(context, Weight.MEDIUM, SIZE, line, x, y + MIDDLE, color);
	}

	/** A group's name in the bold font. */
	public void heading(DrawContext context, Text label, int x, int y, int width) {
		line(context, Weight.BOLD, label.asOrderedText(), x, y, width, NAME, false);
	}

	/** The window of the top-tab layouts: its body, the table's picture, the mod's name and the page's subtitle. */
	public void panel(DrawContext context, ScreenGeometry geometry, ItemStack logo, Text title, Text subtitle) {
		UiRect panel = geometry.panel();
		Rounded.shadow(context, panel.x(), panel.y(), panel.width(), panel.height(), 8);
		Rounded.box(context, panel.x(), panel.y(), panel.width(), panel.height(), 8, PANEL, PANEL_EDGE);
		context.getMatrices().push();
		context.getMatrices().translate(panel.x() + 7, panel.y() + 7, 0);
		context.getMatrices().scale(1.5F, 1.5F, 1.0F);
		context.drawItem(logo, 0, 0);
		context.getMatrices().pop();
		int room = panel.width() - 43;
		heading(context, title, panel.x() + 35, panel.y() + 9, room);
		fitted(context, subtitle, panel.x() + 35, panel.y() + 22, room, HINT, false);
	}

	/** The Settings tab's icon, since the game has no gear item; drawn where a tab gets no item. */
	static final Identifier GEAR = Identifier.of(TheDreamTableMod.MOD_ID, "textures/gui/gear.png");

	/** A top tab's room around its label: the icon on the left and the border on the right. */
	public static final int TAB_CHROME = 29;

	/** One entry of the menu, at the side or on top: filled blue when chosen. A compact one shows only its icon. */
	public void tab(DrawContext context, ItemStack icon, Text label, UiRect bounds, boolean hovered, boolean selected, boolean compact) {
		int fill = selected ? BLUE : hovered ? CARD_FILL_SELECTED : CARD_FILL;
		Rounded.box(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), 5, fill, selected ? BLUE : EDGE);
		int iconX = compact ? bounds.x() + (bounds.width() - 14) / 2 : bounds.x() + 4;
		context.getMatrices().push();
		context.getMatrices().translate(iconX, bounds.y() + (bounds.height() - 14) / 2.0F, 0);
		context.getMatrices().scale(0.875F, 0.875F, 1.0F);
		if (icon.isEmpty()) {
			context.drawTexture(GEAR, 0, 0, 0.0F, 0.0F, 16, 16, 16, 16);
		} else {
			context.drawItem(icon, 0, 0);
		}
		context.getMatrices().pop();
		if (!compact) {
			fitted(context, label, bounds.x() + 20, bounds.y() + (bounds.height() - 8) / 2, bounds.width() - 22, selected ? TITLE : NAME, false);
		}
	}

	public void card(DrawContext context, ItemStack icon, Text label, int x, int y, boolean hovered, boolean selected, boolean enabled) {
		card(context, icon, label, x, y, CARD_WIDTH, hovered, selected, enabled);
	}

	public void card(DrawContext context, ItemStack icon, Text label, int x, int y, int w, boolean hovered, boolean selected, boolean enabled) {
		boolean hover = enabled && hovered;
		if (!enabled) {
			disabledFrame(context, x, y, w, CARD_HEIGHT);
		} else {
			surface(context, x, y, w, CARD_HEIGHT, selected ? CARD_FILL_SELECTED : hover ? CARD_FILL_HOVER : CARD_FILL, selected || hover ? BLUE : EDGE);
			if (selected) {
				Rounded.outline(context, x + 1, y + 1, w - 2, CARD_HEIGHT - 2, 4, 1, BLUE);
			}
		}
		Rounded.fill(context, x + 7, y + 6, 20, 20, 3, ICON_FILL);
		context.drawItem(icon, x + 9, y + 8);
		fitted(context, label, x + 34, y + 12, w - (CARD_WIDTH - CARD_TEXT_WIDTH), enabled ? NAME : MUTED, false);
	}

	/** A card with a second, smaller line under the name, such as what an option does. */
	public void card(DrawContext context, ItemStack icon, Text label, Text detail, int x, int y, boolean hovered, boolean selected, boolean enabled) {
		card(context, icon, label, detail, x, y, CARD_WIDTH, hovered, selected, enabled);
	}

	public void card(DrawContext context, ItemStack icon, Text label, Text detail, int x, int y, int w, boolean hovered, boolean selected, boolean enabled) {
		card(context, icon, Text.empty(), x, y, w, hovered, selected, enabled);
		int textWidth = w - (CARD_WIDTH - CARD_TEXT_WIDTH);
		fitted(context, label, x + 34, y + 7, textWidth, enabled ? NAME : MUTED, false);
		fitted(context, detail, x + 34, y + 19, textWidth, HINT, false);
	}

	public void button(DrawContext context, Text label, int x, int y, boolean hovered, boolean enabled, boolean primary) {
		button(context, label, x, y, CARD_WIDTH, hovered, enabled, primary);
	}

	public void button(DrawContext context, Text label, int x, int y, int w, boolean hovered, boolean enabled, boolean primary) {
		boolean hover = enabled && hovered;
		int color;
		if (!enabled) {
			disabledFrame(context, x, y, w, BUTTON_HEIGHT);
			color = MUTED;
		} else if (primary) {
			int fill = hover ? BLUE_HOVER : BLUE;
			surface(context, x, y, w, BUTTON_HEIGHT, fill, fill);
			color = TITLE;
		} else {
			surface(context, x, y, w, BUTTON_HEIGHT, hover ? CARD_FILL_HOVER : CARD_FILL, hover ? BLUE : EDGE);
			color = NAME;
		}
		fitted(context, label, x + 8, y + 10, w - 16, color, true);
	}

	/** A button with a smaller second line under the label, such as what it does or why it is off. */
	public void button(DrawContext context, Text label, Text detail, int x, int y, boolean hovered, boolean enabled, boolean primary) {
		button(context, label, detail, x, y, CARD_WIDTH, hovered, enabled, primary);
	}

	public void button(DrawContext context, Text label, Text detail, int x, int y, int w, boolean hovered, boolean enabled, boolean primary) {
		button(context, Text.empty(), x, y, w, hovered, enabled, primary);
		int color = !enabled ? MUTED : primary ? TITLE : NAME;
		fitted(context, label, x + 8, y + 5, w - 16, color, true);
		fitted(context, detail, x + 8, y + 15, w - 16, primary && enabled ? TITLE : HINT, true);
	}

	public void destructiveButton(DrawContext context, Text label, int x, int y, boolean hovered, boolean enabled) {
		destructiveButton(context, label, x, y, CARD_WIDTH, hovered, enabled);
	}

	public void destructiveButton(DrawContext context, Text label, int x, int y, int w, boolean hovered, boolean enabled) {
		int color = enabled ? TITLE : MUTED;
		if (!enabled) {
			disabledFrame(context, x, y, w, BUTTON_HEIGHT);
		} else {
			int fill = hovered ? 0xFFC8473F : ERROR;
			surface(context, x, y, w, BUTTON_HEIGHT, fill, fill);
		}
		fitted(context, label, x + 8, y + 10, w - 16, color, true);
	}

	/** A small button, {@code height} pixels tall, for filters and sorting. */
	public void chip(DrawContext context, Text label, int x, int y, int width, int height, boolean hovered) {
		surface(context, x, y, width, height, hovered ? CARD_FILL_HOVER : CARD_FILL, hovered ? BLUE : EDGE);
		fitted(context, label, x + 4, y + (height - 8) / 2, width - 8, NAME, true);
	}

	/**
	 * The keyboard focus ring, drawn inside the control's own bounds over its frame: navy, white, then theme cyan, so it
	 * reads on both the cream panel and a selected (blue) card or menu entry.
	 */
	public void focusRing(DrawContext context, int x, int y, int w, int h) {
		Rounded.outline(context, x, y, w, h, 5, 1, NAVY);
		Rounded.outline(context, x + 1, y + 1, w - 2, h - 2, 4, 1, TITLE);
		Rounded.outline(context, x + 2, y + 2, w - 4, h - 4, 3, 1, CYAN);
	}

	public void field(DrawContext context, int x, int y, int width, int height, boolean focused) {
		Rounded.box(context, x, y, width, height, 4, CARD_FILL_HOVER, focused ? BLUE : EDGE);
	}

	public void progress(DrawContext context, int x, int y, int width, int done, int total) {
		Rounded.fill(context, x, y, width, 6, 3, TRACK);
		if (total > 0 && done > 0) {
			Rounded.fill(context, x, y, Math.min(width, Math.max(6, width * done / total)), 6, 3, BLUE);
		}
	}

	/** A horizontal slider: the filled part of the track up to {@code fraction}, and a knob there. 12 px tall. */
	public void slider(DrawContext context, int x, int y, int width, float fraction, boolean active) {
		int knob = x + Math.round((width - 6) * Math.max(0.0F, Math.min(1.0F, fraction)));
		Rounded.fill(context, x, y + 4, width, 4, 2, TRACK);
		Rounded.fill(context, x, y + 4, knob + 3 - x, 4, 2, active ? BLUE_HOVER : BLUE);
		Rounded.box(context, knob - 1, y, 8, 12, 4, TITLE, active ? CYAN : BLUE);
	}

	public void slotFrame(DrawContext context, int x, int y) {
		Rounded.box(context, x - 2, y - 2, 20, 20, 3, ICON_FILL, BLUE);
	}

	/**
	 * Draws the text in a box {@code width} wide: as is when it fits (centered in the box when asked), otherwise scrolling
	 * back and forth inside the box like vanilla button labels, so long text in any language stays readable.
	 */
	public void fitted(DrawContext context, Text label, int x, int y, int width, int color, boolean centered) {
		line(context, Weight.MEDIUM, label.asOrderedText(), x, y, width, color, centered);
	}

	private void line(DrawContext context, Weight weight, OrderedText line, int x, int y, int width, int color, boolean centered) {
		float textWidth = ScreenFont.width(weight, SIZE, line, ScreenFont.guiScale());
		if (textWidth <= width) {
			ScreenFont.draw(context, weight, SIZE, line, centered ? x + (width - textWidth) / 2 : x, y + MIDDLE, color);
			return;
		}
		context.enableScissor(x, y - 1, x + width, y + 10);
		ScreenFont.draw(context, weight, SIZE, line, x - Marquee.offset((int) Math.ceil(textWidth), width, Util.getMeasuringTimeMs()), y + MIDDLE, color);
		context.disableScissor();
	}

	public boolean fits(Text label, int width) {
		return width(label) <= width;
	}

	public String trim(Text label, int width) {
		String raw = label.getString();
		if (text.getWidth(raw) <= width) {
			return raw;
		}
		String ellipsis = "...";
		return text.trimToWidth(raw, Math.max(0, width - text.getWidth(ellipsis))) + ellipsis;
	}

	/** A card or button body: a soft shadow under a rounded, outlined box. */
	private void surface(DrawContext context, int x, int y, int w, int h, int fill, int edge) {
		Rounded.fill(context, x, y + 1, w, h, 4, SHADOW);
		Rounded.box(context, x, y, w, h, 4, fill, edge);
	}

	private void disabledFrame(DrawContext context, int x, int y, int w, int h) {
		Rounded.box(context, x, y, w, h, 4, DISABLED_FILL, EDGE);
	}
}
