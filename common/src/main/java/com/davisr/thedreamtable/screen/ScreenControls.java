package com.davisr.thedreamtable.screen;

import com.davisr.thedreamtable.screen.page.FeedbackSection;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.PageRoutes;
import com.davisr.thedreamtable.screen.page.PrimaryTab;
import com.davisr.thedreamtable.screen.page.ScreenActions;
import com.davisr.thedreamtable.screen.ui.ControlGroup;
import com.davisr.thedreamtable.screen.ui.ControlId;
import com.davisr.thedreamtable.screen.ui.ControlRegistry;
import com.davisr.thedreamtable.screen.ui.ControlSpec;
import com.davisr.thedreamtable.screen.ui.FeedbackForm;
import com.davisr.thedreamtable.screen.ui.Painter;
import com.davisr.thedreamtable.screen.ui.SearchBox;
import com.davisr.thedreamtable.screen.ui.Tooltips;
import com.davisr.thedreamtable.screen.ui.UiControl;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.LayoutMode;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The keyboard-focusable controls of the table screen: the four tabs, the search box and whatever the current page
 * registers. It keeps their vanilla widgets in step with the page's {@link ControlSpec}s and moves focus between them;
 * the screen only forwards keys and clicks.
 */
final class ScreenControls {
	/** What the screen gives its controls: a place to add them to and its keyboard focus. */
	interface Host {
		void addControl(UiControl control);

		void removeControl(UiControl control);

		void setFocused(Element element);

		Element getFocused();

		/** The content scrolled to show the focused control, so the slot origin moved. */
		void scrolled();
	}

	private static final ControlId SEARCH = new ControlId("toolbar.search");

	private final ControlRegistry registry = new ControlRegistry();
	private final Map<PrimaryTab, UiControl> tabs = new EnumMap<>(PrimaryTab.class);
	private final Map<ControlId, UiControl> pageControls = new LinkedHashMap<>();
	private final DreamTableScreenHandler handler;
	private final Viewport view;
	private final ScreenActions actions;
	private final Host host;
	private List<ControlSpec> chrome = List.of();
	private int controlsPage = -1;
	private ControlId pendingFocusRestore;
	private ScreenGeometry geometry;
	private SearchBox search;
	private FeedbackForm feedback;
	/** The focus ring shows only after keyboard navigation, like vanilla, and hides on a mouse click. */
	boolean keyboardFocus;

	ScreenControls(DreamTableScreenHandler handler, Viewport view, ScreenActions actions, Host host) {
		this.handler = handler;
		this.view = view;
		this.actions = actions;
		this.host = host;
	}

	/** First thing in the screen's init, which rebuilds the widgets: the focused control to give focus back to afterwards. */
	void rememberFocus() {
		pendingFocusRestore = registry.focusedId().orElse(null);
	}

	/** True from {@link #rememberFocus} until the page controls have been synced once. */
	boolean restoringFocus() {
		return pendingFocusRestore != null;
	}

	/** Makes the tab controls again, after the screen cleared its widgets and made the search box and feedback form. */
	void begin(SearchBox search, FeedbackForm feedback) {
		this.search = search;
		this.feedback = feedback;
		tabs.clear();
		pageControls.clear();
		for (PrimaryTab tab : PrimaryTab.values()) {
			UiControl control = new UiControl(tabSpec(tab, new UiRect(0, 0, 1, 1)), () -> openTab(tab));
			tabs.put(tab, control);
			host.addControl(control);
		}
	}

	void layoutTabs(ScreenGeometry geometry, TextRenderer text) {
		this.geometry = geometry;
		List<ControlSpec> specs = new ArrayList<>();
		// Compact tabs show only their icon, so they stay equal.
		int[] needed = new int[PrimaryTab.values().length];
		if (geometry.mode() == LayoutMode.WIDE) {
			for (PrimaryTab tab : PrimaryTab.values()) {
				needed[tab.ordinal()] = text.getWidth(tabLabel(tab)) + Painter.TAB_CHROME;
			}
		}
		int[] widths = ScreenGeometry.tabWidths(geometry.tabs().width(), needed);
		int x = geometry.tabs().x();
		for (PrimaryTab tab : PrimaryTab.values()) {
			int tabWidth = widths[tab.ordinal()];
			UiRect bounds = new UiRect(x, geometry.tabs().y(), tabWidth, geometry.tabs().height());
			ControlSpec spec = tabSpec(tab, bounds);
			tabs.get(tab).update(spec, () -> openTab(tab));
			specs.add(spec);
			x += tabWidth;
		}
		if (search.visible()) {
			UiRect bounds = new UiRect(view.collectionX(), geometry.toolbar().y() + 4, view.collectionWidth(), 18);
			specs.add(new ControlSpec(SEARCH, ControlGroup.CONTENT, bounds,
					Text.translatable("gui.the_dream_table.search"), Text.empty(), true, false, Text.empty(), -1, 0));
		}
		chrome = List.copyOf(specs);
	}

	void drawTabs(DrawContext context, Painter painter, int mouseX, int mouseY) {
		for (PrimaryTab tab : PrimaryTab.values()) {
			UiControl control = tabs.get(tab);
			ControlSpec spec = chrome.get(tab.ordinal());
			painter.tab(context, tabIcon(tab), tabLabel(tab), spec.bounds(), control.isMouseOver(mouseX, mouseY) || control.isFocused(),
					spec.selected(), geometry.mode() == LayoutMode.COMPACT);
			if (keyboardFocus && control.isFocused()) {
				painter.focusRing(context, spec.bounds().x(), spec.bounds().y(), spec.bounds().width(), spec.bounds().height());
			}
		}
	}

	/** Compact tabs show only an icon, so hovering one names it; true when a tooltip was drawn. */
	boolean drawTabTooltip(DrawContext context, TextRenderer text, int mouseX, int mouseY) {
		if (geometry.mode() != LayoutMode.COMPACT) {
			return false;
		}
		for (PrimaryTab tab : PrimaryTab.values()) {
			if (tabs.get(tab).isMouseOver(mouseX, mouseY)) {
				Tooltips.draw(context, text, tabLabel(tab), mouseX, mouseY);
				return true;
			}
		}
		return false;
	}

	/** Moves focus to the next (or previous) control with Tab, scrolling it into view. */
	void tab(boolean backwards) {
		registry.moveTab(backwards).ifPresent(this::focusControl);
		revealFocused();
	}

	void horizontal(int step) {
		registry.moveHorizontal(step).ifPresent(this::focusControl);
	}

	void vertical(int step) {
		registry.moveVertical(step).ifPresent(this::focusControl);
		revealFocused();
	}

	/** Follows a focus change a click made in the vanilla widgets. */
	void followFocus(Element focused) {
		if (focused instanceof UiControl control) {
			registry.focus(control.id());
		} else if (focused == search.widget()) {
			registry.focus(SEARCH);
		}
	}

	/** Takes the keyboard focus off the feedback text box and gives it to the feedback switch, which then shows the focus ring. */
	void leaveField() {
		host.setFocused(null);
		registry.focus(FeedbackSection.CARD);
	}

	/** A click on a page control gives it the focus before the page handles the click. */
	void focusPageControlAt(PageContext ui, double mouseX, double mouseY) {
		if (!view.inContent(mouseX, mouseY)) {
			return;
		}
		for (ControlSpec spec : ui.controls()) {
			if (view.visible(spec.bounds()) && spec.bounds().contains(mouseX, mouseY)) {
				registry.focus(spec.id());
				focusControl(spec.id());
				return;
			}
		}
	}

	/** Makes the vanilla widgets match the controls the page registered this frame, and moves focus when the page changed. */
	void syncPageControls(PageContext ui) {
		syncPageControls(ui, handler.getPage());
	}

	void syncPageControls(PageContext ui, int page) {
		List<ControlSpec> pageSpecs = ui.controls();
		Map<ControlId, ControlSpec> desired = new LinkedHashMap<>();
		for (ControlSpec spec : pageSpecs) {
			desired.put(spec.id(), spec);
		}
		for (ControlId id : List.copyOf(pageControls.keySet())) {
			if (!desired.containsKey(id)) {
				UiControl removed = pageControls.remove(id);
				if (host.getFocused() == removed) {
					host.setFocused(null);
				}
				host.removeControl(removed);
			}
		}
		for (ControlSpec spec : pageSpecs) {
			UiControl control = pageControls.get(spec.id());
			if (control == null) {
				control = new UiControl(spec, ui.action(spec.id()));
				pageControls.put(spec.id(), control);
				host.addControl(control);
			} else {
				control.update(spec, ui.action(spec.id()));
			}
			//? if <1.21.11 {
			control.setMouseInteractive(view.visible(spec.bounds()));
			//?} else {
			/*// The feedback field's control only gives the keyboard a place; the box under it takes the mouse.
			control.setMouseInteractive(view.visible(spec.bounds()) && !FeedbackSection.FIELD.equals(spec.id()));
			*///?}
		}

		List<ControlSpec> all = new ArrayList<>(chrome);
		all.addAll(pageSpecs);
		boolean changed = controlsPage != page;
		registry.reconcile(all);
		controlsPage = page;
		if (changed) {
			ControlSpec first = search.visible()
					? chrome.stream().filter(spec -> spec.id().equals(SEARCH)).findFirst().orElseThrow()
					: pageSpecs.stream().filter(ControlSpec::enabled).findFirst().orElseGet(() -> chrome.get(0));
			registry.focus(first.id());
			focusControl(first.id());
			revealFocused();
		} else if (host.getFocused() == null) {
			registry.focusedId().ifPresent(this::focusControl);
		}
		pendingFocusRestore = null;
	}

	private void focusControl(ControlId id) {
		if (SEARCH.equals(id)) {
			host.setFocused(search.widget());
			return;
		}
		if (FeedbackSection.FIELD.equals(id)) {
			host.setFocused(feedback.widget());
			return;
		}
		for (UiControl control : tabs.values()) {
			if (control.id().equals(id)) {
				host.setFocused(control);
				break;
			}
		}
		UiControl control = pageControls.get(id);
		if (control != null) {
			host.setFocused(control);
		}
	}

	private void revealFocused() {
		if (registry.focusedSpec().map(ControlSpec::group).orElse(ControlGroup.PRIMARY_TABS) != ControlGroup.CONTENT
				|| registry.focusedId().filter(SEARCH::equals).isPresent()) {
			registry.takeRevealRequest();
			return;
		}
		registry.takeRevealRequest().ifPresent(bounds -> {
			if (view.reveal(bounds)) {
				host.scrolled();
			}
		});
	}

	private ControlSpec tabSpec(PrimaryTab tab, UiRect bounds) {
		boolean selected = geometry != null && PageRoutes.tabFor(handler.getPage()) == tab;
		return new ControlSpec(new ControlId("tab." + tab.name().toLowerCase(Locale.ROOT)), ControlGroup.PRIMARY_TABS, bounds,
				tabLabel(tab), Text.empty(),
				true, selected, Text.empty(), 0, tab.ordinal());
	}

	private void openTab(PrimaryTab tab) {
		int page = PageRoutes.rootFor(tab);
		int button = switch (tab) {
			case BUILD -> DreamTableScreenHandler.BUTTON_TAB_BUILD;
			case FARMS -> DreamTableScreenHandler.BUTTON_TAB_FARMS;
			case SCHEMATICS -> DreamTableScreenHandler.BUTTON_TAB_SCHEMATICS;
			case SETTINGS -> DreamTableScreenHandler.BUTTON_TAB_SETTINGS;
		};
		handler.preview(handler.getSelectedFarm(), page);
		actions.press(button);
	}

	private static Text tabLabel(PrimaryTab tab) {
		return Text.translatable("gui.the_dream_table.tab." + tab.name().toLowerCase(Locale.ROOT));
	}

	private static ItemStack tabIcon(PrimaryTab tab) {
		return new ItemStack(switch (tab) {
			case BUILD -> Items.CRAFTING_TABLE;
			case FARMS -> Items.LODESTONE;
			case SCHEMATICS -> Items.BOOK;
			// An empty stack: the painter draws the gear.
			case SETTINGS -> Items.AIR;
		});
	}
}
