package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.ClientSettings;
import com.davisr.thedreamtable.client.CoopView;
import com.davisr.thedreamtable.client.OtherFarms;
import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.FeedbackForm;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * The options: Build Speed, which opens {@link SpeedPage}; the "Show Other Farms", tracker and "Deliver from Nearby"
 * switches, kept on this player's computer; the "Protect My Farms" switch, which the server keeps because it enforces
 * it; and the feedback card below the grid. Each card carries its own description, or the reason it is off, as its
 * detail line, never as hover text. "Show Other Farms" is also off, and says so, when the server sends no other farms
 * (a privacy switch).
 */
public final class OptionsPage implements TablePage {
	private static final int SPEED = 0;
	private static final int OTHERS = 1;
	private static final int TRACKER = 2;
	private static final int NEARBY = 3;
	private static final int PROTECT = 4;
	private static final int HOLOGRAM = 5;
	private static final int DARK_THEME = 6;
	private static final int STORAGE_ALERT = 7;
	private static final int COOP = 8;
	private static final int CARDS = 9;

	private final PageContext ui;
	private final FeedbackSection feedback;

	public OptionsPage(PageContext ui, FeedbackForm form) {
		this.ui = ui;
		this.feedback = new FeedbackSection(ui, form);
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		DreamTableScreenHandler handler = ui.handler();
		Text speed = Text.translatable("gui.the_dream_table.with_eta", SpeedPage.chosen(handler),
				Text.translatable("gui.the_dream_table.pace_share", BuildPace.percent(handler.getPace())));
		ui.cardAt("speed", context, ItemStack.EMPTY, Text.translatable("gui.the_dream_table.speed"), speed,
				ui.view().gridCardX(SPEED), ui.view().gridCardY(SPEED), mouseX, mouseY, false, true);
		boolean othersAllowed = handler.otherFarmsAllowed();
		boolean shown = othersAllowed && ClientSettings.showOtherFarms();
		Text others = Text.translatable(shown ? "gui.the_dream_table.show_others_on" : "gui.the_dream_table.show_others_off");
		if (othersAllowed) {
			ui.cardAt("show_other_farms", context, ItemStack.EMPTY, others,
					ui.view().gridCardX(OTHERS), ui.view().gridCardY(OTHERS), mouseX, mouseY, shown, true);
		} else {
			ui.cardAt("show_other_farms", context, ItemStack.EMPTY, others,
					Text.translatable("gui.the_dream_table.show_others_off_server"),
					ui.view().gridCardX(OTHERS), ui.view().gridCardY(OTHERS), mouseX, mouseY, false, false);
		}
		boolean tracker = ClientSettings.showTrackedFarm();
		ui.cardAt("show_tracked_farm", context, ItemStack.EMPTY,
				Text.translatable(tracker ? "gui.the_dream_table.show_tracker_on" : "gui.the_dream_table.show_tracker_off"),
				ui.view().gridCardX(TRACKER), ui.view().gridCardY(TRACKER), mouseX, mouseY, tracker, true);
		boolean serverAllows = handler.nearbyDeliveryAllowed();
		boolean nearby = serverAllows && ClientSettings.deliverFromNearby();
		ui.cardAt("deliver_nearby", context, ItemStack.EMPTY,
				Text.translatable(nearby ? "gui.the_dream_table.deliver_nearby_on" : "gui.the_dream_table.deliver_nearby_off"),
				Text.translatable(serverAllows ? "gui.the_dream_table.deliver_nearby_hint" : "gui.the_dream_table.deliver_nearby_off_server"),
				ui.view().gridCardX(NEARBY), ui.view().gridCardY(NEARBY), mouseX, mouseY, nearby, serverAllows);
		int protection = handler.farmProtection();
		boolean protecting = protection == DreamTableScreenHandler.PROTECTION_ON;
		boolean protectionAllowed = protection != DreamTableScreenHandler.PROTECTION_OFF_SERVER;
		ui.cardAt("protect_farms", context, ItemStack.EMPTY,
				Text.translatable(protecting ? "gui.the_dream_table.protect_farms_on" : "gui.the_dream_table.protect_farms_off"),
				Text.translatable(protectionAllowed ? "gui.the_dream_table.protect_farms_hint" : "gui.the_dream_table.protect_farms_off_server"),
				ui.view().gridCardX(PROTECT), ui.view().gridCardY(PROTECT), mouseX, mouseY, protecting, protectionAllowed);
		int level = ClientSettings.hologramLevel();
		ui.cardAt("hologram_level", context, ItemStack.EMPTY, Text.translatable("gui.the_dream_table.hologram_level_" + level),
				Text.translatable("gui.the_dream_table.hologram_level_hint"),
				ui.view().gridCardX(HOLOGRAM), ui.view().gridCardY(HOLOGRAM), mouseX, mouseY, level == 0, true);
		boolean dark = ClientSettings.darkTheme();
		ui.cardAt("dark_theme", context, ItemStack.EMPTY,
				Text.translatable(dark ? "gui.the_dream_table.dark_theme_on" : "gui.the_dream_table.dark_theme_off"),
				Text.translatable("gui.the_dream_table.dark_theme_hint"),
				ui.view().gridCardX(DARK_THEME), ui.view().gridCardY(DARK_THEME), CARD_WIDTH, mouseX, mouseY, dark, true);
		int alertThreshold = handler.storageAlertThreshold();
		Text alertTitle = alertThreshold <= 0
				? Text.translatable("gui.the_dream_table.storage_alert_off")
				: Text.translatable("gui.the_dream_table.storage_alert_on", alertThreshold);
		ui.cardAt("storage_alert", context, ItemStack.EMPTY, alertTitle,
				Text.translatable("gui.the_dream_table.storage_alert_hint"),
				ui.view().gridCardX(STORAGE_ALERT), ui.view().gridCardY(STORAGE_ALERT), CARD_WIDTH, mouseX, mouseY, alertThreshold > 0, true);
		boolean coopAllowed = handler.trustedPlayersAllowed();
		if (coopAllowed) {
			CoopView.ensure(handler.getTablePos());
		}
		int trustedCount = CoopView.trusted().size();
		Text coopDetail;
		if (!coopAllowed) {
			coopDetail = Text.translatable("gui.the_dream_table.coop_off_server");
		} else if (CoopView.received(handler.getTablePos())) {
			coopDetail = trustedCount == 1
					? Text.translatable("gui.the_dream_table.coop_card_count_one")
					: Text.translatable("gui.the_dream_table.coop_card_count", trustedCount);
		} else {
			coopDetail = Text.translatable("gui.the_dream_table.coop_card_hint");
		}
		ui.cardAt("coop_trusted", context, ItemStack.EMPTY, Text.translatable("gui.the_dream_table.coop_title"),
				coopDetail, ui.view().gridCardX(COOP), ui.view().gridCardY(COOP), lastWidth(COOP), mouseX, mouseY, coopAllowed && trustedCount > 0, coopAllowed);
		feedback.draw(context, mouseX, mouseY, sectionTop());
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		if (ui.cardHit(mouseX, mouseY, ui.view().gridCardX(SPEED), ui.view().gridCardY(SPEED))) {
			ui.go(DreamTableScreenHandler.PAGE_SPEED, DreamTableScreenHandler.BUTTON_SPEED_OPEN);
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().gridCardX(OTHERS), ui.view().gridCardY(OTHERS))) {
			if (!ui.handler().otherFarmsAllowed()) {
				ui.message("gui.the_dream_table.show_others_off_server");
				return true;
			}
			OtherFarms.setShown(!ClientSettings.showOtherFarms());
			ui.actions().click();
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().gridCardX(TRACKER), ui.view().gridCardY(TRACKER))) {
			ClientSettings.setShowTrackedFarm(!ClientSettings.showTrackedFarm());
			ui.actions().click();
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().gridCardX(NEARBY), ui.view().gridCardY(NEARBY))) {
			if (!ui.handler().nearbyDeliveryAllowed()) {
				ui.message("gui.the_dream_table.deliver_nearby_off_server");
				return true;
			}
			ClientSettings.setDeliverFromNearby(!ClientSettings.deliverFromNearby());
			ui.actions().click();
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().gridCardX(PROTECT), ui.view().gridCardY(PROTECT))) {
			if (ui.handler().farmProtection() == DreamTableScreenHandler.PROTECTION_OFF_SERVER) {
				ui.message("gui.the_dream_table.protect_farms_off_server");
				return true;
			}
			ui.actions().press(DreamTableScreenHandler.BUTTON_PROTECT_FARMS);
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().gridCardX(HOLOGRAM), ui.view().gridCardY(HOLOGRAM))) {
			ClientSettings.setHologramLevel(ClientSettings.hologramLevel() + 1);
			ui.actions().click();
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().gridCardX(DARK_THEME), ui.view().gridCardY(DARK_THEME), CARD_WIDTH)) {
			ClientSettings.setDarkTheme(!ClientSettings.darkTheme());
			ui.actions().click();
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().gridCardX(STORAGE_ALERT), ui.view().gridCardY(STORAGE_ALERT), CARD_WIDTH)) {
			ui.actions().press(DreamTableScreenHandler.BUTTON_STORAGE_ALERT);
			return true;
		}
		if (ui.cardHit(mouseX, mouseY, ui.view().gridCardX(COOP), ui.view().gridCardY(COOP), lastWidth(COOP))) {
			if (!ui.handler().trustedPlayersAllowed()) {
				ui.message("gui.the_dream_table.coop_off_server");
				return true;
			}
			ui.go(DreamTableScreenHandler.PAGE_COOP, DreamTableScreenHandler.BUTTON_COOP_OPEN);
			return true;
		}
		return feedback.click(mouseX, mouseY, sectionTop());
	}

	/** The last card, left alone on its row in wide mode, spans both columns as on the other pages. */
	private int lastWidth(int index) {
		return index == CARDS - 1 && index % ui.view().columnCount() == 0 ? ui.view().flowWidth() : CARD_WIDTH;
	}

	@Override
	public int contentHeight() {
		return ui.view().gridContentHeight(CARDS) + CARD_GAP + feedback.height();
	}

	/** The top of the feedback section: the row after the last row of the card grid, one gap below it. */
	private int sectionTop() {
		int columns = ui.view().columnCount();
		return ui.view().cardY((CARDS + columns - 1) / columns);
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.options");
	}

}
