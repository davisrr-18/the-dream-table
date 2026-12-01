package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.farm.FarmListing;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.network.FarmDetailsPayload;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.AlertText;
import com.davisr.thedreamtable.screen.page.FarmPage;
import com.davisr.thedreamtable.screen.page.LoadedFarmsPage;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.ProjectState;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.Rounded;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Locale;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Preview 13 (one finished farm): the favorite star in the header, the picture beside its state, the farm's switches and
 * actions, then its storage and production. Every action and reason is {@link FarmPage}'s.
 */
public final class FarmView extends DesignPage {
	static final int PICTURE = 150;
	static final int INFO_X = LEFT + PICTURE + 14;
	static final int ROW_HEIGHT = 38;
	static final int ROW_GAP = 6;
	private static final int LINE = 15;

	private final FarmPage rules;
	/** The body's height as last drawn: it depends on wrapped texts and what the server has sent. */
	private int height = PICTURE;
	private int y;

	public FarmView(PageContext ui, DesignPages pages) {
		super(ui);
		rules = new FarmPage(ui);
	}

	@Override
	protected Text title() {
		FarmLoader.Entry farm = rules.farm();
		return farm == null ? Text.translatable("gui.the_dream_table.my_farms") : LoadedFarmsPage.name(farm);
	}

	static UiRect star() {
		return new UiRect(RIGHT - HEADER_HEIGHT, HEADER_Y, HEADER_HEIGHT, HEADER_HEIGHT);
	}

	@Override
	protected void headerRight(Canvas canvas) {
		FarmLoader.Entry farm = rules.farm();
		if (farm == null) {
			return;
		}
		UiRect star = star();
		Text label = Text.translatable(farm.favorite() ? "gui.the_dream_table.unfavorite" : "gui.the_dream_table.favorite");
		boolean hovered = region("favorite", label, star, true, () -> {
			ui.actions().click();
			rules.favorite(farm);
		});
		canvas.card(star.x(), star.y(), star.width(), star.height(), 6, hovered ? CARD_FILL_HOVER : CARD_FILL, hovered ? BLUE : EDGE);
		canvas.text(Text.literal("★"), Face.HERO, star.x() + 16, star.y() + 16, 24, farm.favorite() ? WARNING : TRACK, Align.CENTER);
		ring(canvas, "favorite", star);
	}

	@Override
	protected void body(Canvas canvas) {
		LoadedFarmsView.ensure();
		FarmLoader.Entry farm = rules.farm();
		y = BODY_Y;
		if (farm == null) {
			text(canvas, Text.translatable(LoadedFarmsView.received() ? "gui.the_dream_table.farm_gone" : "gui.the_dream_table.loaded_waiting"), LEFT, WIDTH, HINT);
			height = y - BODY_Y;
			return;
		}
		LoadedFarmsView.ensureDetails();
		rules.syncAlerts(farm);
		FarmDetailsPayload details = LoadedFarmsView.details();
		summary(canvas, farm, details);
		rows(canvas, farm, details);
		if (details != null) {
			storage(canvas, details);
		}
		height = y - BODY_Y;
	}

	/** The picture and, beside it, the state, how full the storage is, where the farm is, what is missing and its alerts. */
	private void summary(Canvas canvas, FarmLoader.Entry farm, FarmDetailsPayload details) {
		Rounded.box(canvas.context(), LEFT, BODY_Y, PICTURE, PICTURE, 7, PANEL, EDGE);
		canvas.farm(farm.farmId(), LEFT + 10, BODY_Y + 10, PICTURE - 20);
		int width = RIGHT - INFO_X;
		Text state = farm.available() ? LoadedFarmsPage.state(farm) : FarmPage.summaryText(farm, LoadedFarmsView.viewer());
		y = BODY_Y + 4;
		y += paragraph(canvas, state, Face.NAME, INFO_X, y, width, 19, BLUE) + 4;
		if (details != null && details.loaded() && details.capacity() > 0) {
			bar(canvas, INFO_X, y, width, 7, (float) details.stored() / details.capacity());
			y += 15;
		}
		int away = FarmListing.blocksAway(farm, LoadedFarmsView.viewer());
		Text dimension = LoadedFarmsPage.dimension(farm.dimension());
		Text where = Text.translatable("gui.the_dream_table.farm_at", farm.where().getX(), farm.where().getY(), farm.where().getZ(), dimension);
		text(canvas, away < 0 ? where : Text.translatable("gui.the_dream_table.joined", Text.translatable("gui.the_dream_table.blocks_away", away), where),
				INFO_X, width, HINT);
		if (details != null && farm.available()) {
			text(canvas, FarmPage.condition(details), INFO_X, width, details.missing() > 0 ? ERROR : HINT);
		}
		for (Text alert : AlertText.lines(farm, LoadedFarmsView.alerts())) {
			text(canvas, alert, INFO_X, width, ERROR);
		}
		y = Math.max(y, BODY_Y + PICTURE) + 10;
	}

	private void rows(Canvas canvas, FarmLoader.Entry farm, FarmDetailsPayload details) {
		Text keepReason = FarmPage.keepLoadedReason(LoadedFarmsView.limit(), farm.loaded(), farm.ownerQuotaFull());
		row(canvas, "keep_loaded", Text.translatable("gui.the_dream_table.keep_loaded"), farm.loaded(), keepReason, keepReason == null,
				() -> rules.keepLoaded(farm));
		row(canvas, "track", Text.translatable("gui.the_dream_table.track"), farm.tracked(), null, true, () -> {
			ui.actions().click();
			rules.track(farm);
		});
		if (farm.available()) {
			boolean busy = ProjectState.locked(ui.handler());
			Text reason = FarmPage.repairReason(busy, farm.missing());
			// A busy table keeps Repair clickable, so the click says what to do.
			row(canvas, "repair", FarmPage.repairLabel(farm), null, reason, farm.missing() != 0, () -> rules.repair(farm));
			if (details != null && !rules.confirming(farm)) {
				items(canvas, details.needs(), details.needCounts(), "gui.the_dream_table.item_needed");
			}
		}
		if (FarmInfo.hasInfo(FarmPage.infoId(farm))) {
			row(canvas, "info", Text.translatable("gui.the_dream_table.info_button"), null, null, true, rules::help);
		}
		Text last = Text.translatable(!farm.available() ? "gui.the_dream_table.forget"
				: rules.confirming(farm) ? "gui.the_dream_table.confirm_take_down" : "gui.the_dream_table.take_down");
		button(canvas, "take_down", last, new UiRect(LEFT, y + 4, WIDTH, 40), Style.DANGER, true, () -> rules.takeDown(farm));
		y += 52;
		if (farm.available() && rules.confirming(farm)) {
			text(canvas, FarmPage.takeDownWarning(farm), LEFT, WIDTH, NAME);
			text(canvas, Text.translatable("gui.the_dream_table.take_down_returns"), LEFT, WIDTH, HINT);
		}
	}

	private void storage(Canvas canvas, FarmDetailsPayload details) {
		y += 4;
		text(canvas, FarmPage.storageText(details), LEFT, WIDTH, NAME);
		items(canvas, details.items(), details.counts(), "gui.the_dream_table.item_stored");
		text(canvas, FarmPage.infoText(details), LEFT, WIDTH, HINT);
		Text production = FarmPage.productionText(details);
		if (production != null) {
			text(canvas, production, LEFT, WIDTH, NAME);
			items(canvas, FarmPage.productionItems(details), details.perHour(), "gui.the_dream_table.item_per_hour");
		}
	}

	private void text(Canvas canvas, Text text, int x, int width, int color) {
		y += paragraph(canvas, text, Face.STATUS, x, y, width, LINE, color);
	}

	/** A switch or action row; {@code reason}, when not null, is told under it. */
	private void row(Canvas canvas, String key, Text label, Boolean on, Text reason, boolean enabled, Runnable action) {
		dotRow(canvas, key, label, new UiRect(LEFT, y, WIDTH, ROW_HEIGHT), on, enabled, action);
		y += ROW_HEIGHT;
		if (reason != null) {
			y += 2;
			text(canvas, reason, LEFT + 6, WIDTH - 12, HINT);
		}
		y += ROW_GAP;
	}

	/** Item icons with short counts under them; hovering one names it and gives the exact count under {@code countKey}. */
	private void items(Canvas canvas, List<String> items, List<Integer> counts, String countKey) {
		// The tooltip's hit area is the vanilla 16 GUI pixels, so the icon is drawn that size.
		int size = Math.round(16 / layout().scale());
		int pitch = size + 14;
		int columns = WIDTH / pitch;
		int shown = 0;
		for (int index = 0; index < items.size(); index++) {
			Identifier id = Identifier.tryParse(items.get(index));
			if (id == null || !Registries.ITEM.containsId(id)) {
				continue;
			}
			int x = LEFT + shown % columns * pitch;
			int top = y + shown / columns * (size + 20);
			ItemStack stack = new ItemStack(Registries.ITEM.get(id));
			canvas.item(stack, x, top, size);
			canvas.text(Text.literal(FarmPage.shortCount(counts.get(index))), Face.STATE, x + size / 2, top + size + 8, pitch - 2, HINT, Align.CENTER);
			UiRect screen = onScreen(new UiRect(x, top, size, size));
			ui.hoverItem(stack, Text.translatable(countKey, String.format(Locale.ROOT, "%,d", counts.get(index))).formatted(Formatting.GRAY),
					screen.x(), screen.y(), mouseX, mouseY);
			shown++;
		}
		if (shown > 0) {
			y += (shown + columns - 1) / columns * (size + 20) + 4;
		}
	}

	@Override
	protected int bodyHeight() {
		return height;
	}
}
