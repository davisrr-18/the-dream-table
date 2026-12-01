package com.davisr.thedreamtable.screen;

import com.davisr.thedreamtable.client.DreamTableHologram;
import com.davisr.thedreamtable.client.DreamTableKeys;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.client.map.MapMode;
import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.screen.design.DesignPage;
import com.davisr.thedreamtable.screen.design.DesignPages;
import com.davisr.thedreamtable.screen.page.FarmsPage;
import com.davisr.thedreamtable.screen.page.HomePage;
import com.davisr.thedreamtable.screen.page.QueuePage;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.MenuArt;
import com.davisr.thedreamtable.screen.ui.MenuFrame;
import com.davisr.thedreamtable.screen.ui.layout.MenuLayout;
import net.minecraft.client.MinecraftClient;
import java.util.Arrays;
import com.davisr.thedreamtable.registry.ModBlocks;
import com.davisr.thedreamtable.screen.page.MaterialsPage;
import com.davisr.thedreamtable.screen.page.CategoryPage;
import com.davisr.thedreamtable.screen.page.FarmInfoPage;
import com.davisr.thedreamtable.screen.page.FarmPage;
import com.davisr.thedreamtable.screen.page.FeedbackSection;
import com.davisr.thedreamtable.screen.page.LoadedFarmsPage;
import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.client.BuildProgressLine;
import com.davisr.thedreamtable.client.TableNotices;
import com.davisr.thedreamtable.screen.page.OptionsPage;
import com.davisr.thedreamtable.screen.page.SpeedPage;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.ProjectState;
import com.davisr.thedreamtable.screen.page.RequirementsPage;
import com.davisr.thedreamtable.screen.page.SchemesHelpPage;
import com.davisr.thedreamtable.screen.page.SchemesPage;
import com.davisr.thedreamtable.screen.page.ScreenActions;
import com.davisr.thedreamtable.screen.page.SelectionPage;
import com.davisr.thedreamtable.screen.page.SwapPage;
import com.davisr.thedreamtable.screen.page.TablePage;
import com.davisr.thedreamtable.screen.page.WorkPage;
import com.davisr.thedreamtable.screen.page.PageRoutes;
import com.davisr.thedreamtable.screen.page.PrimaryTab;
import com.davisr.thedreamtable.screen.ui.ControlGroup;
import com.davisr.thedreamtable.screen.ui.ControlId;
import com.davisr.thedreamtable.screen.ui.Adjustment;
import com.davisr.thedreamtable.screen.ui.ControlRegistry;
import com.davisr.thedreamtable.screen.ui.ControlSpec;
import com.davisr.thedreamtable.screen.ui.FeedbackForm;
import com.davisr.thedreamtable.screen.ui.Painter;
import com.davisr.thedreamtable.screen.ui.ScreenFont;
import com.davisr.thedreamtable.screen.ui.SearchBox;
import com.davisr.thedreamtable.screen.ui.Tooltips;
import com.davisr.thedreamtable.screen.ui.UiControl;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import com.davisr.thedreamtable.screen.ui.layout.LayoutMode;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.EditBoxWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

public class DreamTableScreen extends HandledScreen<DreamTableScreenHandler> implements ScreenActions {
	private final Viewport view = new Viewport();
	private final ControlRegistry controls = new ControlRegistry();
	private final Map<PrimaryTab, UiControl> tabControls = new EnumMap<>(PrimaryTab.class);
	private final Map<ControlId, UiControl> pageControls = new LinkedHashMap<>();
	private List<ControlSpec> chromeControls = List.of();
	private int controlsPage = -1;
	private ControlId pendingFocusRestore;
	/** The focus ring shows only after keyboard navigation, like vanilla, and hides on a mouse click. */
	private boolean keyboardFocus;
	private static final ControlId SEARCH_CONTROL = new ControlId("toolbar.search");
	private Painter painter;
	private ScreenGeometry geometry;
	private SearchBox search;
	private String searchText = "";
	private FeedbackForm feedback;
	/** The feedback box this screen has registered as a child; FeedbackForm may replace it when its width changes. */
	private EditBoxWidget feedbackChild;
	private TablePage selection;
	private TablePage home;
	private DesignPages designs;
	private TablePage farmsHub;
	private TablePage queue;
	/** The side menu window's "?" and gear buttons. */
	private UiControl help;
	private UiControl gear;
	private TablePage work;
	private TablePage requirements;
	private TablePage schemes;
	private TablePage options;
	private TablePage speed;
	private TablePage category;
	private TablePage loaded;
	private TablePage farm;
	private TablePage materials;
	private TablePage swap;
	private TablePage farmInfo;
	private TablePage schemesHelp;
	private PageContext ui;

	public DreamTableScreen(DreamTableScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = PANEL_WIDTH;
		this.backgroundHeight = HEADER + Viewport.DESIGN_VIEW;
		this.playerInventoryTitleY = 10_000;
		// Once per opening: init() also runs on every resize, which must not throw the farm data away.
		LoadedFarmsView.invalidate();
	}

	@Override
	protected void init() {
		pendingFocusRestore = controls.focusedId().orElse(null);
		boolean typing = feedback != null && feedback.focused();
		super.init();
		tabControls.clear();
		pageControls.clear();
		ScreenFont.trim();
		painter = new Painter(this.textRenderer);
		search = new SearchBox(this.textRenderer, searchText, () -> {
			searchText = search.text();
			view.resetScroll();
		});
		addSelectableChild(search.widget());
		if (feedback == null) {
			feedback = new FeedbackForm(this.textRenderer, Text.translatable("gui.the_dream_table.feedback.placeholder"));
		}
		feedbackChild = addSelectableChild(feedback.widget());
		for (PrimaryTab tab : PrimaryTab.values()) {
			ControlSpec placeholder = tabSpec(tab, new UiRect(0, 0, 1, 1));
			UiControl control = new UiControl(placeholder, () -> openTab(tab));
			tabControls.put(tab, control);
			addDrawableChild(control);
		}
		help = new UiControl(headerSpec("help", new UiRect(0, 0, 1, 1), false, 0), this::openHelp);
		gear = new UiControl(headerSpec("gear", new UiRect(0, 0, 1, 1), true, 1), () -> openTab(PrimaryTab.SETTINGS));
		addDrawableChild(help);
		addDrawableChild(gear);
		ui = new PageContext(this.handler, view, painter, this);
		selection = new SelectionPage(ui);
		home = new HomePage(ui, this::leave);
		designs = new DesignPages(ui, search, feedback);
		farmsHub = new FarmsPage(ui);
		queue = new QueuePage(ui);
		work = new WorkPage(ui);
		requirements = new RequirementsPage(ui);
		schemes = new SchemesPage(ui);
		options = new OptionsPage(ui, feedback);
		speed = new SpeedPage(ui);
		category = new CategoryPage(ui);
		loaded = new LoadedFarmsPage(ui, search);
		farm = new FarmPage(ui);
		materials = new MaterialsPage(ui);
		swap = new SwapPage(ui, search);
		farmInfo = new FarmInfoPage(ui);
		schemesHelp = new SchemesHelpPage(ui);
		if (typing) {
			setFocused(feedback.widget());
		}
		layout();
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		handler.followServerFarm();
		layout();
		updateHologram();
		super.render(context, mouseX, mouseY, delta);
		view.release(context);
		drawMouseoverTooltip(context, mouseX, mouseY);
		boolean tabTip = false;
		if (geometry.mode() == LayoutMode.COMPACT) {
			for (PrimaryTab tab : topTabs()) {
				UiControl control = tabControls.get(tab);
				if (control.isMouseOver(mouseX, mouseY)) {
					Tooltips.draw(context, this.textRenderer, tabLabel(tab), mouseX, mouseY);
					tabTip = true;
					break;
				}
			}
		}
		if (!tabTip) {
			drawHoveredItem(context, mouseX, mouseY);
		}
		// Last, so a message is never hidden behind the panel or a tooltip.
		TableNotices.draw(context, this.textRenderer, false);
	}

	/** The name (and a note such as the count) of an item icon the page marked as hovered, in vanilla's item style. */
	private void drawHoveredItem(DrawContext context, int mouseX, int mouseY) {
		ItemStack hovered = ui.hoveredItem();
		if (hovered.isEmpty() || this.client == null) {
			return;
		}
		List<Text> lines = new ArrayList<>(Screen.getTooltipFromItem(this.client, hovered));
		Text note = ui.hoveredNote();
		if (!note.getString().isEmpty()) {
			lines.add(note);
		}
		Tooltips.draw(context, this.textRenderer, lines, mouseX, mouseY);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		TablePage page = page();
		ItemStack logo = new ItemStack(ModBlocks.DREAM_TABLE.get());
		Text title = Text.translatable("gui.the_dream_table.title");
		if (geometry.menu() != null) {
			drawMenu(context, logo, title, page.subtitle(), mouseX, mouseY);
		} else {
			painter.panel(context, geometry, logo, title, page.subtitle());
			drawTabs(context, mouseX, mouseY);
		}
		view.drawScrollbar(context, mouseX, mouseY);
		UiRect field = searchBounds();
		boolean designed = page instanceof DesignPage;
		if (!designed) {
			search.draw(context, painter, field.x(), field.y(), field.width());
		}
		ui.beginControls(this.handler.getPage(), page);
		ui.setFocusedControl(keyboardFocus && getFocused() instanceof UiControl focused ? focused.id() : null);
		page.drawChrome(context, mouseX, mouseY);
		// A design page's chrome draws the search box's frame, so the text goes over it.
		if (designed) {
			search.draw(context, painter, field.x(), field.y(), field.width(), false);
		}
		boolean drawable = view.clip(context);
		// Only the Settings page places the feedback box again each frame; on any other page it stays hidden.
		feedback.hide();
		// Without a content area nothing may be drawn, since there is no scissor to keep it off the header and tabs.
		if (drawable) {
			page.draw(context, mouseX, mouseY);
		}
		syncFeedbackChild();
		if (feedback.focused() && !feedback.usable()) {
			leaveField();
		}
		syncPageControls();
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		view.release(context);
	}

	@Override
	protected void drawSlot(DrawContext context, Slot slot) {
		UiRect bounds = new UiRect(this.x + slot.x, this.y + slot.y, 16, 16);
		if (view.fullyVisible(bounds)) {
			super.drawSlot(context, slot);
		}
	}

	@Override
	protected boolean isPointWithinBounds(int x, int y, int width, int height, double pointX, double pointY) {
		return view.fullyVisible(new UiRect(this.x + x, this.y + y, width, height))
				&& super.isPointWithinBounds(x, y, width, height, pointX, pointY);
	}

	@Override
	protected boolean isClickOutsideBounds(double mouseX, double mouseY, int left, int top, int button) {
		return view.outsidePanel(mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		layout();
		keyboardFocus = false;
		if (feedback.focused() && !feedback.widget().isMouseOver(mouseX, mouseY)) {
			leaveField();
		}
		if (button == 0 && view.beginDrag(mouseX, mouseY)) {
			return true;
		}
		if (button == 0 && this.client != null && this.client.interactionManager != null) {
			focusPageControlAt(mouseX, mouseY);
			if (page().click(mouseX, mouseY)) {
				return true;
			}
		}
		boolean handled = super.mouseClicked(mouseX, mouseY, button);
		if (handled && getFocused() instanceof UiControl control) {
			controls.focus(control.id());
		} else if (handled && getFocused() == search.widget()) {
			controls.focus(SEARCH_CONTROL);
		}
		return handled;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		layout();
		if (button == 0 && (view.drag(mouseY) || page().drag(mouseX, mouseY))) {
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		layout();
		if (button == 0) {
			view.endDrag();
			if (page().release(mouseX, mouseY)) {
				return true;
			}
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		layout();
		if (view.scrollBy(verticalAmount)) {
			layout();
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (search.focused() && keyCode != GLFW.GLFW_KEY_ESCAPE && keyCode != GLFW.GLFW_KEY_TAB) {
			search.widget().keyPressed(keyCode, scanCode, modifiers);
			return true;
		}
		// The text box takes every key while it has focus, so R and M type letters; only Escape (leave the box) and Tab (move on) pass.
		if (feedback.focused()) {
			if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
				leaveField();
				keyboardFocus = true;
				return true;
			}
			if (keyCode != GLFW.GLFW_KEY_TAB) {
				feedback.widget().keyPressed(keyCode, scanCode, modifiers);
				return true;
			}
		}
		if (DreamTableKeys.ROTATE.matchesKey(keyCode, scanCode)) {
			DreamTableHologram.rotate();
			return true;
		}
		if (DreamTableKeys.MIRROR.matchesKey(keyCode, scanCode)) {
			DreamTableHologram.mirror();
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_TAB) {
			keyboardFocus = true;
			controls.moveTab((modifiers & GLFW.GLFW_MOD_SHIFT) != 0).ifPresent(this::focusControl);
			revealFocused();
			return true;
		}
		Adjustment adjustment = adjustmentFor(keyCode);
		if (adjustment != null && getFocused() instanceof UiControl slider && page().adjust(slider.id(), adjustment)) {
			keyboardFocus = true;
			Text spoken = page().adjusted(slider.id());
			if (this.client != null && !spoken.getString().isEmpty()) {
				this.client.getNarratorManager().narrate(spoken);
			}
			return true;
		}
		if (getFocused() instanceof UiControl) {
			if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT
					|| keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN) {
				keyboardFocus = true;
			}
			// In the side menu Up and Down walk the entries, as Left and Right do.
			if ((keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN) && geometry.mode() == LayoutMode.MENU
					&& controls.focusedSpec().map(ControlSpec::group).orElse(null) == ControlGroup.PRIMARY_TABS) {
				controls.moveHorizontal(keyCode == GLFW.GLFW_KEY_DOWN ? 1 : -1).ifPresent(this::focusControl);
				return true;
			}
			if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT) {
				controls.moveHorizontal(keyCode == GLFW.GLFW_KEY_RIGHT ? 1 : -1).ifPresent(this::focusControl);
				return true;
			}
			if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN) {
				controls.moveVertical(keyCode == GLFW.GLFW_KEY_DOWN ? 1 : -1).ifPresent(this::focusControl);
				revealFocused();
				return true;
			}
		}
		if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
			return goBackOrClose();
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	/** The slider change a key means, or null when it is not one: Left and Right step, Home and End jump to the ends. */
	static Adjustment adjustmentFor(int keyCode) {
		return switch (keyCode) {
			case GLFW.GLFW_KEY_LEFT -> Adjustment.DECREASE;
			case GLFW.GLFW_KEY_RIGHT -> Adjustment.INCREASE;
			case GLFW.GLFW_KEY_HOME -> Adjustment.MINIMUM;
			case GLFW.GLFW_KEY_END -> Adjustment.MAXIMUM;
			default -> null;
		};
	}

	@Override
	public void press(int buttonId) {
		this.client.interactionManager.clickButton(this.handler.syncId, buttonId);
		click();
	}

	@Override
	public void click() {
		if (this.client != null) {
			this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		}
	}

	@Override
	public void message(Text text) {
		if (this.client != null && this.client.player != null) {
			TableNotices.problem(text);
		}
	}

	@Override
	public void hint(Text text) {
		if (this.client != null && this.client.player != null) {
			TableNotices.info(text);
		}
	}

	@Override
	public void removed() {
		MenuArt.forget();
		super.removed();
	}

	@Override
	public void close() {
		page().flush();
		if (this.client != null) {
			this.client.setScreen(null);
		}
	}

	@Override
	public boolean creative() {
		return this.client != null && this.client.player != null && this.client.player.isCreative();
	}

	/** In the side menu window every page but home is drawn like the previews; elsewhere the pages keep their own look. */
	private TablePage page() {
		TablePage page = plainPage();
		if (geometry == null || geometry.menu() == null || page == home) {
			return page;
		}
		int current = this.handler.getPage();
		if (CategoryPage.isCategoryPage(current)) {
			return designs.farms();
		}
		return switch (current) {
			case DreamTableScreenHandler.PAGE_FARMS_HUB -> designs.farms();
			case DreamTableScreenHandler.PAGE_WORK -> designs.work();
			case DreamTableScreenHandler.PAGE_FARM_INFO, DreamTableScreenHandler.PAGE_MY_FARM_INFO, DreamTableScreenHandler.PAGE_SCHEMES_HELP -> designs.help();
			case DreamTableScreenHandler.PAGE_QUEUE -> designs.queue();
			case DreamTableScreenHandler.PAGE_REQUIREMENTS -> designs.requirements();
			case DreamTableScreenHandler.PAGE_MATERIALS -> designs.materials();
			case DreamTableScreenHandler.PAGE_SWAP -> designs.replace();
			case DreamTableScreenHandler.PAGE_SPEED -> designs.speed();
			case DreamTableScreenHandler.PAGE_LOADED -> designs.builds();
			case DreamTableScreenHandler.PAGE_FARM -> designs.farm();
			case DreamTableScreenHandler.PAGE_SCHEMES -> designs.schematics();
			case DreamTableScreenHandler.PAGE_OPTIONS -> designs.settings();
			default -> page;
		};
	}

	private TablePage plainPage() {
		if (CategoryPage.isCategoryPage(this.handler.getPage())) {
			return category;
		}
		return switch (this.handler.getPage()) {
			case DreamTableScreenHandler.PAGE_SELECT -> geometry != null && geometry.menu() != null ? home : selection;
			case DreamTableScreenHandler.PAGE_FARMS_HUB -> farmsHub;
			case DreamTableScreenHandler.PAGE_QUEUE -> queue;
			case DreamTableScreenHandler.PAGE_WORK -> work;
			case DreamTableScreenHandler.PAGE_REQUIREMENTS -> requirements;
			case DreamTableScreenHandler.PAGE_SCHEMES -> schemes;
			case DreamTableScreenHandler.PAGE_OPTIONS -> options;
			case DreamTableScreenHandler.PAGE_SPEED -> speed;
			case DreamTableScreenHandler.PAGE_LOADED -> loaded;
			case DreamTableScreenHandler.PAGE_FARM -> farm;
			case DreamTableScreenHandler.PAGE_MATERIALS -> materials;
			case DreamTableScreenHandler.PAGE_SWAP -> swap;
			case DreamTableScreenHandler.PAGE_FARM_INFO, DreamTableScreenHandler.PAGE_MY_FARM_INFO -> farmInfo;
			case DreamTableScreenHandler.PAGE_SCHEMES_HELP -> schemesHelp;
			default -> selection;
		};
	}

	private void layout() {
		int current = this.handler.getPage();
		// The side menu window's pages are chosen by its geometry, so it is measured first.
		geometry = ScreenGeometry.calculate(this.width, this.height, 0, false);
		boolean designed = page() instanceof DesignPage;
		boolean searches = designed ? ((DesignPage) page()).search() != null
				: current == DreamTableScreenHandler.PAGE_SWAP || current == DreamTableScreenHandler.PAGE_LOADED;
		search.setHint(Text.translatable("gui.the_dream_table.search"));
		if (search.sync(current, searches, (from, to) -> false)
				&& pendingFocusRestore == null) {
			setFocused(search.widget());
		} else if (!search.visible() && getFocused() == search.widget()) {
			setFocused(null);
		}
		int toolbarHeight = search.visible() && !designed ? SEARCH_SPACE : 0;
		geometry = ScreenGeometry.calculate(this.width, this.height, toolbarHeight, current == DreamTableScreenHandler.PAGE_REQUIREMENTS);
		if (geometry.menu() != null && current == DreamTableScreenHandler.PAGE_SELECT) {
			geometry = geometry.home();
		} else if (designed) {
			geometry = geometry.designPage();
		}
		view.layout(geometry, current, () -> page().contentHeight());
		this.backgroundWidth = geometry.panel().width();
		this.backgroundHeight = geometry.panel().height();
		this.x = view.slotOriginX();
		this.y = view.slotOriginY();
		// The side menu window's Requirements page places the slots itself.
		if (current == DreamTableScreenHandler.PAGE_REQUIREMENTS && !designed) {
			handler.alignSlots(view.columnCount());
		}
		layoutTabs();
	}

	private void layoutTabs() {
		List<ControlSpec> specs = new ArrayList<>();
		UiRect area = geometry.tabs();
		MenuLayout menu = geometry.menu();
		if (menu != null) {
			for (PrimaryTab tab : PrimaryTab.values()) {
				addTab(specs, tab, menu.rect(MenuFrame.ENTRY_X, MenuFrame.entryY(tab.ordinal()), MenuFrame.ENTRY_WIDTH, MenuFrame.ENTRY_HEIGHT - 1));
			}
			boolean helps = !this.handler.getSelectedFarm().isEmpty() && FarmInfo.hasInfo(this.handler.getSelectedFarm());
			addHeader(specs, help, headerSpec("help", headerBounds(menu, MenuFrame.HELP_X), helps, 0), this::openHelp);
			addHeader(specs, gear, headerSpec("gear", headerBounds(menu, MenuFrame.GEAR_X), true, 1), () -> openTab(PrimaryTab.SETTINGS));
		} else {
			// Compact tabs show only their icon, so they stay equal.
			List<PrimaryTab> shown = topTabs();
			int[] needed = new int[shown.size()];
			if (geometry.mode() == LayoutMode.WIDE) {
				for (int index = 0; index < needed.length; index++) {
					needed[index] = painter.width(tabLabel(shown.get(index))) + Painter.TAB_CHROME;
				}
			}
			int[] widths = ScreenGeometry.tabWidths(area.width() - 8, needed);
			int x = area.x() + 4;
			for (int index = 0; index < needed.length; index++) {
				addTab(specs, shown.get(index), new UiRect(x + 1, area.y() + 1, widths[index] - 2, area.height() - 4));
				x += widths[index];
			}
		}
		// A control the layout does not show takes no clicks.
		for (PrimaryTab tab : PrimaryTab.values()) {
			show(tabControls.get(tab), menu != null || tab.onTop());
		}
		show(help, menu != null);
		show(gear, menu != null);
		if (search.visible()) {
			UiRect bounds = searchBounds();
			specs.add(new ControlSpec(SEARCH_CONTROL, ControlGroup.CONTENT, bounds,
					Text.translatable("gui.the_dream_table.search"), Text.empty(), true, false, Text.empty(), -1, 0));
		}
		chromeControls = List.copyOf(specs);
	}

	private void addTab(List<ControlSpec> specs, PrimaryTab tab, UiRect bounds) {
		ControlSpec spec = tabSpec(tab, bounds);
		tabControls.get(tab).update(spec, () -> openTab(tab));
		specs.add(spec);
	}

	private static void show(UiControl control, boolean shown) {
		control.visible = shown;
		control.setMouseInteractive(shown);
	}

	/** Where the search box goes: in the page's own field on the side menu window's pages, otherwise in the toolbar. */
	private UiRect searchBounds() {
		if (geometry.menu() != null && page() instanceof DesignPage designed && designed.search() != null) {
			UiRect field = designed.search();
			UiRect onScreen = geometry.menu().rect(field.x(), field.y(), field.width(), field.height());
			return new UiRect(onScreen.x(), onScreen.y() + (onScreen.height() - 18) / 2, onScreen.width(), 18);
		}
		return new UiRect(searchX(), geometry.toolbar().y() + 4, searchWidth(), 18);
	}

	@Override
	public void capture() {
		openTab(PrimaryTab.CAPTURE);
	}

	@Override
	public void back() {
		goBackOrClose();
	}

	private int searchX() {
		return view.collectionX();
	}

	private int searchWidth() {
		return view.collectionWidth();
	}

	private ControlSpec tabSpec(PrimaryTab tab, UiRect bounds) {
		boolean selected = geometry != null && PageRoutes.tabFor(this.handler.getPage()) == tab;
		// The side menu is one column, so its entries are rows.
		boolean menu = geometry != null && geometry.mode() == LayoutMode.MENU;
		return new ControlSpec(new ControlId("tab." + tab.name().toLowerCase(Locale.ROOT)), ControlGroup.PRIMARY_TABS, bounds,
				tabLabel(tab), Text.empty(),
				true, selected, Text.empty(), menu ? tab.ordinal() : 0, menu ? 0 : tab.ordinal());
	}

	private void drawTabs(DrawContext context, int mouseX, int mouseY) {
		List<PrimaryTab> shown = topTabs();
		for (int index = 0; index < shown.size(); index++) {
			PrimaryTab tab = shown.get(index);
			UiControl control = tabControls.get(tab);
			ControlSpec spec = chromeControls.get(index);
			painter.tab(context, tabIcon(tab), tabLabel(tab), spec.bounds(), control.isMouseOver(mouseX, mouseY) || control.isFocused(),
					spec.selected(), geometry.mode() == LayoutMode.COMPACT);
			if (keyboardFocus && control.isFocused()) {
				painter.focusRing(context, spec.bounds().x(), spec.bounds().y(), spec.bounds().width(), spec.bounds().height());
			}
		}
	}

	private void drawMenu(DrawContext context, ItemStack logo, Text title, Text subtitle, int mouseX, int mouseY) {
		MenuLayout menu = geometry.menu();
		boolean helps = chromeControls.stream().anyMatch(spec -> spec.id().equals(help.id()) && spec.enabled());
		try (Canvas canvas = new Canvas(context, menu)) {
			MenuFrame.draw(canvas, logo, title, subtitle, Text.literal(Platform.modInfo().version()), helps, Text.literal("?"));
			for (PrimaryTab tab : PrimaryTab.values()) {
				UiControl control = tabControls.get(tab);
				MenuFrame.entry(canvas, tab.ordinal(), menuIcon(tab), tabLabel(tab), control.isMouseOver(mouseX, mouseY) || control.isFocused(),
						PageRoutes.tabFor(this.handler.getPage()) == tab);
			}
		}
		if (keyboardFocus && getFocused() instanceof UiControl focused) {
			for (ControlSpec spec : chromeControls) {
				if (spec.id().equals(focused.id())) {
					painter.focusRing(context, spec.bounds().x(), spec.bounds().y(), spec.bounds().width(), spec.bounds().height());
				}
			}
		}
	}

	private static String menuIcon(PrimaryTab tab) {
		return switch (tab) {
			case BUILD -> "home";
			case FARMS -> "builds";
			case SCHEMATICS -> "schem";
			case CAPTURE -> "area";
			case QUEUE -> "queue";
			case SETTINGS -> "gear";
		};
	}

	private static List<PrimaryTab> topTabs() {
		return Arrays.stream(PrimaryTab.values()).filter(PrimaryTab::onTop).toList();
	}

	private static UiRect headerBounds(MenuLayout menu, int x) {
		return menu.rect(x, MenuFrame.HEADER_BUTTON_Y, MenuFrame.HEADER_BUTTON, MenuFrame.HEADER_BUTTON);
	}

	private static ControlSpec headerSpec(String name, UiRect bounds, boolean enabled, int order) {
		return new ControlSpec(new ControlId("header." + name), ControlGroup.PRIMARY_TABS, bounds,
				Text.translatable(name.equals("help") ? "gui.the_dream_table.info_button" : "gui.the_dream_table.tab.settings"), Text.empty(),
				enabled, false, Text.empty(), PrimaryTab.values().length + order, 0);
	}

	private void addHeader(List<ControlSpec> specs, UiControl control, ControlSpec spec, Runnable action) {
		control.update(spec, action);
		specs.add(spec);
	}

	private void openHelp() {
		handler.preview(handler.getSelectedFarm(), DreamTableScreenHandler.PAGE_FARM_INFO);
		press(DreamTableScreenHandler.BUTTON_FARM_INFO);
	}

	/** Closes the menu the way the game does, telling the server. */
	private void leave() {
		page().flush();
		if (this.client != null && this.client.player != null) {
			this.client.player.closeHandledScreen();
		}
	}

	private void openTab(PrimaryTab tab) {
		if (tab == PrimaryTab.CAPTURE) {
			MinecraftClient game = this.client;
			leave();
			if (game != null) {
				MapMode.openCapture(game);
			}
			return;
		}
		int page = PageRoutes.rootFor(tab);
		int button = switch (tab) {
			case BUILD -> DreamTableScreenHandler.BUTTON_TAB_BUILD;
			case FARMS -> DreamTableScreenHandler.BUTTON_TAB_FARMS;
			case SCHEMATICS -> DreamTableScreenHandler.BUTTON_TAB_SCHEMATICS;
			case SETTINGS -> DreamTableScreenHandler.BUTTON_TAB_SETTINGS;
			case QUEUE -> DreamTableScreenHandler.BUTTON_TAB_QUEUE;
			case CAPTURE -> throw new IllegalStateException("Capture opens no page");
		};
		handler.preview(handler.getSelectedFarm(), page);
		press(button);
	}

	private boolean goBackOrClose() {
		page().flush();
		int page = handler.getPage();
		int parent = PageRoutes.parentOf(page, geometry.menu() != null);
		if (parent == PageRoutes.NO_PARENT) {
			close();
			return true;
		}
		int button = CategoryPage.isCategoryPage(page) ? CategoryPage.backButton(parent) : switch (page) {
			case DreamTableScreenHandler.PAGE_FARMS_HUB, DreamTableScreenHandler.PAGE_QUEUE -> DreamTableScreenHandler.BUTTON_MENU;
			case DreamTableScreenHandler.PAGE_WORK -> DreamTableScreenHandler.BUTTON_MENU;
			case DreamTableScreenHandler.PAGE_REQUIREMENTS -> DreamTableScreenHandler.BUTTON_BACK;
			case DreamTableScreenHandler.PAGE_MATERIALS -> DreamTableScreenHandler.BUTTON_MATERIALS_BACK;
			case DreamTableScreenHandler.PAGE_SWAP -> DreamTableScreenHandler.BUTTON_SWAP_BACK;
			case DreamTableScreenHandler.PAGE_FARM_INFO -> DreamTableScreenHandler.BUTTON_FARM_INFO_BACK;
			case DreamTableScreenHandler.PAGE_SCHEMES_HELP -> DreamTableScreenHandler.BUTTON_SCHEMES_HELP_BACK;
			case DreamTableScreenHandler.PAGE_SPEED -> DreamTableScreenHandler.BUTTON_SPEED_BACK;
			case DreamTableScreenHandler.PAGE_FARM -> DreamTableScreenHandler.BUTTON_FARM_BACK;
			case DreamTableScreenHandler.PAGE_MY_FARM_INFO -> DreamTableScreenHandler.BUTTON_FARM_OPEN;
			default -> throw new IllegalStateException("No back button for page " + page);
		};
		handler.preview(handler.getSelectedFarm(), parent);
		press(button);
		return true;
	}

	private void focusControl(ControlId id) {
		if (SEARCH_CONTROL.equals(id)) {
			setFocused(search.widget());
			return;
		}
		if (FeedbackSection.FIELD.equals(id)) {
			setFocused(feedback.widget());
			return;
		}
		List<UiControl> chrome = new ArrayList<>(tabControls.values());
		chrome.add(help);
		chrome.add(gear);
		for (UiControl control : chrome) {
			if (control.id().equals(id)) {
				setFocused(control);
				break;
			}
		}
		UiControl control = pageControls.get(id);
		if (control != null) {
			setFocused(control);
		}
	}

	/** Re-registers the feedback box when FeedbackForm replaced it during the page draw, and keeps the keyboard focus on it. */
	private void syncFeedbackChild() {
		EditBoxWidget current = feedback.widget();
		if (current == feedbackChild) {
			return;
		}
		boolean focused = getFocused() == feedbackChild;
		remove(feedbackChild);
		addSelectableChild(current);
		feedbackChild = current;
		if (focused) {
			setFocused(current);
		}
	}

	/** Takes the keyboard focus off the feedback text box and gives it to the feedback switch, which then shows the focus ring. */
	private void leaveField() {
		setFocused(null);
		controls.focus(FeedbackSection.CARD);
	}

	private void focusPageControlAt(double mouseX, double mouseY) {
		if (!view.inContent(mouseX, mouseY)) {
			return;
		}
		for (ControlSpec spec : ui.controls()) {
			if (view.visible(spec.bounds()) && spec.bounds().contains(mouseX, mouseY)) {
				controls.focus(spec.id());
				focusControl(spec.id());
				return;
			}
		}
	}

	private void syncPageControls() {
		List<ControlSpec> pageSpecs = ui.controls();
		Map<ControlId, ControlSpec> desired = new LinkedHashMap<>();
		for (ControlSpec spec : pageSpecs) {
			desired.put(spec.id(), spec);
		}
		for (ControlId id : List.copyOf(pageControls.keySet())) {
			if (!desired.containsKey(id)) {
				UiControl removed = pageControls.remove(id);
				remove(removed);
			}
		}
		for (ControlSpec spec : pageSpecs) {
			UiControl control = pageControls.get(spec.id());
			if (control == null) {
				control = new UiControl(spec, ui.action(spec.id()));
				pageControls.put(spec.id(), control);
				addDrawableChild(control);
			} else {
				control.update(spec, ui.action(spec.id()));
			}
			control.setMouseInteractive(view.visible(spec.bounds()));
		}

		List<ControlSpec> all = new ArrayList<>(chromeControls);
		all.addAll(pageSpecs);
		int page = handler.getPage();
		boolean changed = controlsPage != page;
		controls.reconcile(all);
		controlsPage = page;
		if (changed) {
			ControlSpec first = search.visible()
					? chromeControls.stream().filter(spec -> spec.id().equals(SEARCH_CONTROL)).findFirst().orElseThrow()
					: pageSpecs.stream().filter(ControlSpec::enabled).findFirst().orElseGet(() -> chromeControls.getFirst());
			controls.focus(first.id());
			focusControl(first.id());
			revealFocused();
		} else if (getFocused() == null) {
			controls.focusedId().ifPresent(this::focusControl);
		}
		pendingFocusRestore = null;
	}

	private void revealFocused() {
		if (controls.focusedSpec().map(ControlSpec::group).orElse(ControlGroup.PRIMARY_TABS) != ControlGroup.CONTENT
				|| controls.focusedId().filter(SEARCH_CONTROL::equals).isPresent()) {
			controls.takeRevealRequest();
			return;
		}
		controls.takeRevealRequest().ifPresent(bounds -> {
			if (view.reveal(bounds)) {
				this.y = view.slotOriginY();
			}
		});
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
			case SETTINGS, CAPTURE, QUEUE -> Items.AIR;
		});
	}

	private void updateHologram() {
		if (this.handler.getSelectedFarm().isEmpty()) {
			DreamTableHologram.clear();
			return;
		}
		DreamTableHologram.show(this.handler.getTablePos(), this.handler.getSelectedFarm(), this.handler.getBuildIndex(), this.handler.getPhase() == ProjectState.BLOCKED);
		BuildProgressLine.noteRate(this.handler.getTablePos(), this.handler.getBlocksPerSecond());
	}
}
