package com.davisr.thedreamtable.screen;

import com.davisr.thedreamtable.client.map.MapMode;
import com.davisr.thedreamtable.client.DreamTableHologram;
import com.davisr.thedreamtable.client.DreamTableKeys;
import com.davisr.thedreamtable.client.CoopView;
import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.client.BuildProgressLine;
import com.davisr.thedreamtable.client.TableNotices;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.ProjectState;
import com.davisr.thedreamtable.screen.page.ScreenActions;
import com.davisr.thedreamtable.screen.page.TablePage;
import com.davisr.thedreamtable.screen.page.PageRoutes;
import com.davisr.thedreamtable.screen.ui.Adjustment;
import com.davisr.thedreamtable.screen.ui.FeedbackForm;
import com.davisr.thedreamtable.screen.ui.Painter;
import com.davisr.thedreamtable.screen.ui.SearchBox;
import com.davisr.thedreamtable.screen.ui.Tooltips;
import com.davisr.thedreamtable.screen.ui.UiControl;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.MinecraftClient;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.gui.Click;
*///?}
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.EditBoxWidget;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.input.KeyInput;
*///?}
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
//? if <1.21 {
//?} else {
import net.minecraft.screen.slot.Slot;
//?}
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.ArrayList;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

public class DreamTableScreen extends HandledScreen<DreamTableScreenHandler> implements ScreenActions, ScreenControls.Host {
	private final Viewport view = new Viewport();
	private final ScreenControls controls = new ScreenControls(this.handler, view, this, this);
	private Painter painter;
	private ScreenGeometry geometry;
	private SearchBox search;
	private String searchText = "";
	private FeedbackForm feedback;
	/** The feedback box this screen has registered as a child; FeedbackForm may replace it when its width changes. */
	private EditBoxWidget feedbackChild;
	private ScreenPages pages;
	private PageContext ui;

	public DreamTableScreen(DreamTableScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		//? if <1.21 {
		/*handler.showOnly(slot -> view.fullyVisible(new UiRect(this.x + slot.x, this.y + slot.y, 16, 16)));
		*///?} else {
		//?}
		this.backgroundWidth = PANEL_WIDTH;
		this.backgroundHeight = HEADER + Viewport.DESIGN_VIEW;
		this.playerInventoryTitleY = 10_000;
		// Once per opening: init() also runs on every resize, which must not throw the farm data away.
		LoadedFarmsView.invalidate();
		CoopView.invalidate();
		// Asked now, not when My Builds opens, so the list is there by the time the tab is clicked. The player's current
		// handler is still the old one while the screen is built, so the table's position comes from this screen's own.
		LoadedFarmsView.prefetch(handler.getTablePos());
		CoopView.ensure(handler.getTablePos());
	}

	@Override
	protected void init() {
		controls.rememberFocus();
		boolean typing = feedback != null && feedback.focused();
		super.init();
		painter = new Painter(this.textRenderer);
		search = new SearchBox(this.textRenderer, searchText, () -> {
			searchText = search.text();
			view.resetScroll();
		});
		addSelectableChild(search.widget());
		if (feedback == null) {
			feedback = new FeedbackForm(this.textRenderer, Text.translatable("gui.the_dream_table.feedback.placeholder"));
		}
		//? if <1.21.11 {
		feedbackChild = addSelectableChild(feedback.widget());
		//?} else {
		/*feedbackChild = feedback.widget();
		addSelectableChild(feedbackChild);
		*///?}
		controls.begin(search, feedback);
		ui = new PageContext(this.handler, view, painter, this);
		pages = new ScreenPages(ui, search, feedback);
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
		//? if <1.21 {
		/*// 1.20.1's Screen.render does not dim the world itself, as 1.20.2+ does.
		renderBackground(context);
		*///?} else {
		//?}
		super.render(context, mouseX, mouseY, delta);
		view.release(context);
		drawMouseoverTooltip(context, mouseX, mouseY);
		if (!controls.drawTabTooltip(context, this.textRenderer, mouseX, mouseY)) {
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
		// A click or a server update can change the page after this frame's first layout; draw it with its own geometry,
		// not the previous page's (the search bar's room moved the content by a bar's height for one frame).
		if (this.handler.getPage() != laidOutPage || (search.visible() ? SEARCH_SPACE : 0) != geometry.toolbar().height()) {
			layout();
		}
		TablePage page = page();
		painter.panel(context, geometry.panel().x(), geometry.panel().y(), geometry.panel().width(), geometry.panel().height(),
				Text.translatable("gui.the_dream_table.title"), page.subtitle());
		controls.drawTabs(context, painter, mouseX, mouseY);
		view.drawScrollbar(context, painter, mouseX, mouseY);
		search.draw(context, painter, view.collectionX(), geometry.toolbar().y() + 4, view.collectionWidth());
		boolean drawable = view.clip(context);
		ui.beginControls(this.handler.getPage(), page);
		ui.setFocusedControl(controls.keyboardFocus && getFocused() instanceof UiControl focused ? focused.id() : null);
		// Only the Settings page places the feedback box again each frame; on any other page it stays hidden.
		feedback.hide();
		// Without a content area nothing may be drawn, since there is no scissor to keep it off the header and tabs.
		if (drawable) {
			page.draw(context, mouseX, mouseY);
		}
		syncFeedbackChild();
		if (feedback.focused() && !feedback.usable()) {
			controls.leaveField();
		}
		controls.syncPageControls(ui);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		view.release(context);
	}

	//? if <1.21 {
	//?} elif 1.21.1 {
	@Override
	protected void drawSlot(DrawContext context, Slot slot) {
		UiRect bounds = new UiRect(this.x + slot.x, this.y + slot.y, 16, 16);
		if (view.fullyVisible(bounds)) {
			super.drawSlot(context, slot);
		}
	}

	//?} else {
	/*@Override
	protected void drawSlot(DrawContext context, Slot slot, int mouseX, int mouseY) {
		UiRect bounds = new UiRect(this.x + slot.x, this.y + slot.y, 16, 16);
		if (view.fullyVisible(bounds)) {
			super.drawSlot(context, slot, mouseX, mouseY);
		}
	}

	*///?}
	@Override
	protected boolean isPointWithinBounds(int x, int y, int width, int height, double pointX, double pointY) {
		return view.fullyVisible(new UiRect(this.x + x, this.y + y, width, height))
				&& super.isPointWithinBounds(x, y, width, height, pointX, pointY);
	}

	@Override
	//? if <1.21.11 {
	protected boolean isClickOutsideBounds(double mouseX, double mouseY, int left, int top, int button) {
	//?} else {
	/*protected boolean isClickOutsideBounds(double mouseX, double mouseY, int left, int top) {
	*///?}
		return view.outsidePanel(mouseX, mouseY);
	}

	@Override
	//? if <1.21.11 {
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
	//?} else {
	/*public boolean mouseClicked(Click click, boolean doubled) {
		double mouseX = click.x();
		double mouseY = click.y();
		int button = click.button();
	*///?}
		layout();
		controls.keyboardFocus = false;
		//? if <1.21.11 {
		if (feedback.focused() && !feedback.widget().isMouseOver(mouseX, mouseY)) {
		//?} else {
		/*if (feedback.focused() && !feedback.takes(mouseX, mouseY)) {
		*///?}
			controls.leaveField();
		}
		if (button == 0 && view.beginDrag(mouseX, mouseY)) {
			return true;
		}
		if (button == 0 && this.client != null && this.client.interactionManager != null) {
			controls.focusPageControlAt(ui, mouseX, mouseY);
			if (page().click(mouseX, mouseY)) {
				return true;
			}
		}
		//? if <1.21.11 {
		boolean handled = super.mouseClicked(mouseX, mouseY, button);
		//?} else {
		/*boolean handled = super.mouseClicked(click, doubled);
		*///?}
		if (handled) {
			controls.followFocus(getFocused());
		}
		return handled;
	}

	@Override
	//? if <1.21.11 {
	public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
	//?} else {
	/*public boolean mouseDragged(Click click, double deltaX, double deltaY) {
	*///?}
		layout();
		//? if <1.21.11 {
		if (button == 0 && (view.drag(mouseY) || page().drag(mouseX, mouseY))) {
		//?} else {
		/*if (click.button() == 0 && (view.drag(click.y()) || page().drag(click.x(), click.y()))) {
		*///?}
			return true;
		}
		//? if <1.21.11 {
		return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
		//?} else {
		/*// A drag that began in the box goes on only while the box is usable (not scrolled partly out of view).
		if (feedback.focused() && !feedback.usable()) {
			return false;
		}
		return super.mouseDragged(click, deltaX, deltaY);
		*///?}
	}

	@Override
	//? if <1.21.11 {
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
	//?} else {
	/*public boolean mouseReleased(Click click) {
	*///?}
		layout();
		//? if <1.21.11 {
		if (button == 0) {
		//?} else {
		/*if (click.button() == 0) {
		*///?}
			view.endDrag();
			//? if <1.21.11 {
			if (page().release(mouseX, mouseY)) {
			//?} else {
			/*if (page().release(click.x(), click.y())) {
			*///?}
				return true;
			}
		}
		//? if <1.21.11 {
		return super.mouseReleased(mouseX, mouseY, button);
		//?} else {
		/*return super.mouseReleased(click);
		*///?}
	}

	@Override
	//? if <1.21 {
	/*public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
	*///?} else {
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
	//?}
		layout();
		//? if <1.21 {
		/*if (feedback.usable() && feedback.widget().isMouseOver(mouseX, mouseY)
				&& feedback.widget().mouseScrolled(mouseX, mouseY, verticalAmount)) {
			return true;
		}
		*///?} elif 1.21.1 {
		if (feedback.usable() && feedback.widget().isMouseOver(mouseX, mouseY)
				&& feedback.widget().mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)) {
			return true;
		}
		//?} else {
		/*if (feedback.takes(mouseX, mouseY) && feedback.widget().getMaxScrollY() > 0
				&& feedback.widget().mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)) {
			return true;
		}
		*///?}
		if (view.scrollBy(verticalAmount)) {
			layout();
			return true;
		}
		//? if <1.21 {
		/*return super.mouseScrolled(mouseX, mouseY, verticalAmount);
		*///?} elif 1.21.1 {
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
		//?} else {
		/*if (feedback.widget().isMouseOver(mouseX, mouseY)) {
			return false;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
		*///?}
	}

	@Override
	//? if <1.21.11 {
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
	//?} else {
	/*public boolean keyPressed(KeyInput input) {
		int keyCode = input.key();
	*///?}
		if (search.focused() && keyCode != GLFW.GLFW_KEY_ESCAPE && keyCode != GLFW.GLFW_KEY_TAB) {
			//? if <1.21.11 {
			search.widget().keyPressed(keyCode, scanCode, modifiers);
			//?} else {
			/*search.widget().keyPressed(input);
			*///?}
			return true;
		}
		// The text box takes every key while it has focus, so R and M type letters; only Escape (leave the box) and Tab (move on) pass.
		if (feedback.focused()) {
			if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
				controls.leaveField();
				controls.keyboardFocus = true;
				return true;
			}
			if (keyCode != GLFW.GLFW_KEY_TAB) {
				//? if <1.21.11 {
				feedback.widget().keyPressed(keyCode, scanCode, modifiers);
				//?} else {
				/*feedback.widget().keyPressed(input);
				*///?}
				return true;
			}
		}
		//? if <1.21.11 {
		if (DreamTableKeys.ROTATE.matchesKey(keyCode, scanCode)) {
		//?} else {
		/*if (DreamTableKeys.ROTATE.matchesKey(input)) {
		*///?}
			DreamTableHologram.rotate();
			return true;
		}
		//? if <1.21.11 {
		if (DreamTableKeys.MIRROR.matchesKey(keyCode, scanCode)) {
		//?} else {
		/*if (DreamTableKeys.MIRROR.matchesKey(input)) {
		*///?}
			DreamTableHologram.mirror();
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_TAB) {
			controls.keyboardFocus = true;
			//? if <1.21.11 {
			controls.tab((modifiers & GLFW.GLFW_MOD_SHIFT) != 0);
			//?} else {
			/*controls.tab(input.hasShift());
			*///?}
			return true;
		}
		Adjustment adjustment = adjustmentFor(keyCode);
		if (adjustment != null && getFocused() instanceof UiControl slider && page().adjust(slider.id(), adjustment)) {
			controls.keyboardFocus = true;
			Text spoken = page().adjusted(slider.id());
			if (this.client != null && !spoken.getString().isEmpty()) {
				this.client.getNarratorManager().narrate(spoken);
			}
			return true;
		}
		if (getFocused() instanceof UiControl) {
			if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT
					|| keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN) {
				controls.keyboardFocus = true;
			}
			if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT) {
				controls.horizontal(keyCode == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
				return true;
			}
			if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN) {
				controls.vertical(keyCode == GLFW.GLFW_KEY_DOWN ? 1 : -1);
				return true;
			}
		}
		if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
			return goBackOrClose();
		}
		//? if <1.21.11 {
		return super.keyPressed(keyCode, scanCode, modifiers);
		//?} else {
		/*return super.keyPressed(input);
		*///?}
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
			//? if <1.21.11 {
			this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
			//?} else {
			/*this.client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.0F));
			*///?}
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
	public void close() {
		page().flush();
		// Not setScreen(null): the server has to hear that the menu closed.
		if (this.client != null && this.client.player != null) {
			this.client.player.closeHandledScreen();
		}
	}

	@Override
	public void capture() {
		MinecraftClient game = this.client;
		page().flush();
		if (game != null && game.player != null) {
			game.player.closeHandledScreen();
			MapMode.openCapture(game);
		}
	}

	@Override
	public boolean creative() {
		return this.client != null && this.client.player != null && this.client.player.isCreative();
	}

	private TablePage page() {
		return pages.of(this.handler.getPage());
	}

	/** The page the last {@link #layout()} was worked out for, so the panel can tell when the page changed after it. */
	private int laidOutPage = -1;

	private void layout() {
		int current = this.handler.getPage();
		if (laidOutPage >= 0 && laidOutPage != current) {
			pages.of(laidOutPage).flush();
		}
		laidOutPage = current;
		search.setHint(Text.translatable("gui.the_dream_table.search"));
		if (search.sync(current, PageRoutes.searches(current), PageRoutes::keepsSearch)
				&& !controls.restoringFocus()) {
			setFocused(search.widget());
		} else if (!search.visible() && getFocused() == search.widget()) {
			setFocused(null);
		}
		int toolbarHeight = search.visible() ? SEARCH_SPACE : 0;
		geometry = ScreenGeometry.calculate(this.width, this.height, toolbarHeight, current == DreamTableScreenHandler.PAGE_REQUIREMENTS);
		view.layout(geometry, current, () -> page().contentHeight());
		this.backgroundWidth = geometry.panel().width();
		this.backgroundHeight = geometry.panel().height();
		this.x = view.slotOriginX();
		this.y = view.slotOriginY();
		if (current == DreamTableScreenHandler.PAGE_REQUIREMENTS) {
			handler.alignSlots(view.columnCount());
		}
		controls.layoutTabs(geometry, this.textRenderer);
	}

	private boolean goBackOrClose() {
		page().flush();
		int page = handler.getPage();
		int parent = PageRoutes.parentOf(page);
		if (parent == PageRoutes.NO_PARENT) {
			close();
			return true;
		}
		handler.preview(handler.getSelectedFarm(), parent);
		press(PageRoutes.backButton(page));
		return true;
	}

	/** Re-registers the feedback box when FeedbackForm replaced it during the page draw, and keeps the keyboard focus on it. */
	private void syncFeedbackChild() {
		EditBoxWidget current = feedback.widget();
		if (current == feedbackChild) {
			return;
		}
		boolean focused = getFocused() == feedbackChild;
		remove(feedbackChild);
		//? if <1.21.11 {
		addSelectableChild(current);
		//?} else {
		//?}
		feedbackChild = current;
		//? if <1.21.11 {
		//?} else {
		/*addSelectableChild(current);
		*///?}
		if (focused) {
			setFocused(current);
		}
	}

	private void updateHologram() {
		if (this.handler.getSelectedFarm().isEmpty()) {
			DreamTableHologram.clear();
			return;
		}
		DreamTableHologram.show(this.handler.getTablePos(), this.handler.getSelectedFarm(), this.handler.getBuildIndex(), this.handler.getPhase() == ProjectState.BLOCKED);
		BuildProgressLine.noteRate(this.handler.getTablePos(), this.handler.getBlocksPerSecond());
	}

	@Override
	public void addControl(UiControl control) {
		addDrawableChild(control);
	}

	@Override
	public void removeControl(UiControl control) {
		remove(control);
	}

	@Override
	public void scrolled() {
		this.y = view.slotOriginY();
	}
}
