package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.farm.FarmMobs;
import net.minecraft.client.font.TextRenderer;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.gl.RenderPipelines;
*///?}
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import org.jetbrains.annotations.Nullable;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

public final class Painter {
	private final TextRenderer text;

	public Painter(TextRenderer text) {
		this.text = text;
	}

	public TextRenderer text() {
		return text;
	}

	public void panel(DrawContext context, int x, int y, int w, int height, Text title, Text subtitle) {
		int header = ScreenGeometry.HEADER_HEIGHT;
		context.fill(x + 3, y + 4, x + w + 3, y + height + 4, PANEL_SHADOW);

		fillRounded(context, x - 1, y - 1, x + w + 1, y + header, HEADER_BORDER);
		fillRounded(context, x, y, x + w, y + header - 1, HEADER_COLOR);
		context.fill(x + 2, y, x + w - 2, y + 1, HEADER_TOP_GLINT);
		context.fill(x + 1, y + 1, x + w - 1, y + 2, HEADER_TOP_LIGHT);
		context.fill(x, y + 2, x + 1, y + header - 3, HEADER_LEFT_LIGHT);
		context.fill(x + 1, y + 2, x + 2, y + header - 3, HEADER_LEFT_MID);
		context.fill(x + w - 2, y + 2, x + w - 1, y + header - 3, HEADER_LEFT_MID);
		context.fill(x + w - 1, y + 2, x + w, y + header - 3, HEADER_LEFT_LIGHT);
		// The right side and the bottom carry the same bright lines as the left side and the top, so the frame glows all around.
		context.fill(x + 1, y + header - 3, x + w - 1, y + header - 2, HEADER_TOP_LIGHT);
		context.fill(x + 2, y + header - 2, x + w - 2, y + header - 1, HEADER_TOP_GLINT);

		context.fill(x, y + header, x + w, y + height, PANEL);
		if (Theme.isDark()) {
			// ring() leaves each tab's four corner pixels open; on the dark panel they showed as black notches between the tabs.
			context.fill(x, y + header, x + w, y + header + ScreenGeometry.TABS_HEIGHT, OUTLINE);
		}
		context.fill(x, y + header, x + 1, y + height, PANEL_HIGHLIGHT);
		context.fill(x + w - 2, y + header, x + w - 1, y + height, PANEL_RIGHT_SHADE);
		context.fill(x + w - 1, y + header, x + w, y + height, PANEL_RIGHT_EDGE);
		context.fill(x, y + height - 2, x + w, y + height - 1, PANEL_BOTTOM_SHADE);
		context.fill(x, y + height - 1, x + w, y + height, PANEL_BOTTOM_EDGE);
		//? if <1.21.11 {
		context.drawBorder(x + 3, y + header + 3, w - 6, height - header - 7, PANEL_INNER_BORDER);
		//?} else {
		/*context.drawStrokedRectangle(x + 3, y + header + 3, w - 6, height - header - 7, PANEL_INNER_BORDER);
		*///?}

		int textLimit = w - 24;
		fitted(context, title, x + 12, y + 10, textLimit, TITLE, false);
		fitted(context, subtitle, x + 12, y + 24, textLimit, SUBTITLE, false);
	}

	/** The Settings tab's icon, since the game has no gear item; drawn where a tab gets no item. */
	private static final Identifier GEAR = Ids.of(TheDreamTableMod.MOD_ID, "textures/gui/gear.png");

	/** A wide tab's room around its label: the icon on the left and the border on the right. */
	public static final int TAB_CHROME = 31;

	public void tab(DrawContext context, ItemStack icon, Text label, UiRect bounds, boolean hovered, boolean selected, boolean compact) {
		int fill = selected ? CARD_FILL_SELECTED : hovered ? CARD_FILL_HOVER : CARD_FILL;
		int edge = selected ? SELECTED_EDGE : EDGE;
		ring(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), OUTLINE);
		ring(context, bounds.x() + 1, bounds.y() + 1, bounds.width() - 2, bounds.height() - 2, edge);
		context.fill(bounds.x() + 2, bounds.y() + 2, bounds.right() - 2, bounds.bottom() - 2, fill);
		int iconX = compact ? bounds.x() + (bounds.width() - 16) / 2 : bounds.x() + 7;
		if (icon.isEmpty()) {
			//? if <1.21.11 {
			context.drawTexture(GEAR, iconX, bounds.y() + 7, 0.0F, 0.0F, 16, 16, 16, 16);
			//?} else {
			/*context.drawTexture(RenderPipelines.GUI_TEXTURED, GEAR, iconX, bounds.y() + 7, 0.0F, 0.0F, 16, 16, 16, 16);
			*///?}
		} else {
			context.drawItem(icon, iconX, bounds.y() + 7);
		}
		if (!compact) {
			fitted(context, label, bounds.x() + 27, bounds.y() + 11, bounds.width() - TAB_CHROME, NAME, false);
		}
	}

	public void card(DrawContext context, ItemStack icon, Text label, int x, int y, int w, boolean hovered, boolean selected, boolean enabled) {
		card(context, icon, null, false, label, x, y, w, hovered, selected, enabled);
	}

	public void card(DrawContext context, ItemStack icon, @Nullable FarmMobs.Mob face, boolean animalGroup, Text label, int x, int y, int w, boolean hovered, boolean selected, boolean enabled) {
		drawCard(context, icon, face, animalGroup, label, x, y, w, hovered, selected, enabled);
	}

	private void drawCard(DrawContext context, ItemStack icon, @Nullable FarmMobs.Mob face, boolean animalGroup, Text label, int x, int y, int w, boolean hovered, boolean selected, boolean enabled) {
		boolean hover = enabled && hovered;
		if (!enabled) {
			disabledFrame(context, x, y, w, CARD_HEIGHT);
		} else if (selected) {
			ring(context, x, y, w, CARD_HEIGHT, SELECTED_OUTER);
			ring(context, x + 1, y + 1, w - 2, CARD_HEIGHT - 2, SELECTED_EDGE);
			ring(context, x + 2, y + 2, w - 4, CARD_HEIGHT - 4, SELECTED_INNER);
			context.fill(x + 3, y + 3, x + w - 3, y + CARD_HEIGHT - 3, CARD_HIGHLIGHT);
			context.fill(x + 4, y + 4, x + w - 4, y + CARD_HEIGHT - 4, CARD_FILL_SELECTED);
		} else {
			frame(context, x, y, w, CARD_HEIGHT, OUTLINE, hover ? EDGE_HOVER : EDGE, OUTLINE, hover ? CARD_FILL_HOVER : CARD_FILL, CARD_SHADE, CARD_HIGHLIGHT);
		}
		boolean hasPicture = face != null || animalGroup || !icon.isEmpty();
		if (hasPicture) {
			iconBox(context, x + 7, y + 6);
			if (face != null) {
				AnimalFaces.draw(context, face, x + 9, y + 8);
			} else if (animalGroup) {
				AnimalFaces.drawGroup(context, x + 9, y + 8);
			} else {
				context.drawItem(icon, x + 9, y + 8);
			}
		}
		fitted(context, label, textX(hasPicture, x), y + 12, textWidth(hasPicture, w), enabled ? NAME : MUTED, false);
	}

	/** A card with no icon, like the settings, starts its text at the left edge and uses the room the icon would take. */
	private static int textX(boolean hasPicture, int x) {
		return hasPicture ? x + 34 : x + 12;
	}

	private static int textWidth(boolean hasPicture, int w) {
		return w - (CARD_WIDTH - CARD_TEXT_WIDTH) + (hasPicture ? 0 : 22);
	}

	/** A card with a second, smaller line under the name, such as what an option does. */
	public void card(DrawContext context, ItemStack icon, Text label, Text detail, int x, int y, int w, boolean hovered, boolean selected, boolean enabled) {
		card(context, icon, null, false, label, detail, x, y, w, hovered, selected, enabled);
	}

	public void card(DrawContext context, ItemStack icon, @Nullable FarmMobs.Mob face, Text label, Text detail, int x, int y, int w, boolean hovered, boolean selected, boolean enabled) {
		card(context, icon, face, false, label, detail, x, y, w, hovered, selected, enabled);
	}

	public void card(DrawContext context, ItemStack icon, @Nullable FarmMobs.Mob face, boolean animalGroup, Text label, Text detail, int x, int y, int w, boolean hovered, boolean selected, boolean enabled) {
		drawCard(context, icon, face, animalGroup, Text.empty(), x, y, w, hovered, selected, enabled);
		boolean hasPicture = face != null || animalGroup || !icon.isEmpty();
		int textWidth = textWidth(hasPicture, w);
		fitted(context, label, textX(hasPicture, x), y + 7, textWidth, enabled ? NAME : MUTED, false);
		fitted(context, detail, textX(hasPicture, x), y + 19, textWidth, HINT, false);
	}

	/** A button showing an animal's 16x16 face and name, used by the Animal Farm chooser. */
	public void animalButton(DrawContext context, FarmMobs.Mob animal, Text label, int x, int y, int w, boolean hovered, boolean selected) {
		if (selected) {
			ring(context, x, y, w, BUTTON_HEIGHT, SELECTED_OUTER);
			ring(context, x + 1, y + 1, w - 2, BUTTON_HEIGHT - 2, SELECTED_EDGE);
			ring(context, x + 2, y + 2, w - 4, BUTTON_HEIGHT - 4, SELECTED_INNER);
			context.fill(x + 3, y + 3, x + w - 3, y + BUTTON_HEIGHT - 3, CARD_HIGHLIGHT);
			context.fill(x + 4, y + 4, x + w - 4, y + BUTTON_HEIGHT - 4, CARD_FILL_SELECTED);
		} else {
			frame(context, x, y, w, BUTTON_HEIGHT, OUTLINE, hovered ? EDGE_HOVER : EDGE, OUTLINE, hovered ? CARD_FILL_HOVER : CARD_FILL, CARD_SHADE, CARD_HIGHLIGHT);
		}
		AnimalFaces.draw(context, animal, x + 8, y + (BUTTON_HEIGHT - 16) / 2);
		fitted(context, label, x + 30, y + 10, Math.max(0, w - 38), NAME, false);
	}

	public void button(DrawContext context, Text label, int x, int y, int w, boolean hovered, boolean enabled, boolean primary) {
		boolean hover = enabled && hovered;
		int color;
		if (!enabled) {
			disabledFrame(context, x, y, w, BUTTON_HEIGHT);
			color = MUTED;
		} else if (primary) {
			frame(context, x, y, w, BUTTON_HEIGHT, OUTLINE, hover ? PRIMARY_EDGE_HOVER : PRIMARY_EDGE, OUTLINE, hover ? PRIMARY_FILL_HOVER : ACCENT_FILL, PRIMARY_SHADE, PRIMARY_HIGHLIGHT);
			color = TITLE;
		} else {
			frame(context, x, y, w, BUTTON_HEIGHT, OUTLINE, hover ? EDGE_HOVER : EDGE, OUTLINE, hover ? CARD_FILL_HOVER : CARD_FILL, CARD_SHADE, CARD_HIGHLIGHT);
			color = NAME;
		}
		fitted(context, label, x + 8, y + 10, w - 16, color, true);
	}

	/** A button with a smaller second line under the label, such as what it does or why it is off. */
	public void button(DrawContext context, Text label, Text detail, int x, int y, int w, boolean hovered, boolean enabled, boolean primary) {
		button(context, Text.empty(), x, y, w, hovered, enabled, primary);
		int color = !enabled ? MUTED : primary ? TITLE : NAME;
		fitted(context, label, x + 8, y + 5, w - 16, color, true);
		fitted(context, detail, x + 8, y + 15, w - 16, primary && enabled ? TITLE : HINT, true);
	}

	public void destructiveButton(DrawContext context, Text label, int x, int y, int w, boolean hovered, boolean enabled) {
		int color = enabled ? TITLE : MUTED;
		if (!enabled) {
			disabledFrame(context, x, y, w, BUTTON_HEIGHT);
		} else {
			frame(context, x, y, w, BUTTON_HEIGHT, DESTRUCTIVE_OUTER, hovered ? DESTRUCTIVE_EDGE_HOVER : DESTRUCTIVE_EDGE,
					DESTRUCTIVE_OUTER, hovered ? DESTRUCTIVE_FILL_HOVER : DESTRUCTIVE_FILL, DESTRUCTIVE_SHADE, DESTRUCTIVE_HIGHLIGHT);
		}
		fitted(context, label, x + 8, y + 10, w - 16, color, true);
	}

	/** A small button, {@code height} pixels tall, for filters, sorting and compact choices. */
	public void chip(DrawContext context, Text label, int x, int y, int width, int height, boolean hovered) {
		chip(context, label, x, y, width, height, hovered, false);
	}

	/** A small button that uses the selected card ring when chosen. */
	public void chip(DrawContext context, Text label, int x, int y, int width, int height, boolean hovered, boolean selected) {
		if (selected) {
			ring(context, x, y, width, height, SELECTED_OUTER);
			ring(context, x + 1, y + 1, width - 2, height - 2, SELECTED_EDGE);
			ring(context, x + 2, y + 2, width - 4, height - 4, SELECTED_INNER);
			context.fill(x + 3, y + 3, x + width - 3, y + height - 3, CARD_HIGHLIGHT);
			context.fill(x + 4, y + 4, x + width - 4, y + height - 4, CARD_FILL_SELECTED);
		} else {
			frame(context, x, y, width, height, OUTLINE, hovered ? EDGE_HOVER : EDGE, OUTLINE, hovered ? CARD_FILL_HOVER : CARD_FILL, CARD_SHADE, CARD_HIGHLIGHT);
		}
		fitted(context, label, x + 5, y + (height - 8) / 2, Math.max(0, width - 10), NAME, true);
	}

	/** A framed block with a title band at the top: title on the left, optional status on the right. */
	public void section(DrawContext context, int x, int y, int width, int height, int headerHeight, Text title, Text status) {
		ring(context, x, y, width, height, OUTLINE);
		ring(context, x + 1, y + 1, width - 2, height - 2, EDGE);
		context.fill(x + 2, y + 2, x + width - 2, y + height - 2, CARD_FILL);
		context.fill(x + 2, y + 2, x + width - 2, y + headerHeight, CARD_FILL_SELECTED);
		context.fill(x + 2, y + headerHeight, x + width - 2, y + headerHeight + 1, EDGE);

		int textX = x + 7;
		int textWidth = Math.max(0, width - 14);
		int textY = y + 2 + (headerHeight - 2 - 8) / 2;
		if (status == null || status.getString().isEmpty()) {
			fitted(context, title, textX, textY, textWidth, ACCENT, false);
			return;
		}
		int titleNeed = text.getWidth(title);
		int statusNeed = text.getWidth(status);
		if (titleNeed + 6 + statusNeed <= textWidth) {
			fitted(context, title, textX, textY, titleNeed, ACCENT, false);
			fitted(context, status, textX + textWidth - statusNeed, textY, statusNeed, HINT, false);
		} else {
			int titleWidth = Math.min(titleNeed, Math.max(0, textWidth / 2 - 3));
			int statusWidth = Math.max(0, textWidth - titleWidth - 6);
			fitted(context, title, textX, textY, titleWidth, ACCENT, false);
			fitted(context, status, textX + textWidth - statusWidth, textY, statusWidth, HINT, false);
		}
	}

	/**
	 * The keyboard focus ring, drawn inside the control's own bounds over its frame: navy, white, then theme cyan, so it
	 * reads on both the cream panel and a selected (cyan) card.
	 */
	public void focusRing(DrawContext context, int x, int y, int w, int h) {
		ring(context, x, y, w, h, NAVY);
		ring(context, x + 1, y + 1, w - 2, h - 2, TITLE);
		ring(context, x + 2, y + 2, w - 4, h - 4, CYAN);
	}

	public void field(DrawContext context, int x, int y, int width, int height, boolean focused) {
		ring(context, x, y, width, height, OUTLINE);
		ring(context, x + 1, y + 1, width - 2, height - 2, focused ? SELECTED_EDGE : EDGE);
		context.fill(x + 2, y + 2, x + width - 2, y + height - 2, CARD_FILL);
	}

	public void progress(DrawContext context, int x, int y, int width, int done, int total) {
		context.fill(x, y, x + width, y + 6, BAR_TRACK);
		if (total > 0) {
			int filled = Math.max(0, width * done / total);
			context.fill(x, y, x + filled, y + 6, BAR_FILL);
		}
	}

	/** A horizontal slider: the filled part of the track up to {@code fraction}, and a knob there. 12 px tall. */
	public void slider(DrawContext context, int x, int y, int width, float fraction, boolean active) {
		int knob = x + Math.round((width - 6) * Math.max(0.0F, Math.min(1.0F, fraction)));
		context.fill(x, y + 4, x + width, y + 8, BAR_TRACK);
		context.fill(x, y + 4, knob + 3, y + 8, active ? SELECTED_EDGE : BAR_FILL);
		context.fill(knob - 1, y - 1, knob + 7, y + 13, OUTLINE);
		context.fill(knob, y, knob + 6, y + 12, active ? SLIDER_KNOB_LIGHT : CARD_FILL);
		context.fill(knob + 1, y + 1, knob + 5, y + 11, active ? CARD_FILL_SELECTED : SLIDER_KNOB_LIGHT);
	}

	public void slotFrame(DrawContext context, int x, int y) {
		context.fill(x - 2, y - 2, x + 18, y + 18, EDGE);
		context.fill(x - 1, y - 1, x + 17, y + 17, SLOT_FILL);
	}

	public void ring(DrawContext context, int x, int y, int w, int h, int color) {
		context.fill(x + 1, y, x + w - 1, y + 1, color);
		context.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
		context.fill(x, y + 1, x + 1, y + h - 1, color);
		context.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	/**
	 * Draws the text in a box {@code width} wide: as is when it fits (centered in the box when asked), otherwise scrolling
	 * back and forth inside the box like vanilla button labels, so long text in any language stays readable.
	 */
	public void fitted(DrawContext context, Text label, int x, int y, int width, int color, boolean centered) {
		OrderedText line = label.asOrderedText();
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
		return text.getWidth(label) <= width;
	}

	public String trim(Text label, int width) {
		String raw = label.getString();
		if (text.getWidth(raw) <= width) {
			return raw;
		}
		String ellipsis = "...";
		return text.trimToWidth(raw, Math.max(0, width - text.getWidth(ellipsis))) + ellipsis;
	}

	private void disabledFrame(DrawContext context, int x, int y, int w, int h) {
		frame(context, x, y, w, h, DISABLED_OUTER, DISABLED_MIDDLE, DISABLED_OUTER, DISABLED_FILL, DISABLED_SHADE, DISABLED_HIGHLIGHT);
	}

	private void frame(DrawContext context, int x, int y, int w, int h, int outer, int middle, int inner, int fill, int shade, int highlight) {
		ring(context, x, y, w, h, outer);
		ring(context, x + 1, y + 1, w - 2, h - 2, middle);
		ring(context, x + 2, y + 2, w - 4, h - 4, inner);
		context.fill(x + 3, y + 3, x + w - 3, y + h - 3, fill);
		context.fill(x + 3, y + h - 4, x + w - 3, y + h - 3, shade);
		context.fill(x + w - 4, y + 3, x + w - 3, y + h - 3, shade);
		context.fill(x + 3, y + 3, x + w - 4, y + 4, highlight);
	}

	private void iconBox(DrawContext context, int x, int y) {
		context.fill(x, y, x + 20, y + 20, ICON_BOX_EDGE);
		context.fill(x + 1, y + 1, x + 19, y + 19, SLOT_FILL);
	}

	/** A box with its four corners cut by two pixels, as the header is. */
	private void fillRounded(DrawContext context, int x1, int y1, int x2, int y2, int color) {
		context.fill(x1 + 2, y1, x2 - 2, y1 + 1, color);
		context.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, color);
		context.fill(x1, y1 + 2, x2, y2 - 2, color);
		context.fill(x1 + 1, y2 - 2, x2 - 1, y2 - 1, color);
		context.fill(x1 + 2, y2 - 1, x2 - 2, y2, color);
	}
}
