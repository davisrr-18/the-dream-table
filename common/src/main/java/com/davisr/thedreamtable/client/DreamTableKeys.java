package com.davisr.thedreamtable.client;

//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.TheDreamTableMod;
*///?}
import com.davisr.thedreamtable.client.map.MapMode;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.util.Identifier;
*///?}

public final class DreamTableKeys {
	//? if <1.21.11 {
	//?} else {
	/*// 1.21.9+ key bindings take a registered category; its label is the key `key.category.the_dream_table.main`.
	private static final KeyBinding.Category CATEGORY =
			KeyBinding.Category.create(Identifier.of(TheDreamTableMod.MOD_ID, "main"));

	*///?}
	public static final KeyBinding ROTATE = Platform.clientEvents().registerKeyBinding(new KeyBinding(
			"key.the_dream_table.rotate",
			InputUtil.Type.KEYSYM,
			InputUtil.GLFW_KEY_R,
			//? if <1.21.11 {
			"category.the_dream_table"
			//?} else {
			/*CATEGORY
			*///?}
	));

	public static final KeyBinding MIRROR = Platform.clientEvents().registerKeyBinding(new KeyBinding(
			"key.the_dream_table.mirror",
			InputUtil.Type.KEYSYM,
			InputUtil.GLFW_KEY_M,
			//? if <1.21.11 {
			"category.the_dream_table"
			//?} else {
			/*CATEGORY
			*///?}
	));

	public static final KeyBinding LAYERS = Platform.clientEvents().registerKeyBinding(new KeyBinding(
			"key.the_dream_table.layers",
			InputUtil.Type.KEYSYM,
			InputUtil.GLFW_KEY_H,
			//? if <1.21.11 {
			"category.the_dream_table"
			//?} else {
			/*CATEGORY
			*///?}
	));

	public static final KeyBinding PLACING = Platform.clientEvents().registerKeyBinding(new KeyBinding(
			"key.the_dream_table.placing",
			InputUtil.Type.KEYSYM,
			InputUtil.GLFW_KEY_P,
			//? if <1.21.11 {
			"category.the_dream_table"
			//?} else {
			/*CATEGORY
			*///?}
	));

	public static final KeyBinding MAP = Platform.clientEvents().registerKeyBinding(new KeyBinding(
			"key.the_dream_table.map",
			InputUtil.Type.KEYSYM,
			InputUtil.GLFW_KEY_G,
			//? if <1.21.11 {
			"category.the_dream_table"
			//?} else {
			/*CATEGORY
			*///?}
	));

	/** For operators and the host of a single-player world, near a Dream Table: opens the capture map, which picks an area of the world to save as a schematic. */
	public static final KeyBinding CAPTURE = Platform.clientEvents().registerKeyBinding(new KeyBinding(
			"key.the_dream_table.capture",
			InputUtil.Type.KEYSYM,
			InputUtil.GLFW_KEY_K,
			//? if <1.21.11 {
			"category.the_dream_table"
			//?} else {
			/*CATEGORY
			*///?}
	));

	/** While capturing: grows the box upward (reverses with Shift). Arrow keys are not default controls of the game. */
	public static final KeyBinding CAPTURE_UP = Platform.clientEvents().registerKeyBinding(new KeyBinding(
			"key.the_dream_table.capture_up",
			InputUtil.Type.KEYSYM,
			InputUtil.GLFW_KEY_UP,
			//? if <1.21.11 {
			"category.the_dream_table"
			//?} else {
			/*CATEGORY
			*///?}
	));

	/** While capturing: grows the box downward (reverses with Shift). */
	public static final KeyBinding CAPTURE_DOWN = Platform.clientEvents().registerKeyBinding(new KeyBinding(
			"key.the_dream_table.capture_down",
			InputUtil.Type.KEYSYM,
			InputUtil.GLFW_KEY_DOWN,
			//? if <1.21.11 {
			"category.the_dream_table"
			//?} else {
			/*CATEGORY
			*///?}
	));

	/** While capturing with a fixed box: opens the name step. */
	public static final KeyBinding CAPTURE_CONFIRM = Platform.clientEvents().registerKeyBinding(new KeyBinding(
			"key.the_dream_table.capture_confirm",
			InputUtil.Type.KEYSYM,
			InputUtil.GLFW_KEY_ENTER,
			//? if <1.21.11 {
			"category.the_dream_table"
			//?} else {
			/*CATEGORY
			*///?}
	));

	public static final KeyBinding HOLOGRAM = Platform.clientEvents().registerKeyBinding(new KeyBinding(
			"key.the_dream_table.hologram",
			InputUtil.Type.KEYSYM,
			InputUtil.GLFW_KEY_J,
			//? if <1.21.11 {
			"category.the_dream_table"
			//?} else {
			/*CATEGORY
			*///?}
	));

	private DreamTableKeys() {
	}

	public static void register() {
		Platform.clientEvents().onTickEnd(client -> {
			if (client.currentScreen != null) {
				return;
			}
			while (ROTATE.wasPressed()) {
				DreamTableHologram.rotate();
			}
			while (MIRROR.wasPressed()) {
				DreamTableHologram.mirror();
			}
			while (PLACING.wasPressed()) {
				DreamTableHologram.togglePlacing();
			}
			while (LAYERS.wasPressed()) {
				DreamTableHologram.toggleLayers();
			}
			while (HOLOGRAM.wasPressed()) {
				DreamTableHologram.toggleGhosts();
			}
			while (MAP.wasPressed()) {
				MapMode.open(client);
			}
			while (CAPTURE.wasPressed()) {
				MapMode.openCapture(client);
			}
		});
		// Separate from the listener above, which skips ticks while a screen is open; the map runs its own tick.
		Platform.clientEvents().onTickEnd(MapMode::tick);
	}
}
