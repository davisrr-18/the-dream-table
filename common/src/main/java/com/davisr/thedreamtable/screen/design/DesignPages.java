package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.ui.FeedbackForm;
import com.davisr.thedreamtable.screen.ui.SearchBox;

/** The side menu window's pages, made when first shown. The search box and feedback form are the screen's own widgets. */
public final class DesignPages {
	private final PageContext ui;
	final SearchBox search;
	final FeedbackForm feedback;
	private FarmsView farms;
	private WorkView work;
	private HelpView help;
	private QueueView queue;
	private RequirementsView requirements;
	private MaterialsView materials;
	private ReplaceView replace;
	private SpeedView speed;
	private BuildsView builds;
	private FarmView farm;
	private SchematicsView schematics;
	private SettingsView settings;

	public DesignPages(PageContext ui, SearchBox search, FeedbackForm feedback) {
		this.ui = ui;
		this.search = search;
		this.feedback = feedback;
	}

	public DesignPage farms() {
		if (farms == null) {
			farms = new FarmsView(ui, this);
		}
		return farms;
	}

	public DesignPage work() {
		if (work == null) {
			work = new WorkView(ui, this);
		}
		return work;
	}

	public DesignPage help() {
		if (help == null) {
			help = new HelpView(ui, this);
		}
		return help;
	}

	public DesignPage queue() {
		if (queue == null) {
			queue = new QueueView(ui, this);
		}
		return queue;
	}

	public DesignPage requirements() {
		if (requirements == null) {
			requirements = new RequirementsView(ui, this);
		}
		return requirements;
	}

	public DesignPage materials() {
		if (materials == null) {
			materials = new MaterialsView(ui, this);
		}
		return materials;
	}

	public DesignPage replace() {
		if (replace == null) {
			replace = new ReplaceView(ui, this);
		}
		return replace;
	}

	public DesignPage speed() {
		if (speed == null) {
			speed = new SpeedView(ui, this);
		}
		return speed;
	}

	public DesignPage builds() {
		if (builds == null) {
			builds = new BuildsView(ui, this);
		}
		return builds;
	}

	public DesignPage farm() {
		if (farm == null) {
			farm = new FarmView(ui, this);
		}
		return farm;
	}

	public DesignPage schematics() {
		if (schematics == null) {
			schematics = new SchematicsView(ui, this);
		}
		return schematics;
	}

	public DesignPage settings() {
		if (settings == null) {
			settings = new SettingsView(ui, this);
		}
		return settings;
	}
}
