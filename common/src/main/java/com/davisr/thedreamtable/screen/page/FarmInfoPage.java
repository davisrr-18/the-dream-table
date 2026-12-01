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

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * How a built-in farm works, when it works, what it produces and some tips, from the language files ({@link FarmInfo}).
 * Opened from the Work page for the selected farm, or from a finished farm's page in My Farms; Back returns to where it
 * was opened. The text wraps to the card width and the viewport scrolls it.
 */
public final class FarmInfoPage implements TablePage {
	private static final int TEXT_GAP = 8;
	private static final String BULLET = "•";

	private final PageContext ui;
	private String laidOutFarm;
	private int laidOutWidth;
	private FarmInfoText.Layout layout = FarmInfoText.Layout.EMPTY;

	public FarmInfoPage(PageContext ui) {
		this.ui = ui;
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
		int textY = textY();
		for (FarmInfoText.Row row : layout().rows()) {
			int y = textY + row.top();
			if (row.bullet()) {
				context.drawText(ui.painter().text(), BULLET, flowX(), y, HINT, false);
			}
			context.drawText(ui.painter().text(), row.text(), flowX() + row.indent(), y, row.color(), false);
		}
		ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"), flowX(), backY(), mouseX, mouseY, true, false);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		if (ui.buttonHit(mouseX, mouseY, flowX(), backY())) {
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
		return backY() - ui.view().cardY(0) + BUTTON_HEIGHT + PAD + 8;
	}

	@Override
	public Text subtitle() {
		return Text.translatable("gui.the_dream_table.info_page");
	}

	/** Wrapped once per farm: the lines are asked for several times per frame. The screen is rebuilt on a language change. */
	private FarmInfoText.Layout layout() {
		String farm = farm();
		int width = ui.view().flowWidth();
		if (!farm.equals(laidOutFarm) || width != laidOutWidth) {
			layout = FarmInfoText.layout(sections(farm), width, (text, wrapWidth) -> ui.painter().text().wrapLines(text, wrapWidth));
			laidOutFarm = farm;
			laidOutWidth = width;
		}
		return layout;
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

	private int textY() {
		return ui.view().cardY(0) + CARD_HEIGHT + TEXT_GAP;
	}

	private int backY() {
		return textY() + layout().height() + TEXT_GAP;
	}

	private int flowX() {
		return ui.view().flowX();
	}
}
