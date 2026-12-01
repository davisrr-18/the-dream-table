package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.SpeedPage;
import com.davisr.thedreamtable.screen.ui.Adjustment;
import com.davisr.thedreamtable.screen.ui.Canvas;
import com.davisr.thedreamtable.screen.ui.Canvas.Align;
import com.davisr.thedreamtable.screen.ui.Canvas.Face;
import com.davisr.thedreamtable.screen.ui.ControlId;
import com.davisr.thedreamtable.screen.ui.Rounded;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/**
 * Preview 12 (Build speed): Slow, Normal and Fast cards, the Custom slider and Back. The slider's drag, keys and
 * sending are {@link SpeedPage}'s, given where this page draws the track.
 */
public final class SpeedView extends DesignPage {
	static final int CARD_HEIGHT = 62;
	static final int CARD_GAP = 8;
	private static final String SLIDER = "pace.slider";

	private final SpeedPage speed;

	public SpeedView(PageContext ui, DesignPages pages) {
		super(ui);
		speed = new SpeedPage(ui, () -> onScreen(track()));
	}

	@Override
	protected Text title() {
		return Text.translatable("gui.the_dream_table.speed");
	}

	static UiRect card(int index) {
		return new UiRect(LEFT, BODY_Y + index * (CARD_HEIGHT + CARD_GAP), WIDTH, CARD_HEIGHT);
	}

	static int customY() {
		return card(SpeedPage.levels().size()).y() + 4;
	}

	static UiRect track() {
		return new UiRect(LEFT, customY() + 22, WIDTH, 18);
	}

	static UiRect leaveButton() {
		return new UiRect(LEFT, track().bottom() + 14, WIDTH, 36);
	}

	@Override
	protected void body(Canvas canvas) {
		DreamTableScreenHandler handler = ui.handler();
		speed.settle();
		int pace = speed.shownPace();
		List<SpeedPage.Level> levels = SpeedPage.levels();
		for (int index = 0; index < levels.size(); index++) {
			SpeedPage.Level level = levels.get(index);
			int chosen = index;
			UiRect card = card(index);
			Text name = Text.translatable(level.label());
			Text detail = SpeedPage.detail(handler, level.pace());
			String key = "pace_" + index;
			boolean hovered = region(key, Text.empty().append(name).append(", ").append(detail), card, true, () -> speed.pick(chosen));
			canvas.card(card.x(), card.y(), card.width(), card.height(), 6, hovered ? CARD_FILL_HOVER : CARD_FILL, hovered ? BLUE : EDGE);
			if (pace == level.pace()) {
				outline(canvas, card);
			}
			Rounded.fill(canvas.context(), card.x() + 10, card.y() + 8, 46, 46, 5, PANEL);
			canvas.item(new ItemStack(level.icon()), card.x() + 17, card.y() + 15, 32);
			canvas.text(name, Face.NAME, card.x() + 70, card.y() + 23, 200, NAME, Align.LEFT);
			canvas.text(detail, Face.STATUS, card.x() + 70, card.y() + 43, WIDTH - 90, HINT, Align.LEFT);
			ring(canvas, key, card);
		}
		canvas.text(Text.translatable("gui.the_dream_table.pace_custom"), Face.PANEL, LEFT, customY() + 8, 120,
				BuildPace.isLevel(pace) ? NAME : BLUE, Align.LEFT);
		canvas.text(SpeedPage.detail(handler, pace), Face.STATUS, RIGHT, customY() + 8, WIDTH - 130, HINT, Align.RIGHT);
		slider(canvas, pace);
		button(canvas, "leave", Text.translatable("gui.the_dream_table.back"), leaveButton(), Style.SECONDARY, true, () -> {
			speed.flush();
			ui.go(DreamTableScreenHandler.PAGE_OPTIONS, DreamTableScreenHandler.BUTTON_SPEED_BACK);
		});
	}

	private void slider(Canvas canvas, int pace) {
		UiRect track = track();
		float fraction = (BuildPace.percent(pace) - BuildPace.MIN_PERCENT) / (float) (BuildPace.MAX_PERCENT - BuildPace.MIN_PERCENT);
		int knob = track.x() + Math.round((track.width() - 18) * Math.max(0, Math.min(1, fraction)));
		Rounded.fill(canvas.context(), track.x(), track.y() + 6, track.width(), 6, 3, TRACK);
		Rounded.fill(canvas.context(), track.x(), track.y() + 6, knob + 9 - track.x(), 6, 3, BLUE);
		Rounded.fill(canvas.context(), knob, track.y(), 18, 18, 9, BLUE);
		ui.slider(SLIDER, Text.translatable("gui.the_dream_table.pace_slider"), SpeedPage.sliderValue(pace), onScreen(track), speed::chooseCurrent);
		ring(canvas, SLIDER, track);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		UiRect track = onScreen(track());
		if (ui.view().hit(mouseX, mouseY, track.x(), track.y(), track.width(), track.height())) {
			speed.grab(mouseX);
			return true;
		}
		return super.click(mouseX, mouseY);
	}

	@Override
	public boolean drag(double mouseX, double mouseY) {
		return speed.drag(mouseX, mouseY);
	}

	@Override
	public boolean release(double mouseX, double mouseY) {
		return speed.release(mouseX, mouseY);
	}

	@Override
	public boolean adjust(ControlId control, Adjustment how) {
		return speed.adjust(control, how);
	}

	@Override
	public Text adjusted(ControlId control) {
		return speed.adjusted(control);
	}

	@Override
	public void flush() {
		speed.flush();
	}

	@Override
	protected int bodyHeight() {
		return leaveButton().bottom() - BODY_Y;
	}
}
