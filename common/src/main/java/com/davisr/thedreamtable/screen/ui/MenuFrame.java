package com.davisr.thedreamtable.screen.ui;

import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** The side menu window of the approved design: raised tab, back sheet, brand, header buttons and the menu entries. */
public final class MenuFrame {
	public static final int ENTRY_X = 9;
	public static final int ENTRY_WIDTH = 154;
	public static final int ENTRY_HEIGHT = 47;
	public static final int ENTRIES = 6;
	public static final int HELP_X = 732;
	public static final int GEAR_X = 771;
	public static final int HEADER_BUTTON_Y = 30;
	public static final int HEADER_BUTTON = 32;

	private MenuFrame() {
	}

	public static int entryY(int index) {
		return 85 + Math.round(index * 47.4F);
	}

	public static void draw(Canvas canvas, ItemStack logo, Text title, Text subtitle, Text version, boolean help, Text question) {
		var context = canvas.context();
		Rounded.shadow(context, 18, 29, 823, 412, 12);
		Rounded.fill(context, 18, 29, 823, 412, 12, SHEET);
		Rounded.shadow(context, 0, 13, 818, 433, 14);
		Rounded.box(context, 0, 13, 818, 433, 14, PANEL, PANEL_EDGE);
		Rounded.fill(context, 0, 0, 212, 39, 12, PANEL);
		// The tab's right end is square, then slopes down into the window.
		context.fill(192, 0, 204, 39, PANEL);
		Rounded.slope(context, 204, 0, 17, 14, PANEL);
		canvas.item(logo, 14, 14, 54);
		// The mod's name is not translated, so it always splits after "The".
		List<String> words = List.of(title.getString().toUpperCase(Locale.ROOT).split(" ", 2));
		for (int line = 0; line < words.size(); line++) {
			canvas.text(Text.literal(words.get(line)), Canvas.Face.BRAND, 71, 32 + line * 17, 124, NAME, Canvas.Align.LEFT);
		}
		canvas.text(subtitle, Canvas.Face.STATUS, 230, 46, 480, HINT, Canvas.Align.LEFT);
		canvas.card(HELP_X, HEADER_BUTTON_Y, HEADER_BUTTON, HEADER_BUTTON, 5, CARD_FILL, EDGE);
		canvas.text(question, Canvas.Face.HERO, HELP_X + 16, HEADER_BUTTON_Y + 16, 24, help ? NAME : MUTED, Canvas.Align.CENTER);
		canvas.card(GEAR_X, HEADER_BUTTON_Y, HEADER_BUTTON, HEADER_BUTTON, 5, CARD_FILL, EDGE);
		context.drawTexture(Painter.GEAR, GEAR_X + 7, HEADER_BUTTON_Y + 7, 18, 18, 0.0F, 0.0F, 16, 16, 16, 16);
		canvas.card(ENTRY_X, 84, ENTRY_WIDTH, 285, 6, CARD_FILL, EDGE);
		canvas.text(version, Canvas.Face.VERSION, 19, 427, 140, HINT, Canvas.Align.LEFT);
	}

	public static void entry(Canvas canvas, int index, String icon, Text label, boolean hovered, boolean selected) {
		var context = canvas.context();
		int y = entryY(index);
		if (selected) {
			Rounded.gradient(context, ENTRY_X, y - 1, ENTRY_WIDTH, ENTRY_HEIGHT, 6, BLUE, BLUE_DEEP);
		} else {
			if (hovered) {
				Rounded.fill(context, ENTRY_X + 1, y, ENTRY_WIDTH - 2, ENTRY_HEIGHT - 1, 5, CARD_FILL_SELECTED);
			}
			if (index > 1) {
				context.fill(ENTRY_X + 1, y - 2, ENTRY_X + ENTRY_WIDTH - 1, y - 1, EDGE);
			}
		}
		int color = selected ? TITLE : NAME;
		canvas.icon(icon, 32, y + 22, color);
		canvas.text(label, Canvas.Face.MENU, 54, y + 23, 105, color, Canvas.Align.LEFT);
	}
}
