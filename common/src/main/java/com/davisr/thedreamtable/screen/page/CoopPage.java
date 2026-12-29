package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.client.CoopView;
import com.davisr.thedreamtable.network.CoopStatePayload;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Co-op management under Settings -> Trusted Players: view who you trust, add or remove teammates, see who trusts you,
 * and deliver materials to active trusted-friend builds at this Dream Table.
 */
public final class CoopPage implements TablePage {
	private static final int LINE_HEIGHT = 10;
	private static final int HEADING_HEIGHT = 14;
	private static final int SECTION_GAP = 8;

	private final PageContext ui;

	public CoopPage(PageContext ui) {
		this.ui = ui;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		BlockPos table = ui.handler().getTablePos();
		boolean allowed = ui.handler().trustedPlayersAllowed();
		if (allowed) {
			CoopView.ensure(table);
		}
		int x = ui.view().flowX();
		int width = ui.view().flowWidth();
		int y = ui.view().cardY(0);

		if (!allowed || !CoopView.enabled()) {
			y = drawWrapped(context, Text.translatable("gui.the_dream_table.coop_off_server"), x, y, width, ERROR);
			ui.buttonAt("coop_back", context, Text.translatable("gui.the_dream_table.back"),
					x, y + SECTION_GAP, width, mouseX, mouseY, true, false);
			return;
		}
		y = drawWrapped(context, Text.translatable("gui.the_dream_table.coop_intro"), x, y, width, HINT);
		y += SECTION_GAP;

		if (!CoopView.received(table)) {
			y = drawWrapped(context, Text.translatable("gui.the_dream_table.loaded_waiting"), x, y, width, HINT);
			ui.buttonAt("coop_back", context, Text.translatable("gui.the_dream_table.back"),
					x, y + SECTION_GAP, width, mouseX, mouseY, true, false);
			return;
		}

		List<CoopStatePayload.HelperProject> projects = CoopView.projectsFor(table);
		if (!projects.isEmpty()) {
			ui.painter().fitted(context, Text.translatable("gui.the_dream_table.coop_deliver_heading"), x, y + 3, width, ACCENT, false);
			y += HEADING_HEIGHT;
			for (CoopStatePayload.HelperProject project : projects) {
				Text title = Text.translatable("gui.the_dream_table.coop_project_title", project.ownerName(), SessionQueue.name(project.farmId()));
				Text detail = Text.translatable("gui.the_dream_table.coop_project_detail", project.remainingItems());
				ui.cardAt("coop.deliver." + project.ownerUuid(), context, FarmCards.icon(project.farmId()), null,
						FarmCards.animalGroup(project.farmId(), null), title, detail, x, y, width, mouseX, mouseY, false, true);
				y += CARD_HEIGHT + CARD_GAP;
			}
			y += SECTION_GAP - CARD_GAP;
		}

		ui.painter().fitted(context, Text.translatable("gui.the_dream_table.coop_trusted_heading"), x, y + 3, width, ACCENT, false);
		y += HEADING_HEIGHT;
		List<CoopStatePayload.PlayerEntry> trusted = CoopView.trusted();
		if (trusted.isEmpty()) {
			y = drawWrapped(context, Text.translatable("gui.the_dream_table.coop_trusted_empty"), x, y, width, HINT);
		} else {
			for (CoopStatePayload.PlayerEntry entry : trusted) {
				ui.buttonAt("coop.untrust." + entry.uuid(), context,
						Text.translatable("gui.the_dream_table.coop_remove_button", entry.name()),
						Text.translatable("gui.the_dream_table.coop_remove_hint"),
						x, y, width, mouseX, mouseY, true, true);
				y += BUTTON_HEIGHT + BUTTON_GAP;
			}
		}
		y += SECTION_GAP;

		ui.painter().fitted(context, Text.translatable("gui.the_dream_table.coop_online_heading"), x, y + 3, width, ACCENT, false);
		y += HEADING_HEIGHT;
		List<CoopStatePayload.PlayerEntry> online = CoopView.online();
		if (online.isEmpty()) {
			y = drawWrapped(context, Text.translatable("gui.the_dream_table.coop_online_empty"), x, y, width, HINT);
		} else {
			for (CoopStatePayload.PlayerEntry entry : online) {
				ui.buttonAt("coop.trust." + entry.uuid(), context,
						Text.translatable("gui.the_dream_table.coop_add_button", entry.name()),
						Text.translatable("gui.the_dream_table.coop_add_hint"),
						x, y, width, mouseX, mouseY, true, false);
				y += BUTTON_HEIGHT + BUTTON_GAP;
			}
		}
		y += SECTION_GAP;

		List<String> trustingYou = CoopView.trustingYou();
		if (!trustingYou.isEmpty()) {
			ui.painter().fitted(context, Text.translatable("gui.the_dream_table.coop_trusting_you_heading"), x, y + 3, width, ACCENT, false);
			y += HEADING_HEIGHT;
			y = drawWrapped(context, Text.literal(String.join(", ", trustingYou)), x, y, width, NAME);
			y += SECTION_GAP;
		}

		ui.buttonAt("coop_back", context, Text.translatable("gui.the_dream_table.back"),
				x, y, width, mouseX, mouseY, true, false);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		BlockPos table = ui.handler().getTablePos();
		boolean allowed = ui.handler().trustedPlayersAllowed();
		int x = ui.view().flowX();
		int width = ui.view().flowWidth();
		int y = ui.view().cardY(0);

		if (!allowed || !CoopView.enabled()) {
			y += wrappedHeight(Text.translatable("gui.the_dream_table.coop_off_server"), width);
			if (ui.buttonHit(mouseX, mouseY, x, y + SECTION_GAP, width)) {
				ui.go(DreamTableScreenHandler.PAGE_OPTIONS, DreamTableScreenHandler.BUTTON_COOP_BACK);
				return true;
			}
			return false;
		}
		y += wrappedHeight(Text.translatable("gui.the_dream_table.coop_intro"), width) + SECTION_GAP;
		if (!CoopView.received(table)) {
			y += wrappedHeight(Text.translatable("gui.the_dream_table.loaded_waiting"), width);
			if (ui.buttonHit(mouseX, mouseY, x, y + SECTION_GAP, width)) {
				ui.go(DreamTableScreenHandler.PAGE_OPTIONS, DreamTableScreenHandler.BUTTON_COOP_BACK);
				return true;
			}
			return false;
		}

		List<CoopStatePayload.HelperProject> projects = CoopView.projectsFor(table);
		if (!projects.isEmpty()) {
			y += HEADING_HEIGHT;
			for (CoopStatePayload.HelperProject project : projects) {
				if (ui.cardHit(mouseX, mouseY, x, y, width)) {
					CoopView.deliver(table, project.ownerUuid());
					ui.actions().click();
					return true;
				}
				y += CARD_HEIGHT + CARD_GAP;
			}
			y += SECTION_GAP - CARD_GAP;
		}

		y += HEADING_HEIGHT;
		List<CoopStatePayload.PlayerEntry> trusted = CoopView.trusted();
		if (trusted.isEmpty()) {
			y += wrappedHeight(Text.translatable("gui.the_dream_table.coop_trusted_empty"), width);
		} else {
			for (CoopStatePayload.PlayerEntry entry : trusted) {
				if (ui.buttonHit(mouseX, mouseY, x, y, width)) {
					CoopView.setTrust(table, entry.uuid(), false);
					ui.actions().click();
					return true;
				}
				y += BUTTON_HEIGHT + BUTTON_GAP;
			}
		}
		y += SECTION_GAP;

		y += HEADING_HEIGHT;
		List<CoopStatePayload.PlayerEntry> online = CoopView.online();
		if (online.isEmpty()) {
			y += wrappedHeight(Text.translatable("gui.the_dream_table.coop_online_empty"), width);
		} else {
			for (CoopStatePayload.PlayerEntry entry : online) {
				if (ui.buttonHit(mouseX, mouseY, x, y, width)) {
					CoopView.setTrust(table, entry.uuid(), true);
					ui.actions().click();
					return true;
				}
				y += BUTTON_HEIGHT + BUTTON_GAP;
			}
		}
		y += SECTION_GAP;

		List<String> trustingYou = CoopView.trustingYou();
		if (!trustingYou.isEmpty()) {
			y += HEADING_HEIGHT + wrappedHeight(Text.literal(String.join(", ", trustingYou)), width) + SECTION_GAP;
		}

		if (ui.buttonHit(mouseX, mouseY, x, y, width)) {
			ui.go(DreamTableScreenHandler.PAGE_OPTIONS, DreamTableScreenHandler.BUTTON_COOP_BACK);
			return true;
		}
		return false;
	}

	@Override
	public int contentHeight() {
		BlockPos table = ui.handler().getTablePos();
		boolean allowed = ui.handler().trustedPlayersAllowed();
		int width = ui.view().flowWidth();
		int y = 0;
		if (!allowed || !CoopView.enabled()) {
			y += wrappedHeight(Text.translatable("gui.the_dream_table.coop_off_server"), width) + SECTION_GAP;
			return PAD + y + BUTTON_HEIGHT + 8;
		}
		y += wrappedHeight(Text.translatable("gui.the_dream_table.coop_intro"), width) + SECTION_GAP;
		if (!CoopView.received(table)) {
			y += wrappedHeight(Text.translatable("gui.the_dream_table.loaded_waiting"), width) + SECTION_GAP;
			return PAD + y + BUTTON_HEIGHT + 8;
		}
		List<CoopStatePayload.HelperProject> projects = CoopView.projectsFor(table);
		if (!projects.isEmpty()) {
			y += HEADING_HEIGHT + projects.size() * (CARD_HEIGHT + CARD_GAP) + SECTION_GAP - CARD_GAP;
		}
		y += HEADING_HEIGHT;
		List<CoopStatePayload.PlayerEntry> trusted = CoopView.trusted();
		y += trusted.isEmpty() ? wrappedHeight(Text.translatable("gui.the_dream_table.coop_trusted_empty"), width)
				: trusted.size() * (BUTTON_HEIGHT + BUTTON_GAP);
		y += SECTION_GAP;

		y += HEADING_HEIGHT;
		List<CoopStatePayload.PlayerEntry> online = CoopView.online();
		y += online.isEmpty() ? wrappedHeight(Text.translatable("gui.the_dream_table.coop_online_empty"), width)
				: online.size() * (BUTTON_HEIGHT + BUTTON_GAP);
		y += SECTION_GAP;

		List<String> trustingYou = CoopView.trustingYou();
		if (!trustingYou.isEmpty()) {
			y += HEADING_HEIGHT + wrappedHeight(Text.literal(String.join(", ", trustingYou)), width) + SECTION_GAP;
		}
		return PAD + y + BUTTON_HEIGHT + 8;
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.coop_title");
	}

	private int drawWrapped(DrawContext context, Text text, int x, int y, int width, int color) {
		for (OrderedText line : ui.painter().text().wrapLines(text, width)) {
			context.drawText(ui.painter().text(), line, x, y, color, false);
			y += LINE_HEIGHT;
		}
		return y;
	}

	private int wrappedHeight(Text text, int width) {
		return Math.max(1, ui.painter().text().wrapLines(text, width).size()) * LINE_HEIGHT;
	}
}
