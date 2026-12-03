package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;

/**
 * How a built-in farm works, when it works, what it produces and some tips, from the language files ({@link FarmInfo}).
 * Opened from the Work page for the selected farm, or from a finished farm's page in My Farms; Back returns to where it
 * was opened. The text wraps to the card width and the viewport scrolls it.
 */
public final class FarmInfoPage implements TablePage {
	private final PageContext ui;
	private final HelpBody body;

	public FarmInfoPage(PageContext ui) {
		this.ui = ui;
		this.body = new HelpBody(ui, this::farm, FarmInfoPage::sections);
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		if (fromMyFarms()) {
			LoadedFarmsView.ensure();
		}
		FarmOption option = FarmOptions.byId(farm()).orElse(null);
		ItemStack icon = option == null ? new ItemStack(Items.STRUCTURE_BLOCK) : option.icon().getDefaultStack();
		Text name = option == null ? Text.literal(farm()) : option.title();
		ui.cardAt("farm", context, icon, name, flowX(), ui.view().cardY(0), ui.view().flowWidth(), mouseX, mouseY, true, true);
		body.draw(context, mouseX, mouseY);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		if (body.backHit(mouseX, mouseY)) {
			if (fromMyFarms()) {
				ui.go(DreamTableScreenHandler.PAGE_FARM, DreamTableScreenHandler.BUTTON_FARM_OPEN);
			} else {
				ui.go(DreamTableScreenHandler.PAGE_WORK, DreamTableScreenHandler.BUTTON_FARM_INFO_BACK);
			}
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

	private boolean fromMyFarms() {
		return ui.handler().getPage() == DreamTableScreenHandler.PAGE_MY_FARM_INFO;
	}

	/** The farm the help is about; empty while My Farms has not listed the opened farm. */
	private String farm() {
		if (!fromMyFarms()) {
			return ui.farm();
		}
		int index = LoadedFarmsView.selectedIndex();
		return index < 0 ? "" : FarmPage.infoId(LoadedFarmsView.farms().get(index));
	}

	private static List<FarmInfoText.Heading> sections(String farm) {
		return FarmInfo.sections(farm).stream().map(block -> new FarmInfoText.Heading(block.section().titleKey(), block.bullets())).toList();
	}

	private int flowX() {
		return ui.view().flowX();
	}
}
