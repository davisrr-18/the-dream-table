package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.ImportedStructures;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * My Schematics: the farms read from schematic files, then the files that can't be used, greyed out. A file that can't
 * be used says why in the detail line of its card, which scrolls when it is longer than the card. A How It Works button
 * above the list opens the help page on the folders, formats and reasons; in a world running on this computer an Open
 * Folder button next to it opens the mod's structures folder (made if missing) in the system's file browser.
 */
public final class SchemesPage implements TablePage {
	private static final int EMPTY_HEIGHT = 60 + BUTTON_HEIGHT;
	private static final int REJECTED_NOTE = 24;
	/** The How It Works button above the cards, and the gap under it. */
	static final int HELP_ROW = BUTTON_HEIGHT + CARD_GAP;

	private final PageContext ui;

	public SchemesPage(PageContext ui) {
		this.ui = ui;
	}

	/** The listed schematics. Each one's button id is BUTTON_SCHEME plus its index, so the list stops before the swap ids. */
	private static List<FarmOption> schemes() {
		return DreamTableScreenHandler.firstSchemes(FarmTemplates.imported());
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		List<FarmOption> schemes = schemes();
		List<ImportedStructures.Rejected> rejected = FarmTemplates.rejected();
		Text help = Text.translatable("gui.the_dream_table.info_button");
		if (schemes.isEmpty() && rejected.isEmpty()) {
			// Nothing to list: say so in the middle, with the way to add a file as the main button.
			ui.collectionNote(context, Text.translatable("gui.the_dream_table.schemes_empty"), emptyNoteY(ui.view()), HINT);
			if (localWorld()) {
				ui.buttonAt("open_folder", context, Text.translatable("gui.the_dream_table.open_folder"), ui.view().collectionX(), emptyFolderY(ui.view()), mouseX, mouseY, true, true);
			}
			ui.segmentAt("help", context, help, emptyHelpX(ui.view()), emptyHelpY(ui.view()), CARD_WIDTH, mouseX, mouseY, false, true);
			return;
		}
		if (localWorld()) {
			int width = halfWidth();
			ui.segmentAt("help", context, help, ui.view().collectionX(), helpY(ui.view()), width, mouseX, mouseY, false, true);
			ui.segmentAt("open_folder", context, Text.translatable("gui.the_dream_table.open_folder"), folderX(), helpY(ui.view()), width, mouseX, mouseY, false, true);
		} else {
			ui.buttonAt("help", context, help, ui.view().collectionX(), helpY(ui.view()), mouseX, mouseY, true, false);
		}
		boolean locked = ProjectState.locked(ui.handler());
		for (int index = 0; index < schemes.size(); index++) {
			FarmOption option = schemes.get(index);
			boolean selected = option.id().equals(ui.farm());
			int x = cardX(ui.view(), index);
			int y = cardY(ui.view(), index);
			drawCard(option, x, y, context, mouseX, mouseY, selected, !locked || selected);
		}
		if (!rejected.isEmpty()) {
			ui.collectionNote(context, Text.translatable("gui.the_dream_table.schemes_rejected"), rejectedNoteY(), HINT);
			for (int index = 0; index < rejected.size(); index++) {
				ImportedStructures.Rejected file = rejected.get(index);
				int x = cardX(ui.view(), index);
				int y = rejectedY(index);
				ui.cardAt(null, context, new ItemStack(Items.BARRIER), Text.literal(file.name()), file.reason().text(), x, y, mouseX, mouseY, false, false);
			}
		}
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		if (schemes().isEmpty() && FarmTemplates.rejected().isEmpty()) {
			if (localWorld() && ui.buttonHit(mouseX, mouseY, ui.view().collectionX(), emptyFolderY(ui.view()))) {
				openFolder();
				return true;
			}
			if (ui.view().hit(mouseX, mouseY, emptyHelpX(ui.view()), emptyHelpY(ui.view()), CARD_WIDTH, BUTTON_HEIGHT)) {
				openHelp();
				return true;
			}
			return false;
		}
		if (localWorld() && ui.view().hit(mouseX, mouseY, folderX(), helpY(ui.view()), halfWidth(), BUTTON_HEIGHT)) {
			openFolder();
			return true;
		}
		boolean helpHit = localWorld()
				? ui.view().hit(mouseX, mouseY, ui.view().collectionX(), helpY(ui.view()), halfWidth(), BUTTON_HEIGHT)
				: ui.buttonHit(mouseX, mouseY, ui.view().collectionX(), helpY(ui.view()));
		if (helpHit) {
			openHelp();
			return true;
		}
		List<FarmOption> schemes = schemes();
		for (int index = 0; index < schemes.size(); index++) {
			if (ui.cardHit(mouseX, mouseY, cardX(ui.view(), index), cardY(ui.view(), index))) {
				String id = schemes.get(index).id();
				if (!id.equals(ui.farm()) && ProjectState.locked(ui.handler())) {
					ui.message("gui.the_dream_table.farm_busy");
					return true;
				}
				ui.go(id, DreamTableScreenHandler.PAGE_WORK, DreamTableScreenHandler.BUTTON_SCHEME + index);
				return true;
			}
		}
		return false;
	}

	@Override
	public int contentHeight() {
		return PAD + HELP_ROW + listHeight() + 8;
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.schemes");
	}

	/** Only a world running on this computer reads the folder the button opens; on a server the list comes from the server's folders. */
	private static boolean localWorld() {
		return MinecraftClient.getInstance().isIntegratedServerRunning();
	}

	private int halfWidth() {
		return halfWidth(ui.view());
	}

	private int folderX() {
		return folderX(ui.view());
	}

	/** How It Works and Open Folder share the row, each half of the collection width. */
	static int halfWidth(com.davisr.thedreamtable.screen.ui.Viewport view) {
		return (view.flowWidth() - CARD_GAP) / 2;
	}

	static int folderX(com.davisr.thedreamtable.screen.ui.Viewport view) {
		return view.collectionX() + halfWidth(view) + CARD_GAP;
	}

	private void openHelp() {
		ui.go(DreamTableScreenHandler.PAGE_SCHEMES_HELP, DreamTableScreenHandler.BUTTON_SCHEMES_HELP);
	}

	static int emptyNoteY(com.davisr.thedreamtable.screen.ui.Viewport view) {
		return view.cardY(0) + 30;
	}

	static int emptyFolderY(com.davisr.thedreamtable.screen.ui.Viewport view) {
		return emptyNoteY(view) + 30;
	}

	static int emptyHelpY(com.davisr.thedreamtable.screen.ui.Viewport view) {
		return emptyFolderY(view) + BUTTON_HEIGHT + CARD_GAP;
	}

	static int emptyHelpX(com.davisr.thedreamtable.screen.ui.Viewport view) {
		return view.flowCenterX() - CARD_WIDTH / 2;
	}

	private void openFolder() {
		Path folder = ImportedStructures.ownFolder(Platform.paths().gameDir());
		try {
			Files.createDirectories(folder);
		} catch (IOException e) {
			ui.message("gui.the_dream_table.open_folder_failed");
			return;
		}
		Util.getOperatingSystem().open(folder);
	}

	private int listHeight() {
		return listHeight(ui.view(), schemes().size(), FarmTemplates.rejected().size());
	}

	private int rejectedNoteY() {
		return rejectedNoteY(ui.view(), schemes().size());
	}

	private int rejectedY(int index) {
		return rejectedY(ui.view(), index, schemes().size());
	}

	private void drawCard(FarmOption option, int x, int y, DrawContext context, int mouseX, int mouseY, boolean selected, boolean enabled) {
		int steps = FarmTemplates.stepCount(option.id());
		if (steps < 0) {
			ui.cardAt(option.id(), context, option.icon().getDefaultStack(), option.title(), x, y, mouseX, mouseY, selected, enabled);
			return;
		}
		int seconds = BuildPace.secondsLeftAt(ui.handler().blocksPerSecondAt(ui.handler().getPace()), steps, 0);
		Text detail = Text.translatable("gui.the_dream_table.with_eta", Text.translatable("gui.the_dream_table.farm_size", steps), TimeText.of(seconds));
		int warnings = FarmTemplates.notes(option.id()).size();
		if (warnings > 0) {
			Text count = Text.translatable(warnings == 1 ? "gui.the_dream_table.warning_one" : "gui.the_dream_table.warnings", warnings);
			detail = Text.translatable("gui.the_dream_table.joined", detail, count);
		}
		ui.cardAt(option.id(), context, option.icon().getDefaultStack(), option.title(), detail, x, y, mouseX, mouseY, selected, enabled);
	}

	static int cardX(com.davisr.thedreamtable.screen.ui.Viewport view, int index) {
		return view.gridCardX(index);
	}

	static int cardY(com.davisr.thedreamtable.screen.ui.Viewport view, int index) {
		return view.gridCardY(index) + HELP_ROW;
	}

	static int helpY(com.davisr.thedreamtable.screen.ui.Viewport view) {
		return view.cardY(0);
	}

	/** The top of the first row of cards, under the How It Works button. */
	static int firstRowY(com.davisr.thedreamtable.screen.ui.Viewport view) {
		return view.cardY(0) + HELP_ROW;
	}

	static int cardsHeight(com.davisr.thedreamtable.screen.ui.Viewport view, int count) {
		int rows = rows(view, count);
		return rows == 0 ? 0 : rows * CARD_HEIGHT + (rows - 1) * CARD_GAP;
	}

	static int rejectedNoteY(com.davisr.thedreamtable.screen.ui.Viewport view, int farms) {
		return firstRowY(view) + cardsHeight(view, farms) + (farms > 0 ? CARD_GAP : 0) + 2;
	}

	static int rejectedY(com.davisr.thedreamtable.screen.ui.Viewport view, int index, int farms) {
		return rejectedNoteY(view, farms) - 2 + REJECTED_NOTE + (index / columns(view)) * (CARD_HEIGHT + CARD_GAP);
	}

	static int listHeight(com.davisr.thedreamtable.screen.ui.Viewport view, int farms, int rejected) {
		if (farms == 0 && rejected == 0) {
			return EMPTY_HEIGHT;
		}
		int height = cardsHeight(view, farms);
		if (rejected > 0) {
			height += (farms > 0 ? CARD_GAP : 0) + REJECTED_NOTE + cardsHeight(view, rejected);
		}
		return height;
	}

	private static int rows(com.davisr.thedreamtable.screen.ui.Viewport view, int count) {
		return (Math.max(0, count) + columns(view) - 1) / columns(view);
	}

	private static int columns(com.davisr.thedreamtable.screen.ui.Viewport view) {
		return view.gridCardX(0) == view.gridCardX(1) ? 1 : 2;
	}

}
