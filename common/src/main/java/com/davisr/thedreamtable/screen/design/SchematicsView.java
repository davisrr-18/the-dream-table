package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.ImportedStructures;
import com.davisr.thedreamtable.farm.MaterialSpec;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.ProjectState;
import com.davisr.thedreamtable.screen.page.SchemesPage;
import com.davisr.thedreamtable.screen.page.TimeText;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Preview 7 (My Schematics): the files as tiles and a last one that starts Capture Area, then the files that can't be
 * used with their reasons. A tile's picture is the block the structure uses most.
 */
public final class SchematicsView extends DesignPage {
	static final int HELP_HEIGHT = 30;
	static final int GRID_Y = BODY_Y + HELP_HEIGHT + 10;
	static final int COLUMNS = 4;
	static final int GAP = 8;
	static final int TILE_WIDTH = (WIDTH - GAP * (COLUMNS - 1)) / COLUMNS;
	static final int TILE_HEIGHT = 168;
	private static final int LINE = 15;

	private final DesignPages pages;
	private final SchemesPage rules;
	private int height = HELP_HEIGHT;

	public SchematicsView(PageContext ui, DesignPages pages) {
		super(ui);
		this.pages = pages;
		rules = new SchemesPage(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.schemes");
	}

	@Override
	public UiRect search() {
		return headerSearch();
	}

	static UiRect tile(int place) {
		return new UiRect(LEFT + place % COLUMNS * (TILE_WIDTH + GAP), GRID_Y + place / COLUMNS * (TILE_HEIGHT + GAP), TILE_WIDTH, TILE_HEIGHT);
	}

	private boolean matches(String name) {
		return name.toLowerCase(Locale.ROOT).contains(pages.search.text().trim().toLowerCase(Locale.ROOT));
	}

	@Override
	protected void body(Canvas canvas) {
		boolean local = SchemesPage.localWorld();
		int half = (WIDTH - GAP) / 2;
		button(canvas, "help", Text.translatable("gui.the_dream_table.info_button"), new UiRect(LEFT, BODY_Y, local ? half : WIDTH, HELP_HEIGHT),
				Style.SECONDARY, true, () -> ui.go(DreamTableScreenHandler.PAGE_SCHEMES_HELP, DreamTableScreenHandler.BUTTON_SCHEMES_HELP));
		if (local) {
			button(canvas, "open_folder", Text.translatable("gui.the_dream_table.open_folder"), new UiRect(RIGHT - half, BODY_Y, half, HELP_HEIGHT),
					Style.SECONDARY, true, () -> {
						ui.actions().click();
						rules.openFolder();
					});
		}
		List<FarmOption> schemes = SchemesPage.schemes();
		int place = 0;
		// The index stays the one in the full list: it is the button the tile presses.
		for (int index = 0; index < schemes.size(); index++) {
			if (matches(schemes.get(index).title().getString())) {
				drawTile(canvas, schemes.get(index), index, tile(place++));
			}
		}
		addTile(canvas, tile(place));
		int y = tile(place).bottom();
		List<ImportedStructures.Rejected> rejected = new ArrayList<>(FarmTemplates.rejected());
		rejected.removeIf(file -> !matches(file.name()));
		if (schemes.isEmpty() && FarmTemplates.rejected().isEmpty()) {
			y += 10;
			y += paragraph(canvas, Text.translatable("gui.the_dream_table.schemes_empty"), Face.STATUS, LEFT, y, WIDTH, LINE, HINT);
		}
		if (!rejected.isEmpty()) {
			y += 12;
			y += paragraph(canvas, Text.translatable("gui.the_dream_table.schemes_rejected"), Face.STATUS, LEFT, y, WIDTH, LINE, HINT) + 6;
			for (ImportedStructures.Rejected file : rejected) {
				y = rejectedRow(canvas, file, y) + 6;
			}
		}
		height = y - BODY_Y;
	}

	private void drawTile(Canvas canvas, FarmOption option, int index, UiRect tile) {
		boolean selected = option.id().equals(ui.farm());
		boolean usable = selected || !ProjectState.locked(ui.handler());
		FarmTemplate template = FarmTemplates.get(option.id());
		int steps = FarmTemplates.stepCount(option.id());
		int warnings = FarmTemplates.notes(option.id()).size();
		Text name = option.title();
		Text size = null;
		if (steps >= 0) {
			int seconds = BuildPace.secondsLeftAt(ui.handler().blocksPerSecondAt(ui.handler().getPace()), steps, 0);
			size = Text.translatable("gui.the_dream_table.with_eta", Text.translatable("gui.the_dream_table.farm_size", steps), TimeText.of(seconds));
		}
		Text warned = warnings == 0 ? null : Text.translatable(warnings == 1 ? "gui.the_dream_table.warning_one" : "gui.the_dream_table.warnings", warnings);
		Text narrated = Text.empty().append(name);
		if (size != null) {
			narrated = Text.translatable("gui.the_dream_table.joined", narrated, size);
		}
		if (warned != null) {
			narrated = Text.translatable("gui.the_dream_table.joined", narrated, warned);
		}
		String key = option.id();
		boolean hovered = region(key, narrated, tile, true, () -> rules.open(index));
		canvas.card(tile.x(), tile.y(), tile.width(), tile.height(), 6, usable ? hovered ? CARD_FILL_HOVER : CARD_FILL : DISABLED_FILL,
				hovered ? BLUE : EDGE);
		if (selected) {
			outline(canvas, tile);
		}
		int middle = tile.x() + tile.width() / 2;
		ItemStack picture = template == null ? new ItemStack(Items.STRUCTURE_BLOCK) : template.materials().stream()
				.max(Comparator.comparingInt(MaterialSpec::count)).map(spec -> new ItemStack(spec.item()))
				.orElseGet(() -> new ItemStack(Items.STRUCTURE_BLOCK));
		canvas.item(picture, middle - 36, tile.y() + 14, 72);
		canvas.text(name, Face.PANEL, middle, tile.y() + 108, tile.width() - 12, usable ? NAME : MUTED, Align.CENTER);
		if (size != null) {
			canvas.text(size, Face.STATE, middle, tile.y() + 132, tile.width() - 12, HINT, Align.CENTER);
		}
		if (warned != null) {
			canvas.text(warned, Face.STATE, middle, tile.y() + 150, tile.width() - 12, WARNING, Align.CENTER);
		}
		ring(canvas, key, tile);
	}

	private void addTile(Canvas canvas, UiRect tile) {
		Text label = Text.translatable("gui.the_dream_table.add_new");
		boolean hovered = region("add_new", label, tile, true, () -> {
			ui.actions().click();
			ui.actions().capture();
		});
		canvas.card(tile.x(), tile.y(), tile.width(), tile.height(), 6, hovered ? CARD_FILL_HOVER : PANEL, BLUE);
		int middle = tile.x() + tile.width() / 2;
		canvas.text(Text.literal("+"), Face.HERO, middle, tile.y() + 66, 30, BLUE, Align.CENTER);
		canvas.text(label, Face.PANEL, middle, tile.y() + 120, tile.width() - 12, NAME, Align.CENTER);
		ring(canvas, "add_new", tile);
	}

	/** A file that can't be used: its name and, wrapped, why. Returns where the row ends. */
	private int rejectedRow(Canvas canvas, ImportedStructures.Rejected file, int top) {
		int textWidth = WIDTH - 52;
		int rowHeight = 28 + Canvas.wrap(file.reason().text(), Face.STATE, textWidth, layout()).size() * 13 + 6;
		canvas.card(LEFT, top, WIDTH, rowHeight, 6, DISABLED_FILL, EDGE);
		canvas.item(new ItemStack(Items.BARRIER), LEFT + 10, top + 10, 24);
		canvas.text(Text.literal(file.name()), Face.PANEL, LEFT + 42, top + 16, textWidth, MUTED, Align.LEFT);
		paragraph(canvas, file.reason().text(), Face.STATE, LEFT + 42, top + 28, textWidth, 13, HINT);
		return top + rowHeight;
	}

	@Override
	protected int bodyHeight() {
		return height;
	}
}
