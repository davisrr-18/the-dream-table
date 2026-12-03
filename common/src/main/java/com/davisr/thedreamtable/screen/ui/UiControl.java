package com.davisr.thedreamtable.screen.ui;

//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.gui.Click;
*///?}
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.narration.NarrationPart;
import net.minecraft.client.gui.widget.PressableWidget;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.input.AbstractInput;
*///?}

/** Invisible vanilla widget that gives custom-drawn controls standard focus, keyboard, and narration behavior. */
public final class UiControl extends PressableWidget {
	private ControlSpec spec;
	private Runnable action;
	private boolean mouseInteractive = true;

	public UiControl(ControlSpec spec, Runnable action) {
		super(spec.bounds().x(), spec.bounds().y(), spec.bounds().width(), spec.bounds().height(), spec.narration());
		update(spec, action);
	}

	public ControlId id() {
		return spec.id();
	}

	public void update(ControlSpec spec, Runnable action) {
		this.spec = spec;
		this.action = action;
		//? if <1.21 {
		/*setWidth(spec.bounds().width());
		height = spec.bounds().height();
		setX(spec.bounds().x());
		setY(spec.bounds().y());
		*///?} else {
		setDimensionsAndPosition(spec.bounds().width(), spec.bounds().height(), spec.bounds().x(), spec.bounds().y());
		//?}
		setMessage(spec.narration());
		active = spec.enabled();
		visible = true;
	}

	public void setMouseInteractive(boolean mouseInteractive) {
		this.mouseInteractive = mouseInteractive;
	}

	//? if <1.21.11 {
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return mouseInteractive && super.mouseClicked(mouseX, mouseY, button);
	//?} else {
	/*/^*
	 * Vanilla routes a click to the first child under the pointer and counts it handled whether or not that child takes it,
	 * so a control that must not take the mouse (scrolled out, or the feedback field the box itself serves) must not be hovered.
	 ^/
	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		return mouseInteractive && super.isMouseOver(mouseX, mouseY);
	}

	/^* No pointing hand over a control that takes no mouse; over the feedback field it would hide the text cursor. ^/
	@Override
	protected void setCursor(DrawContext context) {
		if (mouseInteractive) {
			super.setCursor(context);
		}
	*///?}
	}

	@Override
	//? if <1.21.11 {
	public void onPress() {
	//?} else {
	/*public boolean mouseClicked(Click click, boolean doubled) {
		return mouseInteractive && super.mouseClicked(click, doubled);
	}

	@Override
	public void onPress(AbstractInput input) {
	*///?}
		if (spec.enabled()) {
			action.run();
		}
	}

	@Override
	//? if <1.21 {
	/*public void renderButton(DrawContext context, int mouseX, int mouseY, float delta) {
	*///?} elif 1.21.1 {
	protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
	//?} else {
	/*protected void drawIcon(DrawContext context, int mouseX, int mouseY, float delta) {
	*///?}
		// Painter owns the pixel-art visuals; this widget owns interaction and accessibility only.
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		builder.put(NarrationPart.TITLE, spec.narration());
		appendDefaultNarrations(builder);
	}
}
