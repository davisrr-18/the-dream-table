package com.davisr.thedreamtable.screen;

import com.davisr.thedreamtable.farm.capture.CaptureName;
import com.davisr.thedreamtable.network.ManageSchematicPayload;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.input.KeyInput;
*///?}
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Prompts for a new file name for a schematic inside {@code config/the_dream_table/structures}, then returns to the table menu. */
public final class SchematicRenameScreen extends Screen {
	private static final int FIELD_WIDTH = 200;
	private static final int BUTTON_WIDTH = 98;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int PROBLEM = 0xFFFF7777;

	private final Screen parent;
	private final String schematicId;
	private final String initialName;
	private TextFieldWidget field;
	private ButtonWidget save;

	public SchematicRenameScreen(Screen parent, String schematicId, String currentDisplay) {
		super(Text.translatable("gui.the_dream_table.schematic_rename_title"));
		this.parent = parent;
		this.schematicId = schematicId;
		int slash = currentDisplay == null ? -1 : currentDisplay.lastIndexOf('/');
		this.initialName = currentDisplay == null ? "" : (slash >= 0 ? currentDisplay.substring(slash + 1) : currentDisplay);
	}

	@Override
	protected void init() {
		int left = (width - FIELD_WIDTH) / 2;
		int top = height / 2 - 6;
		field = new TextFieldWidget(textRenderer, left, top, FIELD_WIDTH, 18, Text.translatable("gui.the_dream_table.capture_name"));
		field.setMaxLength(CaptureName.MAX_LENGTH);
		field.setPlaceholder(Text.translatable("gui.the_dream_table.capture_name"));
		field.setText(initialName);
		save = ButtonWidget.builder(Text.translatable("gui.the_dream_table.schematic_rename_save"), button -> submit())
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
		if (Platform.clientNetwork().canSend(ManageSchematicPayload.ID)) {
			Platform.clientNetwork().send(new ManageSchematicPayload(schematicId, ManageSchematicPayload.Action.RENAME, clean));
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
				: Text.translatable("gui.the_dream_table.schematic_renames_as", clean), left, top + 24, clean == null ? PROBLEM : TEXT);
	}
}
