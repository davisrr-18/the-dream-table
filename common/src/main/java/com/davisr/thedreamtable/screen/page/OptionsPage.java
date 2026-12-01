package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.ClientSettings;
import com.davisr.thedreamtable.client.OtherFarms;
import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.FeedbackForm;
import com.davisr.thedreamtable.screen.ui.Viewport;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * The options, one card per row: Build Speed, which opens {@link SpeedPage}; the "Show Other Farms", tracker and "Deliver from Nearby"
 * switches, kept on this player's computer; the "Protect My Farms" switch, which the server keeps because it enforces
 * it; and the feedback card below them. Each card carries its own description, or the reason it is off, as its
 * detail line, never as hover text. "Show Other Farms" is also off, and says so, when the server sends no other farms
 * (a privacy switch).
 */
public final class OptionsPage implements TablePage {
	private static final int SPEED = 0;
	private static final int OTHERS = 1;
	private static final int TRACKER = 2;
	private static final int NEARBY = 3;
	private static final int PROTECT = 4;
	private static final int CARDS = 5;

	private final PageContext ui;
	private final FeedbackSection feedback;

	public OptionsPage(PageContext ui, FeedbackForm form) {
		this.ui = ui;
		this.feedback = new FeedbackSection(ui, form);
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		DreamTableScreenHandler handler = ui.handler();
		ui.cardAt("speed", context, new ItemStack(Items.CLOCK), Text.translatable("gui.the_dream_table.speed"), speedDetail(),
				ui.view().flowX(), cardY(SPEED), ui.view().flowWidth(), mouseX, mouseY, false, true);
		boolean othersAllowed = handler.otherFarmsAllowed();
		boolean shown = othersAllowed && ClientSettings.showOtherFarms();
		Text others = Text.translatable(shown ? "gui.the_dream_table.show_others_on" : "gui.the_dream_table.show_others_off");
		if (othersAllowed) {
			ui.cardAt("show_other_farms", context, new ItemStack(Items.SPYGLASS), others,
					ui.view().flowX(), cardY(OTHERS), ui.view().flowWidth(), mouseX, mouseY, shown, true);
		} else {
			ui.cardAt("show_other_farms", context, new ItemStack(Items.SPYGLASS), others,
					Text.translatable("gui.the_dream_table.show_others_off_server"),
					ui.view().flowX(), cardY(OTHERS), ui.view().flowWidth(), mouseX, mouseY, false, false);
		}
		boolean tracker = ClientSettings.showTrackedFarm();
		ui.cardAt("show_tracked_farm", context, new ItemStack(Items.COMPASS),
				Text.translatable(tracker ? "gui.the_dream_table.show_tracker_on" : "gui.the_dream_table.show_tracker_off"),
				ui.view().flowX(), cardY(TRACKER), ui.view().flowWidth(), mouseX, mouseY, tracker, true);
		boolean serverAllows = handler.nearbyDeliveryAllowed();
		boolean nearby = serverAllows && ClientSettings.deliverFromNearby();
		ui.cardAt("deliver_nearby", context, new ItemStack(Items.CHEST),
				Text.translatable(nearby ? "gui.the_dream_table.deliver_nearby_on" : "gui.the_dream_table.deliver_nearby_off"),
				Text.translatable(serverAllows ? "gui.the_dream_table.deliver_nearby_hint" : "gui.the_dream_table.deliver_nearby_off_server"),
				ui.view().flowX(), cardY(NEARBY), ui.view().flowWidth(), mouseX, mouseY, nearby, serverAllows);
		int protection = handler.farmProtection();
		boolean protecting = protection == DreamTableScreenHandler.PROTECTION_ON;
		boolean protectionAllowed = protection != DreamTableScreenHandler.PROTECTION_OFF_SERVER;
		ui.cardAt("protect_farms", context, new ItemStack(Items.SHIELD),
				Text.translatable(protecting ? "gui.the_dream_table.protect_farms_on" : "gui.the_dream_table.protect_farms_off"),
				Text.translatable(protectionAllowed ? "gui.the_dream_table.protect_farms_hint" : "gui.the_dream_table.protect_farms_off_server"),
				ui.view().flowX(), cardY(PROTECT), ui.view().flowWidth(), mouseX, mouseY, protecting, protectionAllowed);
		feedback.draw(context, mouseX, mouseY, sectionTop());
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		if (ui.cardHit(mouseX, mouseY, ui.view().flowX(), cardY(SPEED), ui.view().flowWidth())) {
			ui.go(DreamTableScreenHandler.PAGE_SPEED, DreamTableScreenHandler.BUTTON_SPEED_OPEN);
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().flowX(), cardY(OTHERS), ui.view().flowWidth())) {
			toggleOtherFarms();
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().flowX(), cardY(TRACKER), ui.view().flowWidth())) {
			toggleTracker();
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().flowX(), cardY(NEARBY), ui.view().flowWidth())) {
			toggleNearby();
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().flowX(), cardY(PROTECT), ui.view().flowWidth())) {
			toggleProtection();
			return true;
		}
		return feedback.click(mouseX, mouseY, sectionTop());
	}

	@Override
	public int contentHeight() {
		return PAD + Viewport.listHeight(CARDS) + 6 + CARD_GAP + feedback.height();
	}

	public void toggleOtherFarms() {
		if (!ui.handler().otherFarmsAllowed()) {
			ui.message("gui.the_dream_table.show_others_off_server");
			return;
		}
		OtherFarms.setShown(!ClientSettings.showOtherFarms());
		ui.actions().click();
	}

	public void toggleTracker() {
		ClientSettings.setShowTrackedFarm(!ClientSettings.showTrackedFarm());
		ui.actions().click();
	}

	public void toggleNearby() {
		if (!ui.handler().nearbyDeliveryAllowed()) {
			ui.message("gui.the_dream_table.deliver_nearby_off_server");
			return;
		}
		ClientSettings.setDeliverFromNearby(!ClientSettings.deliverFromNearby());
		ui.actions().click();
	}

	public void toggleProtection() {
		if (ui.handler().farmProtection() == DreamTableScreenHandler.PROTECTION_OFF_SERVER) {
			ui.message("gui.the_dream_table.protect_farms_off_server");
			return;
		}
		ui.actions().press(DreamTableScreenHandler.BUTTON_PROTECT_FARMS);
	}

	/** The name of the chosen build speed and its share, as the Build Speed card says it. */
	public Text speedDetail() {
		DreamTableScreenHandler handler = ui.handler();
		return Text.translatable("gui.the_dream_table.with_eta", SpeedPage.chosen(handler),
				Text.translatable("gui.the_dream_table.pace_share", BuildPace.percent(handler.getPace())));
	}

	/** One option per row, so each card has the whole width for its description. */
	private int cardY(int option) {
		return ui.view().cardY(option);
	}

	/** The top of the feedback section: the row after the last option. */
	private int sectionTop() {
		return cardY(CARDS);
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.options");
	}

}
