package com.davisr.thedreamtable.screen.ui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import com.davisr.thedreamtable.screen.ui.layout.LayoutMode;

import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

public final class Painter {
	private final TextRenderer text;

	public Painter(TextRenderer text) {
		this.text = text;
	}

	public TextRenderer text() {
		return text;
	}

	/** The menu's smooth fonts; both fall back to the game's font for glyphs they lack. */
	private static final Identifier FONT = Identifier.of(TheDreamTableMod.MOD_ID, "inter");
	private static final Identifier BOLD_FONT = Identifier.of(TheDreamTableMod.MOD_ID, "inter_bold");

	public static Text styled(Text label) {
		return Text.empty().setStyle(Style.EMPTY.withFont(FONT)).append(label);
	}

	public static Text bold(Text label) {
		return Text.empty().setStyle(Style.EMPTY.withFont(BOLD_FONT)).append(label);
	}

	public int width(Text label) {
		return text.getWidth(styled(label));
	}

	public List<OrderedText> wrap(Text label, int width) {
		return text.wrapLines(styled(label), width);
	}

	public void draw(DrawContext context, Text label, int x, int y, int color) {
		context.drawText(text, styled(label), x, y, color, false);
	}

	/** A group's name in the bold font. */
	public void heading(DrawContext context, Text label, int x, int y, int width) {
		line(context, bold(label), x, y, width, NAME, false);
	}

	/**
	 * The window: its body, the table's picture and the mod's name. With the side menu the name takes two lines over it,
	 * the page's subtitle stands over the content and the version sits at the foot of the menu.
	 */
	public void panel(DrawContext context, ScreenGeometry geometry, ItemStack logo, Text title, Text subtitle, Text version) {
		UiRect panel = geometry.panel();
		Rounded.shadow(context, panel.x(), panel.y(), panel.width(), panel.height(), 8);
		Rounded.box(context, panel.x(), panel.y(), panel.width(), panel.height(), 8, PANEL, PANEL_EDGE);
		boolean menu = geometry.mode() == LayoutMode.MENU;
		context.getMatrices().push();
		context.getMatrices().translate(panel.x() + 5, panel.y() + 7, 0);
		context.getMatrices().scale(1.5F, 1.5F, 1.0F);
		context.drawItem(logo, 0, 0);
		context.getMatrices().pop();
		int textX = panel.x() + 35;
		if (menu) {
			// The mod's name is not translated, so it always splits after "The".
			String[] words = title.getString().split(" ", 2);
			// "DREAM TABLE" is about 61 px in the bold font, so the name starts right after the picture.
			textX = panel.x() + 30;
			int room = ScreenGeometry.SIDEBAR_WIDTH - 30;
			heading(context, Text.literal(words[0].toUpperCase(Locale.ROOT)), textX, panel.y() + 10, room);
			if (words.length > 1) {
				heading(context, Text.literal(words[1].toUpperCase(Locale.ROOT)), textX, panel.y() + 21, room);
			}
			int contentX = geometry.viewport().x() + ScreenGeometry.CONTENT_INSET;
			fitted(context, subtitle, contentX, panel.y() + 15, panel.right() - 8 - contentX, HINT, false);
			int top = geometry.tabs().y();
			Rounded.box(context, panel.x() + 3, top, ScreenGeometry.SIDEBAR_WIDTH - 6, panel.bottom() - top - 16, 5, CARD_FILL, EDGE);
			fitted(context, version, panel.x() + 8, panel.bottom() - 12, ScreenGeometry.SIDEBAR_WIDTH - 16, MUTED, false);
		} else {
			int room = panel.width() - 43;
			heading(context, title, textX, panel.y() + 9, room);
			fitted(context, subtitle, textX, panel.y() + 22, room, HINT, false);
		}
	}

	/** The Settings tab's icon, since the game has no gear item; drawn where a tab gets no item. */
	private static final Identifier GEAR = Identifier.of(TheDreamTableMod.MOD_ID, "textures/gui/gear.png");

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
		line(context, styled(label), x, y, width, color, centered);
	}

	private void line(DrawContext context, Text styled, int x, int y, int width, int color, boolean centered) {
		OrderedText line = styled.asOrderedText();
		int textWidth = text.getWidth(line);
		if (textWidth <= width) {
			context.drawText(text, line, centered ? x + (width - textWidth) / 2 : x, y, color, false);
			return;
		}
		context.enableScissor(x, y - 1, x + width, y + 10);
		context.drawText(text, line, x - Marquee.offset(textWidth, width, Util.getMeasuringTimeMs()), y, color, false);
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
