package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.ClientSettings;
import com.davisr.thedreamtable.client.OtherFarms;
import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.FeedbackForm;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * The options, one row each: Build Speed, which opens {@link SpeedPage}; the "Show Other Farms", tracker and "Deliver
 * from Nearby" switches, kept on this player's computer; the "Protect My Builds" switch, which the server keeps because
 * it enforces it; and the feedback section. Each row shows its whole description, or the reason it is off, never as
 * hover text. "Show Other Farms" is also off, and says so, when the server sends no other farms (a privacy switch).
 */
public final class OptionsPage implements TablePage {
	private final PageContext ui;
	private final FeedbackSection feedback;

	public OptionsPage(PageContext ui, FeedbackForm form) {
		this.ui = ui;
		this.feedback = new FeedbackSection(ui, form);
	}

	/** One row: what it shows, whether it answers clicks, and what a click does. */
	private record Row(String key, Item icon, String name, Text detail, String state, boolean on, boolean enabled, Runnable click) {
	}

	private List<Row> rows() {
		DreamTableScreenHandler handler = ui.handler();
		Text speed = Text.translatable("gui.the_dream_table.with_eta", SpeedPage.chosen(handler),
				Text.translatable("gui.the_dream_table.pace_share", BuildPace.percent(handler.getPace())));
		boolean othersAllowed = handler.otherFarmsAllowed();
		boolean tracker = ClientSettings.showTrackedFarm();
		boolean nearbyAllowed = handler.nearbyDeliveryAllowed();
		int protection = handler.farmProtection();
		boolean protectionAllowed = protection != DreamTableScreenHandler.PROTECTION_OFF_SERVER;
		return List.of(
				new Row("speed", Items.CLOCK, "speed", speed, "change", false, true,
						() -> ui.go(DreamTableScreenHandler.PAGE_SPEED, DreamTableScreenHandler.BUTTON_SPEED_OPEN)),
				toggle("show_other_farms", Items.SPYGLASS, "show_others", othersAllowed && ClientSettings.showOtherFarms(),
						othersAllowed, "", "show_others_off_server", () -> {
							OtherFarms.setShown(!ClientSettings.showOtherFarms());
							ui.actions().click();
						}),
				toggle("show_tracked_farm", Items.COMPASS, "show_tracker", tracker, true, "", "", () -> {
					ClientSettings.setShowTrackedFarm(!tracker);
					ui.actions().click();
				}),
				toggle("deliver_nearby", Items.CHEST, "deliver_nearby", nearbyAllowed && ClientSettings.deliverFromNearby(),
						nearbyAllowed, "deliver_nearby_hint", "deliver_nearby_off_server", () -> {
							ClientSettings.setDeliverFromNearby(!ClientSettings.deliverFromNearby());
							ui.actions().click();
						}),
				toggle("protect_farms", Items.SHIELD, "protect_farms", protection == DreamTableScreenHandler.PROTECTION_ON,
						protectionAllowed, "protect_farms_hint", "protect_farms_off_server",
						() -> ui.actions().press(DreamTableScreenHandler.BUTTON_PROTECT_FARMS)));
	}

	/** An On/Off row; while the server turns it off, it says why and a click repeats the reason. */
	private Row toggle(String key, Item icon, String name, boolean on, boolean allowed, String hint, String reason, Runnable click) {
		String detail = allowed ? hint : reason;
		return new Row(key, icon, name, detail.isEmpty() ? Text.empty() : Text.translatable("gui.the_dream_table." + detail),
				on ? "on" : "off", on, allowed, allowed ? click : () -> ui.message("gui.the_dream_table." + reason));
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		int y = ui.view().cardY(0);
		for (Row row : rows()) {
			ui.settingAt(row.key(), context, new ItemStack(row.icon()), Text.translatable("gui.the_dream_table." + row.name()), row.detail(),
					Text.translatable("gui.the_dream_table." + row.state()), row.on(), y, mouseX, mouseY, row.enabled());
			y += height(row) + CARD_GAP;
		}
		feedback.draw(context, mouseX, mouseY, y);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		int y = ui.view().cardY(0);
		for (Row row : rows()) {
			if (ui.view().hit(mouseX, mouseY, ui.view().flowX(), y, ui.view().flowWidth(), height(row))) {
				row.click().run();
				return true;
			}
			y += height(row) + CARD_GAP;
		}
		return feedback.click(mouseX, mouseY, y);
	}

	private int height(Row row) {
		return ui.painter().rowHeight(row.detail(), ui.view().flowWidth());
	}

	/** The height of the option rows and the gap under each. */
	private int rowsHeight() {
		return rows().stream().mapToInt(row -> height(row) + CARD_GAP).sum();
	}

	@Override
	public int contentHeight() {
		return PAD + rowsHeight() + feedback.height() + 6;
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.options");
	}

}
