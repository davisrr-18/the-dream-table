package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.map.MapMode;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.ImportedStructures;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.SearchBox;
import com.davisr.thedreamtable.screen.ui.Viewport;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * My Schematics: search-filtered schematic files (including subfolders) and unusable files below them. Above the list sit
 * How It Works, Open Folder (local worlds), Capture Area (with cross-world hint) and, for operators/hosts with captured
 * schematics, Manage Captures.
 */
public final class SchemesPage implements TablePage {
	private static final int EMPTY_HEIGHT = 48;
	private static final int REJECTED_NOTE = 24;
	/** The two button rows above the cards, How It Works then Capture Area, with the gaps under them. */
	static final int HELP_ROW = 2 * (BUTTON_HEIGHT + CARD_GAP);

	private final PageContext ui;
	private final SearchBox search;
	private final SchemesManage manage = new SchemesManage();

	public SchemesPage(PageContext ui) {
		this(ui, null);
	}

	public SchemesPage(PageContext ui, SearchBox search) {
		this.ui = ui;
		this.search = search;
	}

	/** The listed schematics. Each one's button id is BUTTON_SCHEME plus its index, so the list stops before the swap ids. */
	private static List<FarmOption> schemes() {
		return DreamTableScreenHandler.firstSchemes(FarmTemplates.imported());
	}

	private record Shown(int index, FarmOption option) {
	}

	private List<Shown> filteredSchemes(List<FarmOption> all, boolean manageableOnly) {
		String query = query();
		List<Shown> out = new ArrayList<>();
		for (int index = 0; index < all.size(); index++) {
			FarmOption option = all.get(index);
			if (manageableOnly && !FarmTemplates.isManageable(option.id())) {
				continue;
			}
			if (matches(option.literalName(), query)) {
				out.add(new Shown(index, option));
			}
		}
		return out;
	}

	private List<ImportedStructures.Rejected> filteredRejected(List<ImportedStructures.Rejected> all) {
		String query = query();
		if (query.isEmpty()) {
			return all;
		}
		List<ImportedStructures.Rejected> out = new ArrayList<>();
		for (ImportedStructures.Rejected file : all) {
			if (matches(file.name(), query)) {
				out.add(file);
			}
		}
		return out;
	}

	private String query() {
		return search == null ? "" : search.text().trim().toLowerCase(Locale.ROOT);
	}

	private static boolean matches(String name, String query) {
		return query.isEmpty() || (name != null && name.toLowerCase(Locale.ROOT).contains(query));
	}

	private static int extraTop(boolean showManage) {
		return showManage ? SchemesManage.ROW_HEIGHT : 0;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		List<FarmOption> allSchemes = schemes();
		boolean showManage = manage.available(allSchemes);
		if (!showManage) {
			manage.reset();
		}
		int offset = extraTop(showManage);
		Viewport view = ui.view();
		drawTopButtons(context, view, showManage, mouseX, mouseY);
		if (manage.active()) {
			List<FarmOption> editable = filteredSchemes(allSchemes, true).stream().map(Shown::option).toList();
			manage.draw(ui, context, view, editable, firstRowY(view) + offset, mouseX, mouseY);
			return;
		}
		List<Shown> shown = filteredSchemes(allSchemes, false);
		List<ImportedStructures.Rejected> rejected = filteredRejected(FarmTemplates.rejected());
		if (allSchemes.isEmpty() && FarmTemplates.rejected().isEmpty()) {
			ui.collectionNote(context, Text.translatable("gui.the_dream_table.schemes_empty"), firstRowY(view) + offset, HINT);
		} else if (shown.isEmpty() && rejected.isEmpty()) {
			ui.collectionNote(context, Text.translatable("gui.the_dream_table.search_empty"), firstRowY(view) + offset, HINT);
		}
		boolean locked = ProjectState.locked(ui.handler());
		for (int pos = 0; pos < shown.size(); pos++) {
			FarmOption option = shown.get(pos).option();
			boolean selected = option.id().equals(ui.farm());
			FarmCards.pick(ui, context, option, cardX(view, pos), cardY(view, pos) + offset, CARD_WIDTH, mouseX, mouseY, selected, !locked || selected);
		}
		if (!rejected.isEmpty()) {
			ui.collectionNote(context, Text.translatable("gui.the_dream_table.schemes_rejected"), rejectedNoteY(view, shown.size()) + offset, HINT);
			for (int index = 0; index < rejected.size(); index++) {
				ImportedStructures.Rejected file = rejected.get(index);
				ui.cardAt(null, context, new ItemStack(Items.BARRIER), Text.literal(file.name()), file.reason().text(),
						cardX(view, index), rejectedY(view, index, shown.size()) + offset, mouseX, mouseY, false, false);
			}
		}
	}

	private void drawTopButtons(DrawContext context, Viewport view, boolean showManage, int mouseX, int mouseY) {
		Text help = Text.translatable("gui.the_dream_table.info_button");
		Text folder = Text.translatable("gui.the_dream_table.open_folder");
		boolean local = localWorld();
		if (paired(view)) {
			ui.buttonAt("help", context, help, view.collectionX(), helpY(view), view.flowWidth(), mouseX, mouseY, true, false);
		} else if (local) {
			int width = halfWidth();
			ui.segmentAt("help", context, help, view.collectionX(), helpY(view), width, mouseX, mouseY, false, true);
			ui.segmentAt("open_folder", context, folder, folderX(), helpY(view), width, mouseX, mouseY, false, true);
		} else {
			ui.buttonAt("help", context, help, view.collectionX(), helpY(view), mouseX, mouseY, true, false);
		}
		if (paired(view) && local) {
			ui.segmentAt("open_folder", context, folder, view.collectionX(), captureY(view), halfWidth(), mouseX, mouseY, false, true);
		}
		boolean capture = captureAllowed();
		Text captureLabel = Text.translatable("key.the_dream_table.capture");
		Text detail = Text.translatable(capture ? "gui.the_dream_table.capture_hint" : "gui.the_dream_table.capture_problem.not_allowed");
		ui.buttonAt("capture", context, captureLabel, detail, captureX(view, local), captureY(view), captureWidth(view, local), mouseX, mouseY, capture, false);
		if (showManage) {
			Text manageLabel = Text.translatable(manage.active() ? "gui.the_dream_table.schematic_manage_done" : "gui.the_dream_table.schematic_manage");
			ui.buttonAt("manage", context, manageLabel, view.collectionX(), manageY(view), view.flowWidth(), mouseX, mouseY, true, manage.active());
		}
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		List<FarmOption> allSchemes = schemes();
		boolean showManage = manage.available(allSchemes);
		int offset = extraTop(showManage);
		Viewport view = ui.view();
		boolean paired = paired(view);
		boolean local = localWorld();
		if (local && view.hit(mouseX, mouseY, paired ? view.collectionX() : folderX(), paired ? captureY(view) : helpY(view), halfWidth(), BUTTON_HEIGHT)) {
			openFolder();
			return true;
		}
		boolean helpHit = paired
				? view.hit(mouseX, mouseY, view.collectionX(), helpY(view), view.flowWidth(), BUTTON_HEIGHT)
				: local
				? view.hit(mouseX, mouseY, view.collectionX(), helpY(view), halfWidth(), BUTTON_HEIGHT)
				: ui.buttonHit(mouseX, mouseY, view.collectionX(), helpY(view));
		if (helpHit) {
			ui.go(DreamTableScreenHandler.PAGE_SCHEMES_HELP, DreamTableScreenHandler.BUTTON_SCHEMES_HELP);
			return true;
		}
		if (view.hit(mouseX, mouseY, captureX(view, local), captureY(view), captureWidth(view, local), BUTTON_HEIGHT)) {
			if (captureAllowed()) {
				ui.actions().click();
				ui.actions().capture();
			}
			return true;
		}
		if (showManage && view.hit(mouseX, mouseY, view.collectionX(), manageY(view), view.flowWidth(), BUTTON_HEIGHT)) {
			manage.toggle();
			ui.actions().click();
			return true;
		}
		if (manage.active()) {
			List<FarmOption> editable = filteredSchemes(allSchemes, true).stream().map(Shown::option).toList();
			return manage.click(ui, view, editable, firstRowY(view) + offset, mouseX, mouseY);
		}
		List<Shown> shown = filteredSchemes(allSchemes, false);
		for (int pos = 0; pos < shown.size(); pos++) {
			if (ui.cardHit(mouseX, mouseY, cardX(view, pos), cardY(view, pos) + offset)) {
				Shown entry = shown.get(pos);
				String id = entry.option().id();
				if (!id.equals(ui.farm()) && ProjectState.locked(ui.handler())) {
					ui.message("gui.the_dream_table.farm_busy");
					return true;
				}
				ui.go(id, DreamTableScreenHandler.PAGE_WORK, DreamTableScreenHandler.BUTTON_SCHEME + entry.index());
				return true;
			}
		}
		return false;
	}

	private boolean captureAllowed() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null) {
			return false;
		}
		if (ui.handler() != null && ui.handler().captureForAllAllowed()) {
			MapMode.setServerCaptureForAll(true);
		}
		return MapMode.captureAllowed(client);
	}

	@Override
	public int contentHeight() {
		List<FarmOption> allSchemes = schemes();
		boolean showManage = manage.available(allSchemes);
		int offset = extraTop(showManage);
		if (manage.active() && showManage) {
			int count = filteredSchemes(allSchemes, true).size();
			return PAD + HELP_ROW + offset + manage.listHeight(count, EMPTY_HEIGHT) + 8;
		}
		List<Shown> shown = filteredSchemes(allSchemes, false);
		List<ImportedStructures.Rejected> rejected = filteredRejected(FarmTemplates.rejected());
		return PAD + HELP_ROW + offset + listHeight(ui.view(), shown.size(), rejected.size()) + 8;
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.schemes");
	}

	private static boolean localWorld() {
		MinecraftClient client = MinecraftClient.getInstance();
		return client != null && client.isIntegratedServerRunning();
	}

	private int halfWidth() {
		return halfWidth(ui.view());
	}

	private int folderX() {
		return folderX(ui.view());
	}

	static int halfWidth(Viewport view) {
		return (view.flowWidth() - CARD_GAP) / 2;
	}

	static int folderX(Viewport view) {
		return view.collectionX() + halfWidth(view) + CARD_GAP;
	}

	private void openFolder() {
		Path folder = ImportedStructures.ownFolder(Platform.paths().gameDir());
		try {
			Files.createDirectories(folder);
		} catch (IOException e) {
			ui.message("gui.the_dream_table.open_folder_failed");
			return;
		}
		//? if <1.21 {
		/*Util.getOperatingSystem().open(folder.toFile());
		*///?} else {
		Util.getOperatingSystem().open(folder);
		//?}
	}

	static int cardX(Viewport view, int index) {
		return view.gridCardX(index);
	}

	static int cardY(Viewport view, int index) {
		return view.gridCardY(index) + HELP_ROW;
	}

	static int helpY(Viewport view) {
		return view.cardY(0);
	}

	static int captureY(Viewport view) {
		return helpY(view) + BUTTON_HEIGHT + CARD_GAP;
	}

	static int manageY(Viewport view) {
		return captureY(view) + BUTTON_HEIGHT + CARD_GAP;
	}

	static boolean paired(Viewport view) {
		return view.columnCount() > 1;
	}

	static int captureX(Viewport view, boolean local) {
		return paired(view) && local ? folderX(view) : view.collectionX();
	}

	static int captureWidth(Viewport view, boolean local) {
		return paired(view) && local ? halfWidth(view) : view.flowWidth();
	}

	static int firstRowY(Viewport view) {
		return view.cardY(0) + HELP_ROW;
	}

	static int cardsHeight(Viewport view, int count) {
		int rows = rows(view, count);
		return rows == 0 ? 0 : rows * CARD_HEIGHT + (rows - 1) * CARD_GAP;
	}

	static int rejectedNoteY(Viewport view, int farms) {
		return firstRowY(view) + cardsHeight(view, farms) + (farms > 0 ? CARD_GAP : 0) + 2;
	}

	static int rejectedY(Viewport view, int index, int farms) {
		return rejectedNoteY(view, farms) - 2 + REJECTED_NOTE + (index / columns(view)) * (CARD_HEIGHT + CARD_GAP);
	}

	static int listHeight(Viewport view, int farms, int rejected) {
		if (farms == 0 && rejected == 0) {
			return EMPTY_HEIGHT;
		}
		int height = cardsHeight(view, farms);
		if (rejected > 0) {
			height += (farms > 0 ? CARD_GAP : 0) + REJECTED_NOTE + cardsHeight(view, rejected);
		}
		return height;
	}

	private static int rows(Viewport view, int count) {
		return (Math.max(0, count) + columns(view) - 1) / columns(view);
	}

	private static int columns(Viewport view) {
		return view.gridCardX(0) == view.gridCardX(1) ? 1 : 2;
	}
}
