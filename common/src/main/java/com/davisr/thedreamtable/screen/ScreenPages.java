package com.davisr.thedreamtable.screen;

import com.davisr.thedreamtable.screen.page.CategoryPage;
import com.davisr.thedreamtable.screen.page.CoopPage;
import com.davisr.thedreamtable.screen.page.FarmControlsPage;
import com.davisr.thedreamtable.screen.page.FarmInfoPage;
import com.davisr.thedreamtable.screen.page.FarmPage;
import com.davisr.thedreamtable.screen.page.LoadedFarmsPage;
import com.davisr.thedreamtable.screen.page.MaterialsPage;
import com.davisr.thedreamtable.screen.page.OptionsPage;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.RequirementsPage;
import com.davisr.thedreamtable.screen.page.SchemesHelpPage;
import com.davisr.thedreamtable.screen.page.SchemesPage;
import com.davisr.thedreamtable.screen.page.SelectionPage;
import com.davisr.thedreamtable.screen.page.SpeedPage;
import com.davisr.thedreamtable.screen.page.SwapPage;
import com.davisr.thedreamtable.screen.page.SwapPresetsPage;
import com.davisr.thedreamtable.screen.page.TablePage;
import com.davisr.thedreamtable.screen.page.WorkPage;
import com.davisr.thedreamtable.screen.ui.FeedbackForm;
import com.davisr.thedreamtable.screen.ui.SearchBox;

/** The page objects of one screen, made together because they share its {@link PageContext}; a page id picks one. */
final class ScreenPages {
	private final TablePage selection;
	private final TablePage work;
	private final TablePage requirements;
	private final TablePage schemes;
	private final TablePage options;
	private final TablePage speed;
	private final TablePage category;
	private final TablePage loaded;
	private final TablePage farm;
	private final TablePage materials;
	private final TablePage swap;
	private final TablePage swapPresets;
	private final TablePage farmInfo;
	private final TablePage farmControls;
	private final TablePage schemesHelp;
	private final TablePage coop;

	ScreenPages(PageContext ui, SearchBox search, FeedbackForm feedback) {
		selection = new SelectionPage(ui);
		work = new WorkPage(ui);
		requirements = new RequirementsPage(ui);
		schemes = new SchemesPage(ui, search);
		options = new OptionsPage(ui, feedback);
		speed = new SpeedPage(ui);
		category = new CategoryPage(ui);
		loaded = new LoadedFarmsPage(ui, search);
		farm = new FarmPage(ui);
		materials = new MaterialsPage(ui);
		swap = new SwapPage(ui, search);
		swapPresets = new SwapPresetsPage(ui);
		farmInfo = new FarmInfoPage(ui);
		farmControls = new FarmControlsPage(ui);
		schemesHelp = new SchemesHelpPage(ui);
		coop = new CoopPage(ui);
	}

	/** The page for an id; an id no page claims shows the first page. */
	TablePage of(int page) {
		if (CategoryPage.isCategoryPage(page)) {
			return category;
		}
		return switch (page) {
			case DreamTableScreenHandler.PAGE_WORK -> work;
			case DreamTableScreenHandler.PAGE_REQUIREMENTS -> requirements;
			case DreamTableScreenHandler.PAGE_SCHEMES -> schemes;
			case DreamTableScreenHandler.PAGE_OPTIONS -> options;
			case DreamTableScreenHandler.PAGE_SPEED -> speed;
			case DreamTableScreenHandler.PAGE_LOADED -> loaded;
			case DreamTableScreenHandler.PAGE_FARM -> farm;
			case DreamTableScreenHandler.PAGE_MATERIALS -> materials;
			case DreamTableScreenHandler.PAGE_SWAP -> swap;
			case DreamTableScreenHandler.PAGE_SWAP_PRESETS -> swapPresets;
			case DreamTableScreenHandler.PAGE_FARM_INFO, DreamTableScreenHandler.PAGE_MY_FARM_INFO -> farmInfo;
			case DreamTableScreenHandler.PAGE_FARM_CONTROLS -> farmControls;
			case DreamTableScreenHandler.PAGE_SCHEMES_HELP -> schemesHelp;
			case DreamTableScreenHandler.PAGE_COOP -> coop;
			default -> selection;
		};
	}
}
