package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.ProjectState;
import com.davisr.thedreamtable.screen.page.WorkPage;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.Rounded;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.text.Text;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Preview 4 (Build): the project's pages in a list at the left; at the right its state, picture and the main button.
 * Building, queueing and discarding are {@link WorkPage}'s own, so both looks follow the same rules.
 */
public final class WorkView extends DesignPage {
	static final int LIST_WIDTH = 190;
	static final int ROW_HEIGHT = 38;
	static final int ROW_GAP = 6;
	static final int RIGHT_X = LEFT + LIST_WIDTH + 14;
	static final int RIGHT_WIDTH = RIGHT - RIGHT_X;
	static final int PICTURE_HEIGHT = 130;
	static final int BUTTON_HEIGHT = 40;
	private static final int LINE = 15;

	private final WorkPage work;

	public WorkView(PageContext ui, DesignPages pages) {
		super(ui);
		work = new WorkPage(ui);
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.work_title", SessionQueue.name(ui.farm()));
	}

	static UiRect row(int index) {
		return new UiRect(LEFT, BODY_Y + index * (ROW_HEIGHT + ROW_GAP), LIST_WIDTH, ROW_HEIGHT);
	}

	@Override
	protected void body(Canvas canvas) {
		int row = 0;
		if (work.showsInfo()) {
			listRow(canvas, row++, "info", Text.translatable("gui.the_dream_table.info_button"), Style.SECONDARY, true,
					() -> ui.go(DreamTableScreenHandler.PAGE_FARM_INFO, DreamTableScreenHandler.BUTTON_FARM_INFO));
		}
		listRow(canvas, row++, "materials", Text.translatable("gui.the_dream_table.materials"), Style.SECONDARY, true,
				() -> ui.go(DreamTableScreenHandler.PAGE_MATERIALS, DreamTableScreenHandler.BUTTON_MATERIALS));
		listRow(canvas, row++, "requirements", Text.translatable("gui.the_dream_table.requirements"), Style.SECONDARY, true,
				() -> ui.go(DreamTableScreenHandler.PAGE_REQUIREMENTS, DreamTableScreenHandler.BUTTON_REQUIREMENTS));
		listRow(canvas, row++, "build_row", work.buildLabel(), Style.PRIMARY, ProjectState.canBuild(ui.handler()), work::build);
		listRow(canvas, row++, "queue", Text.translatable("gui.the_dream_table.queue"), Style.SECONDARY, work.canQueue(), work::queue);
		boolean confirming = work.confirming();
		listRow(canvas, row++, "discard", Text.translatable(confirming ? "gui.the_dream_table.confirm_discard" : "gui.the_dream_table.discard"),
				confirming ? Style.DANGER : Style.SECONDARY, true, work::discard);
		listRow(canvas, row, "leave", Text.translatable("gui.the_dream_table.back"), Style.SECONDARY, true, work::leave);

		int y = status(canvas, BODY_Y) + 8;
		Rounded.box(canvas.context(), RIGHT_X, y, RIGHT_WIDTH, PICTURE_HEIGHT, 6, PANEL, EDGE);
		canvas.farm(ui.farm(), RIGHT_X + (RIGHT_WIDTH - PICTURE_HEIGHT + 14) / 2, y + 6, PICTURE_HEIGHT - 14);
		y += PICTURE_HEIGHT + 8;
		if (showsBar()) {
			int done = ui.handler().getBuildIndex();
			int total = ui.handler().getTotal();
			bar(canvas, RIGHT_X, y + 4, RIGHT_WIDTH - 44, 7, (float) done / total);
			canvas.text(Text.literal(done * 100 / total + "%"), Face.PERCENT, RIGHT, y + 8, 40, NAME, Align.RIGHT);
			y += 22;
		}
		button(canvas, "build", work.buildLabel(), new UiRect(RIGHT_X, y, RIGHT_WIDTH, BUTTON_HEIGHT), Style.PRIMARY,
				ProjectState.canBuild(ui.handler()), work::build);
		// The keys that rotate, mirror and stop placing are told here, as in the table's own header.
		if (ui.handler().getPhase() == ProjectState.IDLE) {
			paragraph(canvas, work.subtitle(), Face.STATE, RIGHT_X, y + BUTTON_HEIGHT + 6, RIGHT_WIDTH, 13, HINT);
		}
	}

	/** The state in large letters when there is one, then why and what to do; returns where it ends. */
	private int status(Canvas canvas, int top) {
		Text headline = headline();
		int y = top;
		if (headline != null) {
			canvas.text(headline, Face.NAME, RIGHT_X, y + 12, RIGHT_WIDTH, NAME, Align.LEFT);
			y += 28;
		}
		for (WorkPage.Line line : work.statusTexts()) {
			Text text = line.text().equals(headline) ? Text.translatable("gui.the_dream_table.work_ready_detail") : line.text();
			y += paragraph(canvas, text, Face.STATUS, RIGHT_X, y, RIGHT_WIDTH, LINE, line.color());
		}
		return y;
	}

	private Text headline() {
		String key = switch (ui.handler().getPhase()) {
			case ProjectState.BUILDING -> "state_building";
			case ProjectState.BLOCKED -> "state_blocked";
			case ProjectState.DONE -> "done_short";
			case ProjectState.WAITING -> "state_waiting";
			case ProjectState.PAUSED -> "state_paused";
			default -> null;
		};
		if (key != null) {
			return Text.translatable("gui.the_dream_table." + key);
		}
		Text ready = Text.translatable("gui.the_dream_table.ready");
		return work.statusTexts().stream().anyMatch(line -> line.text().equals(ready)) ? ready : null;
	}

	private boolean showsBar() {
		return ui.handler().getPhase() != ProjectState.IDLE && ui.handler().getTotal() > 0;
	}

	private void listRow(Canvas canvas, int index, String key, Text label, Style style, boolean enabled, Runnable action) {
		UiRect row = row(index);
		if (style == Style.SECONDARY) {
			dotRow(canvas, key, label, row, null, enabled, action);
			return;
		}
		boolean hovered = region(key, label, row, enabled, action);
		int fill = !enabled ? DISABLED_FILL : style == Style.DANGER ? ERROR : hovered ? BLUE_HOVER : BLUE;
		canvas.card(row.x(), row.y(), row.width(), row.height(), 5, fill, enabled ? fill : EDGE);
		Rounded.fill(canvas.context(), row.x() + 9, row.y() + row.height() / 2 - 5, 10, 10, 5, enabled ? TITLE : MUTED);
		canvas.text(label, Face.QUEUE, row.x() + 28, row.y() + row.height() / 2, row.width() - 36, enabled ? TITLE : MUTED, Align.LEFT);
		ring(canvas, key, row);
	}

	@Override
	protected int bodyHeight() {
		// The same parts as body(), measured without drawing: the status wraps, so the right column's height varies.
		int right = headline() == null ? 0 : 28;
		for (WorkPage.Line line : work.statusTexts()) {
			right += Canvas.wrap(line.text(), Face.STATUS, RIGHT_WIDTH, layout()).size() * LINE;
		}
		right += 8 + PICTURE_HEIGHT + 8 + (showsBar() ? 22 : 0) + BUTTON_HEIGHT;
		if (ui.handler().getPhase() == ProjectState.IDLE) {
			right += 6 + Canvas.wrap(work.subtitle(), Face.STATE, RIGHT_WIDTH, layout()).size() * 13;
		}
		int list = row(work.showsInfo() ? 6 : 5).bottom() - BODY_Y;
		return Math.max(list, right);
	}
}
