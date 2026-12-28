package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;

/**
 * How It Works on My Schematics: where to save files, which formats and size are read, how a server's list works and
 * why a file is greyed out. The text comes from the language files under {@code gui.the_dream_table.schemes_help}, laid
 * out like a farm's help page and scrolled by the viewport.
 */
public final class SchemesHelpPage implements TablePage {
	private static final String KEY = "gui.the_dream_table.schemes_help.";
	/** In reading order. Each heading is {@code KEY + name}; its bullets, one per line, are under {@code KEY + name + ".text"}. */
	private static final List<String> SECTIONS = List.of("capture", "where", "formats", "server", "greyed", "list");

	private final PageContext ui;
	private final HelpBody body;

	public SchemesHelpPage(PageContext ui) {
		this.ui = ui;
		this.body = new HelpBody(ui, () -> "", unused -> sections());
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		ui.cardAt("schemes", context, new ItemStack(Items.BOOK), Text.translatable("gui.the_dream_table.schemes"), ui.view().flowX(), ui.view().cardY(0), ui.view().flowWidth(), mouseX, mouseY, true, true);
		body.draw(context, mouseX, mouseY);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		if (body.backHit(mouseX, mouseY)) {
			ui.go(DreamTableScreenHandler.PAGE_SCHEMES, DreamTableScreenHandler.BUTTON_SCHEMES_HELP_BACK);
			return true;
		}
		return false;
	}

	@Override
	public int contentHeight() {
		return body.contentHeight();
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.info_page");
	}

	private static List<FarmInfoText.Heading> sections() {
		return SECTIONS.stream().map(name -> new FarmInfoText.Heading(KEY + name, FarmInfo.lines(KEY + name + ".text"))).toList();
	}
}
