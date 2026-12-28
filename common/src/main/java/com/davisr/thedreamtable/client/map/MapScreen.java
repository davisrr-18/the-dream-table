package com.davisr.thedreamtable.client.map;

import com.davisr.thedreamtable.client.DreamTableHologram;
import com.davisr.thedreamtable.client.DreamTableKeys;
import com.davisr.thedreamtable.client.HologramNudge;
//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.client.TableNotices;
*///?}
import com.davisr.thedreamtable.farm.capture.CaptureSteps;
import com.davisr.thedreamtable.farm.capture.CaptureSteps.Hint;
import net.minecraft.client.MinecraftClient;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
*///?}
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.input.KeyInput;
*///?}
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.text.Text;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.util.Identifier;
*///?}
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * The transparent screen of map mode. While it is open the cursor is grabbed, so the mouse turns the view as in the game and
 * the crosshair is the aim. It keeps the movement keys held, and hands clicks, scrolling and keys to {@link MapMode} and the
 * hologram, so the world behind it is never dimmed or blurred.
 */
public final class MapScreen extends Screen {
	/** The controls panel: its distance from the screen's bottom, inner padding, row height and the gaps between items. */
	private static final int MARGIN = 6;
	private static final int PADDING = KeyChips.PADDING;
	private static final int ROW = KeyChips.ROW;
	private static final int ITEM_GAP = KeyChips.ITEM_GAP;
	private static final int PANEL_COLOR = KeyChips.PANEL_COLOR;
	//? if <1.21.11 {
	//?} else {
	/*private static final Identifier CROSSHAIR = Identifier.ofVanilla("hud/crosshair");
	*///?}

	/**
	 * The held movement: forward and strafe (right is positive) follow the view, vertical is world Y, each is -1, 0 or 1.
	 * {@code fast} is the sprint key.
	 */
	public record Movement(double forward, double strafe, double vertical, boolean fast) {
	}

	private enum Move {
		FORWARD,
		BACK,
		LEFT,
		RIGHT,
		UP,
		DOWN,
		FAST
	}

	/** Minecraft clears the key bindings' states while a screen is open, so the held keys are tracked here. */
	private final EnumSet<Move> held = EnumSet.noneOf(Move.class);
	/** The last pointer position in scaled GUI pixels, once the grab has delivered one. */
	private double lastX;
	private double lastY;
	private boolean hasLast;
	/** The controls panel as last laid out, kept until a binding or the screen width changes. */
	private String controlsKey = "";
	private List<Control> controls = List.of();
	private int[] widths = new int[0];

	public MapScreen() {
		super(Text.translatable("gui.the_dream_table.map_title"));
	}

	/**
	 * The cursor is unlocked when a screen is set, so grabbing it here comes after that. Vanilla's own lock would close the
	 * screen, so the grab is done directly and released again in {@link #removed()}.
	 */
	@Override
	protected void init() {
		Window window = client.getWindow();
		//? if <1.21.11 {
		InputUtil.setCursorParameters(window.getHandle(), InputUtil.GLFW_CURSOR_DISABLED, client.mouse.getX(), client.mouse.getY());
		//?} else {
		/*InputUtil.setCursorParameters(window, InputUtil.GLFW_CURSOR_DISABLED, client.mouse.getX(), client.mouse.getY());
		*///?}
		hasLast = false;
	}

	public Movement movement() {
		return new Movement(axis(Move.FORWARD, Move.BACK), axis(Move.RIGHT, Move.LEFT), axis(Move.UP, Move.DOWN), held.contains(Move.FAST));
	}

	private double axis(Move positive, Move negative) {
		return (held.contains(positive) ? 1 : 0) - (held.contains(negative) ? 1 : 0);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return true;
	}

	@Override
	public void close() {
		MapMode.exit(client);
		super.close();
	}

	@Override
	public void removed() {
		held.clear();
		if (MapMode.naming()) {
			// The capture's name step replaces this screen but the map stays open under it, and the step needs the cursor free anyway.
			return;
		}
		Window window = client.getWindow();
		//? if <1.21.11 {
		InputUtil.setCursorParameters(window.getHandle(), InputUtil.GLFW_CURSOR_NORMAL, client.mouse.getX(), client.mouse.getY());
		//?} else {
		/*InputUtil.setCursorParameters(window, InputUtil.GLFW_CURSOR_NORMAL, client.mouse.getX(), client.mouse.getY());
		*///?}
		MapMode.exit(client);
	}

	@Override
	//? if <1.21 {
	/*public void renderBackground(DrawContext context) {
	*///?} else {
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
	//?}
		// Left empty on purpose: the world stays undimmed and unblurred.
	}

	/**
	 * Runs every rendered frame while the screen is open, so the camera moves with the frame rate. The frame's length comes from
	 * the game's counter in ticks; the render's own delta is divided by the tick rate instead.
	 */
	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		// A key let go while the window is in the background sends no release, so nothing counts as held without focus.
		if (!client.isWindowFocused()) {
			held.clear();
		}
		//? if <1.21 {
		/*MapMode.frame(client, movement(), client.getLastFrameDuration());
		*///?} elif 1.21.1 {
		MapMode.frame(client, movement(), client.getRenderTickCounter().getLastFrameDuration());
		//?} else {
		/*MapMode.frame(client, movement(), client.getRenderTickCounter().getDynamicDeltaTicks());
		*///?}
		if (MapMode.capture()) {
			MapCapture.frame(client);
		//? if <1.21.11 {
		//?} else {
		/*}
		// The mode hides the HUD (and with it the hand), and the game's crosshair goes with the HUD; the crosshair is the aim here,
		// so the screen draws the game's own sprite at the same place.
		context.drawGuiTexture(RenderPipelines.CROSSHAIR, CROSSHAIR, (width - 15) / 2, (height - 15) / 2, 15, 15);
		// The notice layer is part of the hidden HUD too: the limit notice and the server's notices are drawn here instead.
		TableNotices.draw(context, textRenderer, true);
		if (MapMode.capture()) {
		*///?}
			CapturePanel.draw(context, textRenderer);
		}
		drawControls(context);
	}

	/**
	 * The controls panel at the bottom: a dark translucent band with one item per control, the key in a framed chip and what
	 * it does beside it. Items flow into centred rows and are never split.
	 */
	private void drawControls(DrawContext context) {
		layOutControls();
		List<List<Integer>> rows = MapControls.rows(widths, width - 2 * (MARGIN + PADDING), ITEM_GAP);
		int panelWidth = 0;
		for (List<Integer> row : rows) {
			panelWidth = Math.max(panelWidth, MapControls.rowWidth(row, widths, ITEM_GAP));
		}
		panelWidth += 2 * PADDING;
		int panelHeight = rows.size() * ROW + 2 * PADDING - (ROW - 12);
		int panelX = (width - panelWidth) / 2;
		int panelY = height - MARGIN - panelHeight;
		context.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, PANEL_COLOR);
		int y = panelY + PADDING;
		for (List<Integer> row : rows) {
			int x = (width - MapControls.rowWidth(row, widths, ITEM_GAP)) / 2;
			for (int index : row) {
				drawControl(context, controls.get(index), x, y);
				x += widths[index] + ITEM_GAP;
			}
			y += ROW;
		}
	}

	/** Builds the controls and their widths again only when a binding, the language or the screen width changed. */
	private void layOutControls() {
		StringBuilder key = new StringBuilder().append(width).append(client.options.language);
		if (MapMode.capture()) {
			// The capture's keys depend on the step alone, so the bar only changes when the step does.
			key.append("|capture").append(MapCapture.step().ordinal());
		} else if (DreamTableHologram.canNudge()) {
			key.append("|nudge");
		}
		for (KeyBinding binding : shownBindings()) {
			key.append('|').append(binding.getBoundKeyTranslationKey());
		}
		String now = key.toString();
		if (now.equals(controlsKey)) {
			return;
		}
		controlsKey = now;
		controls = controls();
		widths = new int[controls.size()];
		for (int i = 0; i < widths.length; i++) {
			widths[i] = itemWidth(controls.get(i));
		}
	}

	private List<KeyBinding> shownBindings() {
		GameOptions options = client.options;
		return List.of(options.forwardKey, options.leftKey, options.backKey, options.rightKey, options.jumpKey, options.sneakKey,
				options.sprintKey, DreamTableKeys.ROTATE, DreamTableKeys.MIRROR, DreamTableKeys.LAYERS, DreamTableKeys.HOLOGRAM, DreamTableKeys.MAP,
				DreamTableKeys.CAPTURE, DreamTableKeys.CAPTURE_UP, DreamTableKeys.CAPTURE_DOWN, DreamTableKeys.CAPTURE_CONFIRM);
	}

	private int itemWidth(Control control) {
		return KeyChips.width(textRenderer, control.key(), control.action());
	}

	private void drawControl(DrawContext context, Control control, int x, int y) {
		KeyChips.draw(context, textRenderer, control.key(), control.action(), x, y, !control.needsSave() || MapCapture.canSave());
	}

	/** One control of the panel: the key as the player has it bound, what it does, and whether it only works when a capture can be saved (dimmed otherwise). */
	private record Control(Text key, Text action, boolean needsSave) {
	}

	/** The map's controls, from the player's own key bindings, so a rebound key shows as it is. */
	private List<Control> controls() {
		GameOptions options = client.options;
		Text move = Text.empty().append(options.forwardKey.getBoundKeyLocalizedText()).append(" ")
				.append(options.leftKey.getBoundKeyLocalizedText()).append(" ")
				.append(options.backKey.getBoundKeyLocalizedText()).append(" ")
				.append(options.rightKey.getBoundKeyLocalizedText());
		if (MapMode.capture()) {
			return captureControls(options, move);
		}
		Text back = Text.empty().append(Text.translatable("key.keyboard.escape")).append(" / ").append(DreamTableKeys.MAP.getBoundKeyLocalizedText());
		List<Control> list = new ArrayList<>(List.of(
				control(move, "move"),
				control(options.jumpKey.getBoundKeyLocalizedText(), "up"),
				control(options.sneakKey.getBoundKeyLocalizedText(), "down"),
				control(options.sprintKey.getBoundKeyLocalizedText(), "faster"),
				control(Text.translatable("key.mouse.left"), "place"),
				control(DreamTableKeys.ROTATE.getBoundKeyLocalizedText(), "turn"),
				control(DreamTableKeys.MIRROR.getBoundKeyLocalizedText(), "mirror"),
				control(DreamTableKeys.LAYERS.getBoundKeyLocalizedText(), "layers"),
				control(DreamTableKeys.HOLOGRAM.getBoundKeyLocalizedText(), "hologram")));
		if (DreamTableHologram.canNudge()) {
			list.add(control(Text.translatable("gui.the_dream_table.nudge_keys"), "nudge"));
			list.add(control(Text.translatable("gui.the_dream_table.nudge_height_keys"), "nudge_height"));
		}
		list.add(control(back, "back"));
		return list;
	}

	private static Control control(Text key, String action) {
		return new Control(key, Text.translatable("gui.the_dream_table.map_action." + action), false);
	}

	/** The capture map's controls: the same movement keys, then only the keys of the capture's current step, then the way out. */
	private List<Control> captureControls(GameOptions options, Text move) {
		List<Control> controls = new ArrayList<>(List.of(
				control(move, "move"),
				control(options.jumpKey.getBoundKeyLocalizedText(), "up"),
				control(options.sneakKey.getBoundKeyLocalizedText(), "down"),
				control(options.sprintKey.getBoundKeyLocalizedText(), "faster")));
		for (Hint hint : CaptureSteps.hints(MapCapture.step())) {
			Text key = switch (hint) {
				case MARK, FIX -> Text.translatable("key.mouse.left");
				case HEIGHT -> heightKeys();
				// Shift already means "Faster" for the camera, so the shrink chip names the combination, not the key alone.
				case SHRINK -> Text.translatable("gui.the_dream_table.capture_key.shrink", heightKeys());
				case NAME -> DreamTableKeys.CAPTURE_CONFIRM.getBoundKeyLocalizedText();
				case EXIT -> Text.empty().append(Text.translatable("key.keyboard.escape")).append(" / ").append(DreamTableKeys.CAPTURE.getBoundKeyLocalizedText());
			};
			controls.add(new Control(key, Text.translatable("gui.the_dream_table.capture_action." + hint.name().toLowerCase(Locale.ROOT)), CaptureSteps.needsSave(hint)));
		}
		return controls;
	}

	//? if <1.21.11 {
	//?} else {
	/*/^* Screen.hasShiftDown is gone in 1.21.11, so the Shift keys are read directly. ^/
	private boolean shiftDown() {
		return InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT) || InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
	}

	*///?}
	/** The height keys as arrows when they are the default Up and Down, otherwise as the player has them bound. */
	private static Text heightKeys() {
		return Text.empty().append(keyOrArrow(DreamTableKeys.CAPTURE_UP, "up")).append(" ").append(keyOrArrow(DreamTableKeys.CAPTURE_DOWN, "down"));
	}

	private static Text keyOrArrow(KeyBinding binding, String direction) {
		return binding.getBoundKeyTranslationKey().equals("key.keyboard." + direction)
				? Text.translatable("gui.the_dream_table.capture_key." + direction) : binding.getBoundKeyLocalizedText();
	}

	/** The confirm key's real state, not the game's count of presses. */
	static boolean confirmDown(MinecraftClient client) {
		InputUtil.Key bound = InputUtil.fromTranslationKey(DreamTableKeys.CAPTURE_CONFIRM.getBoundKeyTranslationKey());
		// An unbound key is code -1, which GLFW reports as an error on every poll.
		//? if <1.21.11 {
		return bound.getCategory() == InputUtil.Type.KEYSYM && bound.getCode() >= 0
				? InputUtil.isKeyPressed(client.getWindow().getHandle(), bound.getCode()) : DreamTableKeys.CAPTURE_CONFIRM.isPressed();
		//?} else {
		/*return bound.getCategory() == InputUtil.Type.KEYSYM && bound.getCode() >= 0
				? InputUtil.isKeyPressed(client.getWindow(), bound.getCode()) : DreamTableKeys.CAPTURE_CONFIRM.isPressed();
		*///?}
	}

	/** Opens the name step over the map, with the cursor released; the map is told, so replacing its screen does not end it. */
	private void openName() {
		held.clear();
		MapMode.setNaming(true);
		client.setScreen(new CaptureNameScreen(this));
	}

	/**
	 * Turns the view by the distance the pointer moved since the last event, in raw pixels, as the game's own look does. The
	 * first event after the grab only sets the starting point.
	 */
	@Override
	public void mouseMoved(double mouseX, double mouseY) {
		if (hasLast) {
			Window window = client.getWindow();
			double pixelsX = (mouseX - lastX) * window.getWidth() / window.getScaledWidth();
			double pixelsY = (mouseY - lastY) * window.getHeight() / window.getScaledHeight();
			if (MapLook.plausible(pixelsX) && MapLook.plausible(pixelsY)) {
				double factor = MapLook.factor(client.options.getMouseSensitivity().getValue());
				//? if <1.21.11 {
				double pitchSign = client.options.getInvertYMouse().getValue() ? -1.0 : 1.0;
				//?} else {
				/*double pitchSign = client.options.getInvertMouseY().getValue() ? -1.0 : 1.0;
				*///?}
				MapMode.look(MapLook.degrees(pixelsX, factor), pitchSign * MapLook.degrees(pixelsY, factor));
			}
		}
		lastX = mouseX;
		lastY = mouseY;
		hasLast = true;
	}

	@Override
	//? if <1.21.11 {
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
	//?} else {
	/*public boolean mouseClicked(Click click, boolean doubled) {
	*///?}
		// The view stays open after a click, so the placed farm can be judged and placed again elsewhere.
		//? if <1.21.11 {
		if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
		//?} else {
		/*if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
		*///?}
			if (MapMode.capture()) {
				MapCapture.click(client);
			} else {
				DreamTableHologram.mapPlace();
			}
			return true;
		}
		// Other buttons drive whatever the player bound to them, as keys do.
		//? if <1.21.11 {
		Predicate<KeyBinding> bound = binding -> binding.matchesMouse(button);
		//?} else {
		/*Predicate<KeyBinding> bound = binding -> binding.matchesMouse(click);
		*///?}
		if (!act(bound)) {
			Move move = moveFor(bound);
			if (move != null) {
				held.add(move);
			}
		}
		return true;
	}

	@Override
	//? if <1.21.11 {
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		Move move = moveFor(binding -> binding.matchesMouse(button));
	//?} else {
	/*public boolean mouseReleased(Click click) {
		Move move = moveFor(binding -> binding.matchesMouse(click));
	*///?}
		if (move != null) {
			held.remove(move);
		}
		return true;
	}

	@Override
	//? if <1.21 {
	/*public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
	*///?} else {
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
	//?}
		MapMode.scroll(verticalAmount);
		return true;
	}

	@Override
	//? if <1.21.11 {
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		Predicate<KeyBinding> bound = binding -> binding.matchesKey(keyCode, scanCode);
	//?} else {
	/*public boolean keyPressed(KeyInput input) {
		Predicate<KeyBinding> bound = binding -> binding.matchesKey(input);
	*///?}
		// In the capture map its own keys come first, even over a movement key bound to the same one.
		if (MapMode.capture() && captureKey(bound)) {
			return true;
		}
		if (!MapMode.capture() && DreamTableHologram.canNudge()) {
			//? if <1.21.11 {
			if (HologramNudge.handleKey(keyCode, hasShiftDown(), MapMode.facing())) {
				return true;
			}
			//?} else {
			/*if (HologramNudge.handleKey(input.key(), shiftDown(), MapMode.facing())) {
				return true;
			}
			*///?}
		}
		if (act(bound)) {
			return true;
		}
		Move move = moveFor(bound);
		if (move != null) {
			held.add(move);
			return true;
		}
		//? if <1.21.11 {
		return super.keyPressed(keyCode, scanCode, modifiers);
		//?} else {
		/*return super.keyPressed(input);
		*///?}
	}

	/**
	 * The capture map's keys: the capture key leaves, Up grows the top and Down the bottom (Shift reverses them), and the confirm
	 * key opens the name step once the capture can be saved. A screen gets the OS repeats of a held key too, so a held Up or Down
	 * repeats by itself.
	 */
	private boolean captureKey(Predicate<KeyBinding> bound) {
		if (bound.test(DreamTableKeys.CAPTURE)) {
			close();
		} else if (bound.test(DreamTableKeys.CAPTURE_UP)) {
			//? if <1.21.11 {
			MapCapture.up(hasShiftDown());
			//?} else {
			/*MapCapture.up(shiftDown());
			*///?}
		} else if (bound.test(DreamTableKeys.CAPTURE_DOWN)) {
			//? if <1.21.11 {
			MapCapture.down(hasShiftDown());
			//?} else {
			/*MapCapture.down(shiftDown());
			*///?}
		} else if (bound.test(DreamTableKeys.CAPTURE_CONFIRM)) {
			if (MapCapture.confirmAccepted(confirmDown(client)) && MapCapture.canSave()) {
				openName();
			}
		} else {
			return false;
		}
		return true;
	}

	/** Runs the map's own action bound to the pressed key or button; false when it drives none. */
	private boolean act(Predicate<KeyBinding> bound) {
		if (bound.test(DreamTableKeys.MAP)) {
			close();
		} else if (MapMode.capture()) {
			// The farm placement's actions are not part of the capture map.
			return false;
		} else if (bound.test(DreamTableKeys.ROTATE)) {
			DreamTableHologram.rotate();
		} else if (bound.test(DreamTableKeys.MIRROR)) {
			DreamTableHologram.mirror();
		} else if (bound.test(DreamTableKeys.HOLOGRAM)) {
			DreamTableHologram.toggleGhosts();
		} else if (bound.test(DreamTableKeys.LAYERS)) {
			DreamTableHologram.toggleLayers();
		} else {
			return false;
		}
		return true;
	}

	@Override
	//? if <1.21.11 {
	public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
		Move move = moveFor(binding -> binding.matchesKey(keyCode, scanCode));
	//?} else {
	/*public boolean keyReleased(KeyInput input) {
		Move move = moveFor(binding -> binding.matchesKey(input));
	*///?}
		if (move != null) {
			held.remove(move);
			return true;
		}
		//? if <1.21.11 {
		return super.keyReleased(keyCode, scanCode, modifiers);
		//?} else {
		/*return super.keyReleased(input);
		*///?}
	}

	/** The movement a key or button drives, through the player's own bindings so a rebound one works too; null for others. */
	private Move moveFor(Predicate<KeyBinding> bound) {
		GameOptions options = client.options;
		if (bound.test(options.forwardKey)) {
			return Move.FORWARD;
		}
		if (bound.test(options.backKey)) {
			return Move.BACK;
		}
		if (bound.test(options.leftKey)) {
			return Move.LEFT;
		}
		if (bound.test(options.rightKey)) {
			return Move.RIGHT;
		}
		if (bound.test(options.jumpKey)) {
			return Move.UP;
		}
		if (bound.test(options.sneakKey)) {
			return Move.DOWN;
		}
		if (bound.test(options.sprintKey)) {
			return Move.FAST;
		}
		return null;
	}
}
