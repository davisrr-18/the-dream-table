package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.client.ClientSettings;
import com.davisr.thedreamtable.client.feedback.FeedbackCategory;
import com.davisr.thedreamtable.client.feedback.FeedbackRules.Block;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.FeedbackSection;
import com.davisr.thedreamtable.screen.page.OptionsPage;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.Rounded;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.Optional;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Preview 11 (Settings): one card per option with its description, or why it is off, and its switch at the right; the
 * feedback form opens under its switch. The switches and sending are the compact page's.
 */
public final class SettingsView extends DesignPage {
	static final int ROW_HEIGHT = 58;
	static final int ROW_GAP = 8;
	static final int FIELD_HEIGHT = 90;
	private static final int TEXT_X = LEFT + 62;
	private static final int TEXT_WIDTH = WIDTH - 62 - 110;
	private static final String FIELD = "feedback.text";

	private final DesignPages pages;
	private final OptionsPage rules;
	private final FeedbackSection feedback;
	private int height = ROW_HEIGHT;
	private int y;
	private boolean typing;

	public SettingsView(PageContext ui, DesignPages pages) {
		super(ui);
		this.pages = pages;
		rules = new OptionsPage(ui, pages.feedback);
		feedback = new FeedbackSection(ui, pages.feedback);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.tab.settings");
	}

	@Override
	protected void body(Canvas canvas) {
		DreamTableScreenHandler handler = ui.handler();
		y = BODY_Y;
		speed(canvas);
		boolean othersAllowed = handler.otherFarmsAllowed();
		option(canvas, "show_other_farms", Items.SPYGLASS, "gui.the_dream_table.show_others",
				othersAllowed ? "gui.the_dream_table.show_others_hint" : "gui.the_dream_table.show_others_off_server",
				othersAllowed && ClientSettings.showOtherFarms(), othersAllowed, rules::toggleOtherFarms);
		option(canvas, "show_tracked_farm", Items.COMPASS, "gui.the_dream_table.show_tracker", "gui.the_dream_table.show_tracker_hint",
				ClientSettings.showTrackedFarm(), true, rules::toggleTracker);
		boolean serverAllows = handler.nearbyDeliveryAllowed();
		option(canvas, "deliver_nearby", Items.BARREL, "gui.the_dream_table.deliver_nearby",
				serverAllows ? "gui.the_dream_table.deliver_nearby_hint" : "gui.the_dream_table.deliver_nearby_off_server",
				serverAllows && ClientSettings.deliverFromNearby(), serverAllows, rules::toggleNearby);
		int protection = handler.farmProtection();
		boolean protectionAllowed = protection != DreamTableScreenHandler.PROTECTION_OFF_SERVER;
		option(canvas, "protect_farms", Items.IRON_BLOCK, "gui.the_dream_table.protect_farms",
				protectionAllowed ? "gui.the_dream_table.protect_farms_hint" : "gui.the_dream_table.protect_farms_off_server",
				protection == DreamTableScreenHandler.PROTECTION_ON, protectionAllowed, rules::toggleProtection);
		boolean on = ClientSettings.feedbackEnabled();
		option(canvas, "feedback", Items.WRITABLE_BOOK, "gui.the_dream_table.feedback_name", "gui.the_dream_table.feedback_hint", on, true, () -> {
			ClientSettings.setFeedbackEnabled(!on);
			ui.actions().click();
		});
		y += paragraph(canvas, Text.translatable("gui.the_dream_table.feedback.explain"), Face.STATE, LEFT, y, WIDTH, 13, HINT) + ROW_GAP;
		typing = on;
		if (on) {
			form(canvas);
		}
		height = y - BODY_Y;
	}

	private void speed(Canvas canvas) {
		UiRect row = new UiRect(LEFT, y, WIDTH, ROW_HEIGHT);
		Text name = Text.translatable("gui.the_dream_table.speed");
		Text detail = rules.speedDetail();
		boolean hovered = card(canvas, "speed", Items.CLOCK, name, detail, row, true,
				() -> ui.go(DreamTableScreenHandler.PAGE_SPEED, DreamTableScreenHandler.BUTTON_SPEED_OPEN));
		UiRect change = new UiRect(row.right() - 96, row.y() + 15, 84, 28);
		canvas.card(change.x(), change.y(), change.width(), change.height(), 6, hovered ? CARD_FILL_HOVER : CARD_FILL, hovered ? BLUE : EDGE);
		canvas.text(Text.translatable("gui.the_dream_table.change"), Face.BUTTON, change.x() + 42, change.y() + 14, 76, NAME, Align.CENTER);
		ring(canvas, "speed", row);
		y += ROW_HEIGHT + ROW_GAP;
	}

	private void option(Canvas canvas, String key, Item icon, String name, String detail, boolean on, boolean enabled, Runnable toggle) {
		UiRect row = new UiRect(LEFT, y, WIDTH, ROW_HEIGHT);
		Text label = Text.translatable(name);
		Text state = Text.translatable(on ? "gui.the_dream_table.pill_on" : "gui.the_dream_table.pill_off");
		// A switch the server turned off stays clickable, so the click says why.
		card(canvas, key, icon, Text.empty().append(label).append(", ").append(state), label, Text.translatable(detail), row, enabled, toggle);
		pill(canvas, row.right() - 44, row.y() + 22, on);
		ring(canvas, key, row);
		y += ROW_HEIGHT + ROW_GAP;
	}

	private boolean card(Canvas canvas, String key, Item icon, Text name, Text detail, UiRect row, boolean enabled, Runnable action) {
		return card(canvas, key, icon, name, name, detail, row, enabled, action);
	}

	private boolean card(Canvas canvas, String key, Item icon, Text narrated, Text name, Text detail, UiRect row, boolean enabled, Runnable action) {
		boolean hovered = region(key, Text.empty().append(narrated).append(". ").append(detail), row, true, action);
		canvas.card(row.x(), row.y(), row.width(), row.height(), 6, !enabled ? DISABLED_FILL : hovered ? CARD_FILL_HOVER : CARD_FILL,
				hovered ? BLUE : EDGE);
		Rounded.fill(canvas.context(), row.x() + 8, row.y() + 8, 42, 42, 5, PANEL);
		canvas.item(new ItemStack(icon), row.x() + 15, row.y() + 15, 28);
		canvas.text(name, Face.PANEL, TEXT_X, row.y() + 20, TEXT_WIDTH, enabled ? NAME : MUTED, Align.LEFT);
		canvas.text(detail, Face.STATE, TEXT_X, row.y() + 40, TEXT_WIDTH, HINT, Align.LEFT);
		return hovered;
	}

	/** The text box, the three categories and Send, which says why it is off. */
	private void form(Canvas canvas) {
		UiRect box = new UiRect(LEFT, y, WIDTH, FIELD_HEIGHT);
		UiRect screen = onScreen(box);
		pages.feedback.place(screen.x(), screen.y(), screen.width(), screen.height(), ui.view().visible(screen));
		ui.fieldAt(FIELD, Text.translatable("gui.the_dream_table.feedback.field"), screen.x(), screen.y(), screen.width(), screen.height(), true);
		y += FIELD_HEIGHT + 24;
		FeedbackCategory[] categories = FeedbackCategory.values();
		int width = (WIDTH - ROW_GAP * (categories.length - 1)) / categories.length;
		for (FeedbackCategory category : categories) {
			UiRect segment = new UiRect(LEFT + category.ordinal() * (width + ROW_GAP), y, width, 30);
			button(canvas, "feedback." + category.wire(), Text.translatable("gui.the_dream_table.feedback.category." + category.wire()), segment,
					category == pages.feedback.category() ? Style.PRIMARY : Style.SECONDARY, true, () -> {
						pages.feedback.choose(category);
						ui.actions().click();
					});
		}
		y += 30 + ROW_GAP;
		Optional<Block> blocked = FeedbackSection.blocked(pages.feedback);
		Text send = Text.translatable("gui.the_dream_table.feedback.send");
		Text why = blocked.map(FeedbackSection::reason).orElse(Text.empty());
		// Not being available is told on the click too, so Send stays clickable then.
		button(canvas, "feedback.send", send, why, new UiRect(LEFT, y, WIDTH, 42), Style.PRIMARY,
				blocked.map(block -> block == Block.NOT_AVAILABLE).orElse(true), feedback::send);
		y += 42;
	}

	@Override
	protected void overlay(DrawContext context) {
		if (typing) {
			pages.feedback.draw(context, mouseX, mouseY);
		}
	}

	@Override
	protected int bodyHeight() {
		return height;
	}
}
