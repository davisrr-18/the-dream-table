package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.client.LoadedFarmsView;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.FarmInfoPage;
import com.davisr.thedreamtable.screen.page.FarmInfoText;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.SchemesHelpPage;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.Rounded;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** Preview 3 (How It Works): numbered steps and the picture; built-in farm help, a finished farm's help and My Schematics help. */
public final class HelpView extends DesignPage {
	static final int PICTURE_WIDTH = 220;
	static final int PICTURE_HEIGHT = 230;
	static final int TEXT_X = LEFT + 36;
	static final int TEXT_WIDTH = RIGHT - PICTURE_WIDTH - 16 - TEXT_X;
	private static final int LINE = 15;
	private static final int TITLE_LINE = 19;
	private static final int STEP_GAP = 12;

	/** Reads which farm the help is about, as the compact page does. */
	private final FarmInfoPage farmInfo;

	public HelpView(PageContext ui, DesignPages pages) {
		super(ui);
		farmInfo = new FarmInfoPage(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.info_button");
	}

	private boolean schematics() {
		return ui.handler().getPage() == DreamTableScreenHandler.PAGE_SCHEMES_HELP;
	}

	private List<FarmInfoText.Heading> steps() {
		return schematics() ? SchemesHelpPage.sections() : FarmInfoPage.sections(farmInfo.farm());
	}

	@Override
	protected void body(Canvas canvas) {
		if (ui.handler().getPage() == DreamTableScreenHandler.PAGE_MY_FARM_INFO) {
			LoadedFarmsView.ensure();
		}
		int y = BODY_Y;
		int number = 1;
		for (FarmInfoText.Heading step : steps()) {
			Rounded.fill(canvas.context(), LEFT + 6, y, 20, 20, 10, BLUE);
			canvas.text(Text.literal(Integer.toString(number++)), Face.BUTTON, LEFT + 16, y + 10, 18, TITLE, Align.CENTER);
			y += paragraph(canvas, Text.translatable(step.titleKey()), Face.PANEL, TEXT_X, y, TEXT_WIDTH, TITLE_LINE, NAME);
			for (String line : step.bullets()) {
				y += paragraph(canvas, Text.literal(line), Face.BODY, TEXT_X, y, TEXT_WIDTH, LINE, NAME);
			}
			y += STEP_GAP;
		}
		int left = RIGHT - PICTURE_WIDTH;
		Rounded.box(canvas.context(), left, BODY_Y, PICTURE_WIDTH, PICTURE_HEIGHT, 7, PANEL, EDGE);
		if (schematics()) {
			canvas.item(Items.STRUCTURE_BLOCK.getDefaultStack(), left + 50, BODY_Y + 55, 120);
		} else if (!farmInfo.farm().isEmpty()) {
			canvas.farm(farmInfo.farm(), left + 20, BODY_Y + 25, 180);
		}
	}

	@Override
	protected int bodyHeight() {
		int height = 0;
		for (FarmInfoText.Heading step : steps()) {
			height += Canvas.wrap(Text.translatable(step.titleKey()), Face.PANEL, TEXT_WIDTH, layout()).size() * TITLE_LINE;
			for (String line : step.bullets()) {
				height += Canvas.wrap(Text.literal(line), Face.BODY, TEXT_WIDTH, layout()).size() * LINE;
			}
			height += STEP_GAP;
		}
		return Math.max(PICTURE_HEIGHT, height - STEP_GAP);
	}
}
