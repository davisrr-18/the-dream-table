package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.client.feedback.FeedbackCategory;
import com.davisr.thedreamtable.client.feedback.FeedbackJson;
import com.davisr.thedreamtable.screen.ui.layout.ClickArea;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.EditBoxWidget;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.gui.widget.ScrollableWidget;
*///?}
import net.minecraft.text.Text;

//? if <1.21.11 {
/**
 * The feedback text box and the chosen category. The box is a vanilla multi-line field, so it takes the typing, the
 * clipboard and the caret; the screen routes keys and focus to it while it has focus, and the page places it each frame.
 * Vanilla's own click handler ignores visibility, so the box only takes clicks, scrolls and drags while it is usable.
 */
public final class FeedbackForm {
//?} else {
/*/^*
 * The feedback text box and the chosen category. The box is a vanilla multi-line field held by composition (1.21.9+
 * hides its constructor, so it cannot be subclassed), so it takes the typing, the clipboard and the caret; the screen
 * routes keys and focus to it while it has focus, and the page places it each frame. A box that is not usable is
 * inactive, which makes vanilla skip it for clicks, scrolls and its scrollbar; the screen gates drags with {@link #takes}.
 * The vanilla box wraps its text at the width it was built with, so a change of width builds a new box with the same text.
 ^/
public final class FeedbackForm {
*///?}
	private final TextRenderer text;
	private final Text placeholder;
	//? if <1.21.11 {
	private Box field;
	//?} else {
	/*private EditBoxWidget field;
	private boolean usable;
	*///?}
	private FeedbackCategory category = FeedbackCategory.BUG;

	public FeedbackForm(TextRenderer text, Text placeholder) {
		this.text = text;
		this.placeholder = placeholder;
		//? if <1.21.11 {
		field = create(1, 1);
		//?} else {
		/*field = build(1, 1, "");
		*///?}
		hide();
	}

	//? if <1.21 {
	/*/^* The current box. place() can replace it when the size changes (1.20.1 only), so the screen re-registers it after each page draw. ^/
	public EditBoxWidget widget() {
	*///?} elif 1.21.1 {
	/** The current box. place() can replace it when the width changes, so the screen re-registers it after each page draw. */
	public EditBoxWidget widget() {
	//?} else {
	/*/^* The current box; it is replaced when the page gives it another width, so do not keep it across frames. ^/
	public EditBoxWidget widget() {
	*///?}
		return field;
	}

	public String text() {
		return field.getText();
	}

	public void clear() {
		field.setText("");
	}

	/** Clears the box only if the player has not typed since {@code sent} was taken, so text written during a send survives. */
	public void clearIfUnchanged(String sent) {
		if (text().equals(sent)) {
			clear();
		}
	}

	public boolean focused() {
		return field.isFocused();
	}

	/** Whether the box is shown and all of it is in view; only then it draws and takes keys and clicks. */
	public boolean usable() {
		//? if <1.21.11 {
		return field.usable;
		//?} else {
		/*return usable;
	}

	/^* Whether a click or drag at this point belongs to the box: it is usable and the point is in it or its scrollbar. ^/
	public boolean takes(double mouseX, double mouseY) {
		UiRect bounds = new UiRect(field.getX(), field.getY(), field.getWidth() + ScrollableWidget.SCROLLBAR_WIDTH, field.getHeight());
		return ClickArea.hits(usable, bounds, mouseX, mouseY);
		*///?}
	}

	public FeedbackCategory category() {
		return category;
	}

	public void choose(FeedbackCategory chosen) {
		category = chosen;
	}

	/** Places the box for this frame; {@code reachable} is false while part of it is scrolled out of view. */
	public void place(int x, int y, int width, int height, boolean reachable) {
		//? if <1.21 {
		/*if (width != field.getWidth() || height != field.getHeight()) {
			rebuild(width, height);
		*///?} elif 1.21.1 {
		if (width != field.getWidth()) {
			rebuild(width, height);
		//?} else {
		/*if (width != field.getWidth()) {
			field = build(width, height, field.getText());
		*///?}
		}
		//? if <1.21 {
		/*field.setX(x);
		field.setY(y);
		*///?} else {
		field.setDimensionsAndPosition(width, height, x, y);
		//?}
		field.visible = true;
		//? if <1.21.11 {
		field.usable = reachable;
		//?} else {
		/*usable = reachable;
		*///?}
		field.active = reachable;
	}

	/** Hides the box until the page places it again; the screen calls this at the start of every frame. */
	public void hide() {
		field.visible = false;
		field.active = false;
		//? if <1.21.11 {
		field.usable = false;
		//?} else {
		/*usable = false;
		*///?}
	}

	public void draw(DrawContext context, int mouseX, int mouseY) {
		field.render(context, mouseX, mouseY, 0F);
	}

	//? if <1.21 {
	/*/^*
	 * 1.20.1's EditBoxWidget wraps at the width it was built with, and the compiled 1.20.1 jar has no setHeight, so a new
	 * size needs a new box; the text, the focus and the length limit carry over.
	 ^/
	private void rebuild(int width, int height) {
		Box next = create(width, height);
		next.setText(field.getText());
		next.setFocused(field.isFocused());
		field = next;
	}

	private Box create(int width, int height) {
		Box created = new Box(text, placeholder, width, height);
		created.setMaxLength(FeedbackJson.MAX_LENGTH);
		return created;
	}

	private static final class Box extends EditBoxWidget {
		private boolean usable;

		Box(TextRenderer text, Text placeholder, int width, int height) {
			super(text, 0, 0, width, height, placeholder, Text.empty());
		}

		@Override
		public boolean mouseClicked(double mouseX, double mouseY, int button) {
			return ClickArea.hits(usable, bounds(), mouseX, mouseY) && super.mouseClicked(mouseX, mouseY, button);
		}

		@Override
		public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
			return ClickArea.hits(usable, bounds(), mouseX, mouseY) && super.mouseScrolled(mouseX, mouseY, amount);
		}

		@Override
		public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
			return usable && super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
		}

		private UiRect bounds() {
			return new UiRect(getX(), getY(), getWidth(), getHeight());
		}
	*///?} elif 1.21.1 {
	/**
	 * EditBoxWidget wraps at the width it was constructed with and resizing does not re-wrap it, so a new width needs a
	 * new box; the text, the focus and the length limit carry over.
	 */
	private void rebuild(int width, int height) {
		Box next = create(width, height);
		next.setText(field.getText());
		next.setFocused(field.isFocused());
		field = next;
	}

	private Box create(int width, int height) {
		Box created = new Box(text, placeholder, width, height);
		created.setMaxLength(FeedbackJson.MAX_LENGTH);
		return created;
	}

	private static final class Box extends EditBoxWidget {
		private boolean usable;

		Box(TextRenderer text, Text placeholder, int width, int height) {
			super(text, 0, 0, width, height, placeholder, Text.empty());
		}

		@Override
		public boolean mouseClicked(double mouseX, double mouseY, int button) {
			return ClickArea.hits(usable, bounds(), mouseX, mouseY) && super.mouseClicked(mouseX, mouseY, button);
		}

		@Override
		public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
			return ClickArea.hits(usable, bounds(), mouseX, mouseY) && super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
		}

		@Override
		public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
			return usable && super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
		}

		private UiRect bounds() {
			return new UiRect(getX(), getY(), getWidth(), getHeight());
		}
	//?} else {
	/*private EditBoxWidget build(int width, int height, String content) {
		EditBoxWidget box = EditBoxWidget.builder().placeholder(placeholder).build(text, width, height, Text.empty());
		box.setMaxLength(FeedbackJson.MAX_LENGTH);
		box.setText(content);
		return box;
	*///?}
	}
}
