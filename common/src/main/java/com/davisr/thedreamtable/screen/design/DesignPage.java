package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.TablePage;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.Rounded;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.MenuLayout;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * A page of the side menu window, drawn like the approved previews in the design's units (see {@link MenuLayout}): a
 * header with a back button, the page's title in capitals and an optional control at the right, then a body that
 * scrolls. Coordinates are design units of the whole window; the body spans {@link #LEFT} to {@link #RIGHT} and starts
 * at {@link #BODY_Y}. Clickable parts are registered with {@link #region} while drawing, which also makes them reachable
 * by Tab and the narrator; a click runs the part's action.
 */
public abstract class DesignPage implements TablePage {
	public static final int LEFT = 177;
	public static final int RIGHT = 812;
	public static final int WIDTH = RIGHT - LEFT;
	public static final int HEADER_Y = 76;
	public static final int HEADER_HEIGHT = 32;
	public static final int BODY_Y = 118;
	/** The lowest point of the body inside the window, in design units. */
	public static final int BODY_BOTTOM = 437;

	public enum Style {
		PRIMARY, SECONDARY, DANGER
	}

	private record Region(UiRect bounds, boolean body, boolean enabled, Runnable action) {
	}

	protected final PageContext ui;
	private final List<Region> regions = new ArrayList<>();
	protected int mouseX;
	protected int mouseY;
	/** How far the body is scrolled, in design units; applied while the body is drawn. */
	private float scroll;
	private boolean inBody;

	protected DesignPage(PageContext ui) {
		this.ui = ui;
	}

	/** The page's name; the header shows it in capitals. */
	protected abstract Text title();

	/** Draws the body; y grows from {@link #BODY_Y} and the canvas already scrolls. */
	protected abstract void body(Canvas canvas);

	/** Draws over the body in GUI pixels, such as a game widget; nothing by default. */
	protected void overlay(DrawContext context) {
	}

	/** The body's height in design units, from {@link #BODY_Y} to below its last part. */
	protected abstract int bodyHeight();

	/** An extra control at the right of the header, such as a favorite star; nothing by default. */
	protected void headerRight(Canvas canvas) {
	}

	/** Where the page's search field goes, in design units, or null for none. The screen places the text box there. */
	public UiRect search() {
		return null;
	}

	@Override
	public final void drawChrome(DrawContext context, int mouseX, int mouseY) {
		regions.clear();
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		MenuLayout layout = layout();
		if (layout == null) {
			return;
		}
		scroll = 0;
		inBody = false;
		try (Canvas canvas = new Canvas(context, layout)) {
			UiRect back = new UiRect(LEFT, HEADER_Y, HEADER_HEIGHT, HEADER_HEIGHT);
			boolean hovered = region("back", Text.translatable("gui.the_dream_table.back"), back, true, () -> ui.actions().back());
			canvas.card(back.x(), back.y(), back.width(), back.height(), 6, hovered ? CARD_FILL_HOVER : CARD_FILL, hovered ? BLUE : EDGE);
			canvas.icon("back", back.x() + 16, back.y() + 16, NAME);
			ring(canvas, "back", back);
			canvas.text(Text.literal(title().getString().toUpperCase(Locale.ROOT)), Face.NAME, (LEFT + RIGHT) / 2, HEADER_Y + 16, titleWidth(), NAME, Align.CENTER);
			UiRect field = search();
			if (field != null) {
				Rounded.box(context, field.x(), field.y(), field.width(), field.height(), 5, CARD_FILL_HOVER, EDGE);
			}
			headerRight(canvas);
		}
	}

	/** The room for the centred title: short of the search field, which sits in the same row. */
	private int titleWidth() {
		UiRect field = search();
		return field == null ? WIDTH - 220 : Math.min(WIDTH - 220, 2 * (field.x() - (LEFT + RIGHT) / 2) - 12);
	}

	/** The search field in the header's right corner. */
	protected static UiRect headerSearch() {
		return new UiRect(RIGHT - 170, HEADER_Y, 170, HEADER_HEIGHT);
	}

	/** Draws a text wrapped to {@code width}, one line each {@code step} units from {@code y}; returns the height used. */
	protected int paragraph(Canvas canvas, Text text, Face face, int x, int y, int width, int step, int color) {
		List<OrderedText> lines = Canvas.wrap(text, face, width, layout());
		for (int line = 0; line < lines.size(); line++) {
			canvas.line(lines.get(line), face, x, y + step / 2 + line * step, color);
		}
		return lines.size() * step;
	}

	@Override
	public final void draw(DrawContext context, int mouseX, int mouseY) {
		MenuLayout layout = layout();
		if (layout == null) {
			return;
		}
		scroll = ui.view().scroll() / layout.scale();
		inBody = true;
		try (Canvas canvas = new Canvas(context, layout)) {
			context.getMatrices().translate(0, -scroll, 0);
			body(canvas);
		}
		inBody = false;
		overlay(context);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		for (Region region : List.copyOf(regions)) {
			UiRect bounds = region.bounds();
			if (hits(ui.view(), bounds, region.body(), mouseX, mouseY)) {
				if (region.enabled()) {
					region.action().run();
				}
				return true;
			}
		}
		return false;
	}

	/**
	 * Whether a click lands on a part. Header parts are always in view; a body part only inside the scrolling area, so
	 * one scrolled up under the header never takes the header's clicks.
	 */
	static boolean hits(Viewport view, UiRect bounds, boolean body, double x, double y) {
		return body ? view.hit(x, y, bounds.x(), bounds.y(), bounds.width(), bounds.height())
				: Viewport.inside(x, y, bounds.x(), bounds.y(), bounds.width(), bounds.height());
	}

	@Override
	public int contentHeight() {
		MenuLayout layout = layout();
		return layout == null ? 0 : Math.round((bodyHeight() + 6) * layout.scale());
	}

	@Override
	public Text subtitle() {
		return Text.empty();
	}

	protected MenuLayout layout() {
		return ui.view().menu();
	}

	/** A design rectangle of the body, as it is on the screen now, in GUI pixels. */
	protected UiRect onScreen(UiRect design) {
		return layout().rect(design.x(), Math.round(design.y() - (inBody ? scroll : 0)), design.width(), design.height());
	}

	/**
	 * Registers a clickable part, in design units, under a key that stays the same between frames, and says whether the
	 * mouse is over it while it can be used. Parts are reached by Tab in the order they are registered. Changing page or
	 * pressing a table button already clicks; an action that does neither plays the click itself.
	 */
	protected boolean region(String key, Text label, UiRect design, boolean enabled, Runnable action) {
		UiRect bounds = onScreen(design);
		regions.add(new Region(bounds, inBody, enabled, action));
		ui.region(key, label, bounds, enabled);
		boolean visible = !inBody || ui.view().inContent(mouseX, mouseY);
		return enabled && visible && Viewport.inside(mouseX, mouseY, bounds.x(), bounds.y(), bounds.width(), bounds.height());
	}

	/** The keyboard focus ring of a part, when it has the focus. */
	protected void ring(Canvas canvas, String key, UiRect design) {
		if (ui.focused(key)) {
			ui.painter().focusRing(canvas.context(), design.x(), design.y(), design.width(), design.height());
		}
	}

	/** A button in one of the design's three styles, its label centred. */
	protected boolean button(Canvas canvas, String key, Text label, UiRect r, Style style, boolean enabled, Runnable action) {
		boolean hovered = region(key, label, r, enabled, action);
		int fill;
		int edge;
		int color;
		if (!enabled) {
			fill = DISABLED_FILL;
			edge = EDGE;
			color = MUTED;
		} else if (style == Style.PRIMARY) {
			fill = hovered ? BLUE_HOVER : BLUE;
			edge = fill;
			color = TITLE;
		} else if (style == Style.DANGER) {
			fill = hovered ? 0xFFC8473F : ERROR;
			edge = fill;
			color = TITLE;
		} else {
			fill = hovered ? CARD_FILL_HOVER : CARD_FILL;
			edge = hovered ? BLUE : EDGE;
			color = NAME;
		}
		canvas.card(r.x(), r.y(), r.width(), r.height(), 6, fill, edge);
		canvas.text(label, Face.BUTTON, r.x() + r.width() / 2, r.y() + r.height() / 2, r.width() - 12, color, Align.CENTER);
		ring(canvas, key, r);
		return hovered;
	}

	/** The thick blue border of the chosen tile or card. */
	protected void outline(Canvas canvas, UiRect r) {
		Rounded.ring(canvas.context(), r.x(), r.y(), r.width(), r.height(), 6, 0, 2, BLUE);
	}

	/** A button with a second line under its label saying what it does, or why it is off. */
	protected void button(Canvas canvas, String key, Text label, Text detail, UiRect r, Style style, boolean enabled, Runnable action) {
		boolean hovered = region(key, Text.empty().append(label).append(". ").append(detail), r, enabled, action);
		boolean primary = enabled && style == Style.PRIMARY;
		int fill = !enabled ? DISABLED_FILL : primary ? hovered ? BLUE_HOVER : BLUE : hovered ? CARD_FILL_HOVER : CARD_FILL;
		canvas.card(r.x(), r.y(), r.width(), r.height(), 6, fill, primary ? fill : hovered ? BLUE : EDGE);
		int middle = r.x() + r.width() / 2;
		canvas.text(label, Face.BUTTON, middle, r.y() + r.height() / 2 - 8, r.width() - 14, primary ? TITLE : enabled ? NAME : MUTED, Align.CENTER);
		canvas.text(detail, Face.STATE, middle, r.y() + r.height() / 2 + 9, r.width() - 14, primary ? TITLE : HINT, Align.CENTER);
		ring(canvas, key, r);
	}

	/** The ON or OFF pill at the right of a setting row, as in the design. */
	protected void pill(Canvas canvas, int x, int y, boolean on) {
		Rounded.fill(canvas.context(), x, y, 30, 15, 3, on ? BLUE : 0xFFB5AC9B);
		canvas.text(Text.translatable(on ? "gui.the_dream_table.pill_on" : "gui.the_dream_table.pill_off"), Face.STATE, x + 15, y + 8, 28,
				TITLE, Align.CENTER);
	}

	/** A rounded progress bar, {@code fraction} filled. */
	protected void bar(Canvas canvas, int x, int y, int width, int height, float fraction) {
		Rounded.fill(canvas.context(), x, y, width, height, height / 2, TRACK);
		float part = Math.max(0, Math.min(1, fraction));
		if (part > 0) {
			Rounded.gradient(canvas.context(), x, y, Math.max(height, Math.round(width * part)), height, height / 2, BLUE, BLUE_DEEP);
		}
	}

	/** A row of the design's option lists: a card with a blue dot, a label and, when not null, an ON or OFF pill. */
	protected boolean dotRow(Canvas canvas, String key, Text label, UiRect r, Boolean on, boolean enabled, Runnable action) {
		boolean hovered = region(key, label, r, enabled, action);
		canvas.card(r.x(), r.y(), r.width(), r.height(), 5, enabled ? hovered ? CARD_FILL_HOVER : CARD_FILL : DISABLED_FILL, hovered ? BLUE : EDGE);
		Rounded.fill(canvas.context(), r.x() + 9, r.y() + r.height() / 2 - 5, 10, 10, 5, enabled ? BLUE : MUTED);
		canvas.text(label, Face.QUEUE, r.x() + 28, r.y() + r.height() / 2, r.width() - (on == null ? 36 : 76), enabled ? NAME : MUTED, Align.LEFT);
		if (on != null) {
			pill(canvas, r.right() - 40, r.y() + r.height() / 2 - 8, on);
		}
		ring(canvas, key, r);
		return hovered;
	}
}
