package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.client.map.MapMode;
import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.HomeArt;
import com.davisr.thedreamtable.screen.ui.MenuArt;
import com.davisr.thedreamtable.screen.ui.MenuIcons;
import com.davisr.thedreamtable.screen.ui.Painter;
import com.davisr.thedreamtable.screen.ui.SearchBox;
import com.davisr.thedreamtable.screen.ui.layout.HomeLayout;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * The home window of a screen with room for it: a side menu to the other pages beside either the Farms page ({@link HomeFarms}) or four boxes: the current
 * project, quick actions for it, the two big choices (Farms and Utilities) and the head of the build queue. It is drawn in
 * the window's own coordinates ({@link HomeLayout}) and never scrolls. Smaller screens keep {@link SelectionPage}.
 */
public final class HomePage implements TablePage {
	private static final String KEY = "gui.the_dream_table.";
	/** How far the icon sits from the button's left edge: just inside its border. */
	private static final int ICON_INSET = 7;

	private record Part(UiRect bounds, boolean enabled, Runnable action) {
	}

	private final PageContext ui;
	private final Supplier<HomeLayout> layout;
	private final Consumer<PrimaryTab> openTab;
	private final List<Part> parts = new ArrayList<>();
	private final HomeFarms farms;
	private final HomeWork work;
	private int mouseX;
	private int mouseY;

	/**
	 * @param layout where the window stands this frame, or null while the screen does not show this page
	 * @param openTab opens a primary tab, like clicking it
	 */
	public HomePage(PageContext ui, Supplier<HomeLayout> layout, Consumer<PrimaryTab> openTab, SearchBox search, WorkPage work) {
		this.ui = ui;
		this.layout = layout;
		this.openTab = openTab;
		HomeFarms.Parts registrar = (key, bounds, label, state, selected, enabled, action) -> part(key, bounds, label, state, Text.empty(), selected, enabled, action);
		this.farms = new HomeFarms(ui, search, registrar);
		this.work = new HomeWork(ui, work, registrar);
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		HomeLayout home = layout.get();
		if (home == null) {
			return;
		}
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		parts.clear();
		drawSide(context, home);
		int page = ui.handler().getPage();
		if (page != DreamTableScreenHandler.PAGE_WORK) {
			work.resetView();
		}
		if (page == DreamTableScreenHandler.PAGE_FARMS) {
			farms.draw(context, home);
			return;
		}
		if (page == DreamTableScreenHandler.PAGE_WORK) {
			work.draw(context, home);
			return;
		}
		drawProject(context, home);
		drawActions(context, home);
		drawChoices(context, home);
		drawQueue(context, home);
	}

	// Side menu

	private void drawSide(DrawContext context, HomeLayout home) {
		Painter painter = ui.painter();
		for (int index = 0; index < HomeLayout.ITEMS; index++) {
			UiRect bounds = home.item(index);
			Text label = Text.translatable(sideKey(index));
			boolean selected = index == 0;
			boolean hovered = part("side_" + index, bounds, label, Text.empty(), Text.empty(), selected, true, sideAction(index));
			int color = painter.buttonFrame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), hovered, true, selected);
			int iconY = bounds.y() + (bounds.height() - MenuIcons.LARGE) / 2;
			painter.iconAtOwnSize(context, sideIcon(index), bounds.x() + ICON_INSET, iconY, MenuIcons.LARGE);
			int labelX = ICON_INSET + MenuIcons.LARGE + 7;
			painter.fitted(context, label, bounds.x() + labelX, bounds.y() + (bounds.height() - 8) / 2, bounds.width() - labelX - 5, color, false);
			ui.regionRing(context, "side_" + index, bounds);
		}
		UiRect version = home.version();
		painter.fitted(context, Text.literal(Platform.modInfo().version()), version.x(), version.y(), version.width(), HINT, false);
	}

	static String sideKey(int index) {
		return switch (index) {
			case 0 -> KEY + "tab.build";
			case 1 -> KEY + "tab.farms";
			case 2 -> KEY + "tab.schematics";
			case 3 -> "key.the_dream_table.capture";
			case 4 -> KEY + "home.menu_queue";
			default -> KEY + "tab.settings";
		};
	}

	private static Identifier sideIcon(int index) {
		return switch (index) {
			case 0 -> MenuIcons.BUILD_LARGE;
			case 1 -> MenuIcons.MY_BUILDS_LARGE;
			case 2 -> MenuIcons.SCHEMATICS_LARGE;
			case 3 -> MenuIcons.CAPTURE_LARGE;
			case 4 -> MenuIcons.QUEUE_LARGE;
			default -> MenuIcons.GEAR_LARGE;
		};
	}

	private Runnable sideAction(int index) {
		return switch (index) {
			case 0 -> () -> {
				if (ui.handler().getPage() != DreamTableScreenHandler.PAGE_SELECT) {
					ui.go(DreamTableScreenHandler.PAGE_SELECT, DreamTableScreenHandler.BUTTON_MENU);
				}
			};
			case 1 -> () -> openTab.accept(PrimaryTab.FARMS);
			case 2 -> () -> openTab.accept(PrimaryTab.SCHEMATICS);
			case 3 -> () -> {
				if (MapMode.captureAllowed(MinecraftClient.getInstance())) {
					ui.actions().capture();
				} else {
					ui.message("gui.the_dream_table.capture_problem.not_allowed");
				}
			};
			case 4 -> () -> ui.go(DreamTableScreenHandler.PAGE_QUEUE, DreamTableScreenHandler.BUTTON_QUEUE_OPEN);
			default -> () -> openTab.accept(PrimaryTab.SETTINGS);
		};
	}

	// Current project

	private void drawProject(DrawContext context, HomeLayout home) {
		Painter painter = ui.painter();
		UiRect box = home.project();
		HomeArt.box(painter, context, home, box, Text.translatable(KEY + "group_current"));
		UiRect picture = home.projectPicture();
		UiRect bar = home.projectBar();
		HomeArt.well(painter, context, picture);
		int square = picture.height();
		int textX = picture.x() + square + home.pad() / 2;
		int textWidth = picture.right() - home.pad() / 2 - textX;
		String farm = ui.farm();
		if (!HomePageText.hasProject(farm)) {
			painter.fitted(context, Text.translatable(KEY + "home.no_project"), picture.x() + home.pad(), picture.y() + picture.height() / 2 - 9, picture.width() - home.pad() * 2, NAME, false);
			painter.fitted(context, Text.translatable(KEY + "home.no_project_hint"), picture.x() + home.pad(), picture.y() + picture.height() / 2 + 4, picture.width() - home.pad() * 2, HINT, false);
			HomeArt.bar(painter, context, bar.x(), bar.y(), bar.width(), 0, 0);
			return;
		}
		FarmOption option = FarmOptions.byId(farm).orElse(null);
		Text name = option != null ? option.title() : SessionQueue.name(farm);
		DreamTableScreenHandler handler = ui.handler();
		int total = handler.getTotal();
		boolean started = total > 0 && handler.getPhase() != ProjectState.IDLE;
		int done = started ? handler.getBuildIndex() : 0;
		Text state = Text.translatable(KEY + HomePageText.stateKey(handler.getPhase()));
		boolean hovered = part("current", box, Text.empty().append(name).append(", ").append(state), Text.empty(), Text.empty(), false, true,
				() -> ui.go(DreamTableScreenHandler.PAGE_WORK, DreamTableScreenHandler.BUTTON_BACK));
		if (hovered) {
			painter.ring(context, box.x(), box.y(), box.width(), box.height(), CYAN);
		}
		// A mob of the farm's kind when there is one, the farm's item otherwise.
		EntityType<? extends LivingEntity> mob = MenuArt.mobFor(farm);
		if (mob != null) {
			// Inside the picture with room all round, and never drawn past it.
			int margin = Math.max(6, square / 7);
			context.enableScissor(picture.x() + 2, picture.y() + 2, picture.x() + square, picture.bottom() - 2);
			MenuArt.mob(context, mob, picture.x() + margin, picture.y() + margin, square - margin * 2, square - margin * 2);
			context.disableScissor();
		} else {
			ItemStack icon = option != null ? option.icon().getDefaultStack() : new ItemStack(Items.STRUCTURE_BLOCK);
			HomeArt.item(context, icon, picture.x() + (square - 32) / 2, picture.y() + (square - 32) / 2, 2);
		}
		int nameY = picture.y() + (picture.height() - 21) / 2;
		painter.fitted(context, name, textX, nameY, textWidth, NAME, false);
		painter.fitted(context, state, textX, nameY + 13, textWidth, HINT, false);
		String percent = HomePageText.percent(done, total) + "%";
		context.drawText(painter.text(), percent, box.right() - home.pad() - painter.text().getWidth(percent), box.y() + (home.heading() - 3 - 8) / 2 + 1, NAME, false);
		HomeArt.bar(painter, context, bar.x(), bar.y(), bar.width(), done, total);
		ui.regionRing(context, "current", box);
	}

	// Quick actions

	private void drawActions(DrawContext context, HomeLayout home) {
		Painter painter = ui.painter();
		UiRect box = home.actions();
		HomeArt.box(painter, context, home, box, Text.translatable(KEY + "home.actions"));
		boolean project = HomePageText.hasProject(ui.farm());
		boolean guide = project && FarmInfo.hasInfo(ui.farm());
		Text note = !project ? Text.translatable(KEY + "home.note_no_project") : !guide ? Text.translatable(KEY + "home.note_no_guide") : Text.empty();
		int noteWidth = painter.text().getWidth(note);
		context.drawText(painter.text(), note, box.right() - home.pad() - noteWidth, box.y() + (home.heading() - 3 - 8) / 2 + 1, HINT, false);
		action(context, home, 0, "info_button", MenuIcons.HOW_IT_WORKS_LARGE, MenuIcons.LARGE, guide, note,
				() -> ui.go(DreamTableScreenHandler.PAGE_FARM_INFO, DreamTableScreenHandler.BUTTON_FARM_INFO));
		action(context, home, 1, "materials", MenuIcons.MATERIALS_LARGE, MenuIcons.LARGE, project, note,
				() -> ui.go(DreamTableScreenHandler.PAGE_MATERIALS, DreamTableScreenHandler.BUTTON_MATERIALS));
		action(context, home, 2, "requirements", MenuIcons.REQUIREMENTS_LARGE, MenuIcons.LARGE, project, note,
				() -> ui.go(DreamTableScreenHandler.PAGE_REQUIREMENTS, DreamTableScreenHandler.BUTTON_REQUIREMENTS));
		action(context, home, 3, "back", MenuIcons.BACK, 16, true, Text.empty(), () -> ui.actions().close());
	}

	private void action(DrawContext context, HomeLayout home, int index, String key, Identifier icon, int iconSize, boolean enabled, Text reason, Runnable action) {
		Painter painter = ui.painter();
		UiRect bounds = home.action(index);
		Text label = Text.translatable(KEY + key);
		boolean hovered = part("action_" + index, bounds, label, Text.empty(), enabled ? Text.empty() : reason, false, enabled, action);
		int color = painter.buttonFrame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), hovered, enabled, false);
		int iconX = bounds.x() + ICON_INSET + (MenuIcons.LARGE - iconSize) / 2;
		painter.iconAtOwnSize(context, icon, iconX, bounds.y() + (bounds.height() - iconSize) / 2, iconSize);
		int labelX = ICON_INSET + MenuIcons.LARGE + 6;
		painter.fitted(context, label, bounds.x() + labelX, bounds.y() + (bounds.height() - 8) / 2, bounds.width() - labelX - 4, color, false);
		ui.regionRing(context, "action_" + index, bounds);
	}

	// Farms and utilities

	private void drawChoices(DrawContext context, HomeLayout home) {
		Painter painter = ui.painter();
		HomeArt.box(painter, context, home, home.choose(), Text.translatable(KEY + "choose"));
		int smelters = Category.SMELTERS.ordinal();
		hero(context, home, 0, "group_farms", "home.farms_line", false, Items.WHEAT.getDefaultStack(), Items.CARROT.getDefaultStack(),
				() -> ui.go(DreamTableScreenHandler.PAGE_FARMS, DreamTableScreenHandler.BUTTON_FARMS_OPEN));
		hero(context, home, 1, "group_utilities", "home.utilities_line", true, Items.PISTON.getDefaultStack(), Items.REDSTONE_TORCH.getDefaultStack(),
				() -> ui.go(DreamTableScreenHandler.PAGE_CATEGORY + smelters, DreamTableScreenHandler.BUTTON_CATEGORY + smelters));
	}

	private void hero(DrawContext context, HomeLayout home, int index, String title, String line, boolean slate, ItemStack first, ItemStack second, Runnable action) {
		UiRect bounds = home.hero(index);
		Text name = Text.translatable(KEY + title);
		boolean hovered = part("hero_" + index, bounds, name, Text.translatable(KEY + line), Text.empty(), false, true, action);
		HomeArt.hero(ui.painter(), context, home, bounds, hovered, slate, name, Text.translatable(KEY + line), first, second);
		ui.regionRing(context, "hero_" + index, bounds);
	}

	// Queue

	private void drawQueue(DrawContext context, HomeLayout home) {
		Painter painter = ui.painter();
		UiRect box = home.queue();
		HomeArt.box(painter, context, home, box, Text.translatable(KEY + "group_queue"));
		List<String> queued = ui.handler().getQueuedFarms();
		if (queued.size() > HomeLayout.QUEUE_ROWS) {
			Text more = Text.translatable(KEY + "home.queue_more", queued.size() - HomeLayout.QUEUE_ROWS);
			context.drawText(painter.text(), more, box.right() - home.pad() - painter.text().getWidth(more), box.y() + (home.heading() - 3 - 8) / 2 + 1, HINT, false);
		}
		if (queued.isEmpty()) {
			Text none = Text.translatable(KEY + "home.queue_none");
			UiRect first = home.queueRow(0);
			context.drawText(painter.text(), none, box.x() + (box.width() - painter.text().getWidth(none)) / 2, first.y() + first.height(), HINT, false);
		}
		for (int index = 0; index < Math.min(HomeLayout.QUEUE_ROWS, queued.size()); index++) {
			UiRect row = home.queueRow(index);
			painter.ring(context, row.x(), row.y(), row.width(), row.height(), 0xFF6F95BA);
			context.fill(row.x() + 1, row.y() + 1, row.right() - 1, row.bottom() - 1, CARD_FILL);
			UiRect badge = new UiRect(row.x() + 5, row.y() + (row.height() - 16) / 2, 16, 16);
			HomeArt.well(painter, context, badge);
			String number = Integer.toString(index + 1);
			context.drawText(painter.text(), number, badge.x() + (badge.width() - painter.text().getWidth(number)) / 2 + 1, badge.y() + 4, NAME, false);
			painter.fitted(context, SessionQueue.name(queued.get(index)), row.x() + 28, row.y() + (row.height() - 17) / 2, row.width() - 34, NAME, false);
			painter.fitted(context, Text.translatable(KEY + (index == 0 ? "queue_entry_next" : "queue_entry_waiting")), row.x() + 28, row.y() + (row.height() - 17) / 2 + 9,
					row.width() - 34, index == 0 ? ACCENT : HINT, false);
		}
		queueButton(context, home, 0, "queue_clear", !queued.isEmpty(), () -> ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_CLEAR));
		queueButton(context, home, 1, "home.queue_view", true, () -> ui.go(DreamTableScreenHandler.PAGE_QUEUE, DreamTableScreenHandler.BUTTON_QUEUE_OPEN));
	}

	private void queueButton(DrawContext context, HomeLayout home, int index, String key, boolean enabled, Runnable action) {
		Painter painter = ui.painter();
		UiRect bounds = home.queueButton(index);
		Text label = Text.translatable(KEY + key);
		boolean hovered = part("queue_button_" + index, bounds, label, Text.empty(), enabled ? Text.empty() : Text.translatable(KEY + "home.queue_none"), false, enabled, action);
		int color = painter.buttonFrame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), hovered, enabled, false);
		painter.fitted(context, label, bounds.x() + 3, bounds.y() + (bounds.height() - 8) / 2, bounds.width() - 6, color, true);
		ui.regionRing(context, "queue_button_" + index, bounds);
	}

	/** Registers a part for the keyboard and the mouse; true while the mouse is over it and it is usable. */
	private boolean part(String key, UiRect bounds, Text label, Text state, Text reason, boolean selected, boolean enabled, Runnable action) {
		ui.region(key, label, state, reason, bounds, selected, enabled);
		parts.add(new Part(bounds, enabled, action));
		return enabled && ui.view().hit(mouseX, mouseY, bounds.x(), bounds.y(), bounds.width(), bounds.height());
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		for (Part part : parts) {
			UiRect bounds = part.bounds();
			if (ui.view().hit(mouseX, mouseY, bounds.x(), bounds.y(), bounds.width(), bounds.height())) {
				if (part.enabled()) {
					part.action().run();
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean click(double mouseX, double mouseY, int button) {
		if (onWorkPage() && work.click(mouseX, mouseY, button)) {
			return true;
		}
		return button == 0 && click(mouseX, mouseY);
	}

	@Override
	public boolean drag(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		return onWorkPage() && work.drag(mouseX, mouseY, button, deltaX, deltaY);
	}

	@Override
	public boolean release(double mouseX, double mouseY, int button) {
		return onWorkPage() && work.release(mouseX, mouseY, button);
	}

	@Override
	public boolean scroll(double mouseX, double mouseY, double amount) {
		return onWorkPage() && work.scroll(mouseX, mouseY, amount);
	}

	@Override
	public void flush() {
		work.resetView();
	}

	private boolean onWorkPage() {
		return layout.get() != null && ui.handler().getPage() == DreamTableScreenHandler.PAGE_WORK;
	}

	@Override
	public int contentHeight() {
		return 0;
	}

	@Override
	public Text subtitle() {
		return Text.empty();
	}
}
