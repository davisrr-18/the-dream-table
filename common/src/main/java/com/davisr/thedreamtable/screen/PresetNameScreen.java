package com.davisr.thedreamtable.screen;

import com.davisr.thedreamtable.client.SwapPresets;
import com.davisr.thedreamtable.client.TableNotices;
import com.davisr.thedreamtable.farm.capture.CaptureName;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.input.KeyInput;
*///?}
import net.minecraft.item.Item;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

/** Prompts for a name to save the current build's active material swaps as a reusable client preset. */
public final class PresetNameScreen extends Screen {
	private static final int FIELD_WIDTH = 200;
	private static final int BUTTON_WIDTH = 98;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int PROBLEM = 0xFFFF7777;

	private final Screen parent;
	private final Map<Item, Item> swaps;
	private TextFieldWidget field;
	private ButtonWidget save;

	public PresetNameScreen(Screen parent, Map<Item, Item> swaps) {
		super(Text.translatable("gui.the_dream_table.preset_name_title"));
		this.parent = parent;
		this.swaps = Map.copyOf(swaps);
	}

	@Override
	protected void init() {
		int left = (width - FIELD_WIDTH) / 2;
		int top = height / 2 - 6;
		field = new TextFieldWidget(textRenderer, left, top, FIELD_WIDTH, 18, Text.translatable("gui.the_dream_table.preset_name"));
		field.setMaxLength(CaptureName.MAX_LENGTH);
		field.setPlaceholder(Text.translatable("gui.the_dream_table.preset_name"));
		save = ButtonWidget.builder(Text.translatable("gui.the_dream_table.capture_save"), button -> submit())
				.dimensions(left, top + 42, BUTTON_WIDTH, 20).build();
		addDrawableChild(field);
		addDrawableChild(save);
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.the_dream_table.capture_cancel"), button -> close())
				.dimensions(left + FIELD_WIDTH - BUTTON_WIDTH, top + 42, BUTTON_WIDTH, 20).build());
		setInitialFocus(field);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void close() {
		if (client != null) {
			client.setScreen(parent);
		}
	}

	private void submit() {
		String clean = CaptureName.sanitize(field.getText());
		if (clean == null) {
			return;
		}
		if (SwapPresets.save(clean, swaps)) {
			TableNotices.info(Text.translatable("gui.the_dream_table.preset_saved", clean));
		} else {
			TableNotices.problem(Text.translatable("gui.the_dream_table.preset_full", SwapPresets.MAX_PRESETS));
		}
		close();
	}

	@Override
	//? if <1.21.11 {
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
	//?} else {
	/*public boolean keyPressed(KeyInput input) {
		if (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER) {
	*///?}
			submit();
			return true;
		}
		//? if <1.21.11 {
		return super.keyPressed(keyCode, scanCode, modifiers);
		//?} else {
		/*return super.keyPressed(input);
		*///?}
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		//? if <1.21 {
		/*renderBackground(context);
		*///?} else {
		//?}
		super.render(context, mouseX, mouseY, delta);
		int left = (width - FIELD_WIDTH) / 2;
		int top = height / 2 - 6;
		String clean = CaptureName.sanitize(field.getText());
		save.active = clean != null;
		context.drawTextWithShadow(textRenderer, getTitle(), left, top - 14, TEXT);
		context.drawTextWithShadow(textRenderer, clean == null ? Text.translatable("gui.the_dream_table.capture_name_empty")
				: Text.translatable("gui.the_dream_table.preset_saves_as", clean, swaps.size()), left, top + 24, clean == null ? PROBLEM : TEXT);
	}
}
