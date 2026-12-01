package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.ProjectState;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.Rounded;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Preview 5 (Build queue): the queued farms in building order, each a numbered row with its icon, name and state, then
 * the buttons that start the queue or drop it. The rows only inform; neither button holds items, so neither can lose any.
 */
public final class QueueView extends DesignPage {
	static final int ROW_HEIGHT = 44;
	static final int ROW_GAP = 6;
	static final int BUTTON_HEIGHT = 36;

	public QueueView(PageContext ui, DesignPages pages) {
		super(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.tab.queue");
	}

	static UiRect row(int index) {
		return new UiRect(LEFT, BODY_Y + index * (ROW_HEIGHT + ROW_GAP), WIDTH, ROW_HEIGHT);
	}

	/** The buttons stand under the last row, or under the empty note. */
	static int buttonsY(int queued) {
		return row(Math.max(1, queued)).y() + 6;
	}

	@Override
	protected void body(Canvas canvas) {
		List<String> queued = ui.handler().getQueuedFarms();
		if (queued.isEmpty()) {
			canvas.text(Text.translatable("gui.the_dream_table.queue_none"), Face.STATUS, (LEFT + RIGHT) / 2, BODY_Y + 22, WIDTH, HINT, Align.CENTER);
		}
		for (int index = 0; index < queued.size(); index++) {
			UiRect row = row(index);
			String farm = queued.get(index);
			canvas.card(row.x(), row.y(), row.width(), row.height(), 6, CARD_FILL, EDGE);
			Rounded.fill(canvas.context(), row.x() + 8, row.y() + 8, 28, 28, 5, PANEL);
			canvas.text(Text.literal(Integer.toString(index + 1)), Face.NUMBER, row.x() + 22, row.y() + 22, 24, NAME, Align.CENTER);
			canvas.item(icon(farm), row.x() + 46, row.y() + 12, 20);
			canvas.text(SessionQueue.name(farm), Face.QUEUE, row.x() + 76, row.y() + 22, WIDTH - 200, NAME, Align.LEFT);
			canvas.text(Text.translatable(index == 0 ? "gui.the_dream_table.queue_entry_next" : "gui.the_dream_table.queue_entry_waiting"),
					Face.STATE, row.right() - 14, row.y() + 22, 100, index == 0 ? BLUE : HINT, Align.RIGHT);
		}
		int y = buttonsY(queued.size());
		int half = (WIDTH - 10) / 2;
		boolean any = !queued.isEmpty();
		button(canvas, "queue_start", Text.translatable("gui.the_dream_table.queue_start"), new UiRect(LEFT, y, half, BUTTON_HEIGHT),
				Style.PRIMARY, any && !ProjectState.locked(ui.handler()), () -> ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_START));
		button(canvas, "queue_clear", Text.translatable("gui.the_dream_table.queue_clear"), new UiRect(RIGHT - half, y, half, BUTTON_HEIGHT),
				Style.DANGER, any, () -> ui.actions().press(DreamTableScreenHandler.BUTTON_QUEUE_CLEAR));
	}

	private static ItemStack icon(String farm) {
		return FarmOptions.byId(farm).map(option -> option.icon().getDefaultStack()).orElseGet(() -> new ItemStack(Items.STRUCTURE_BLOCK));
	}

	@Override
	protected int bodyHeight() {
		return buttonsY(ui.handler().getQueuedFarms().size()) + BUTTON_HEIGHT - BODY_Y;
	}
}
