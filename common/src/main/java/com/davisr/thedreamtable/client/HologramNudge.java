package com.davisr.thedreamtable.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.lwjgl.glfw.GLFW;

/**
 * Fine-positions an anchored, unstarted hologram one block at a time with the arrow keys (horizontal relative to the
 * view) and Shift + Up/Down (vertical). Polled directly on the arrow keys so it never conflicts with Capture Mode's
 * Up/Down bindings in the Controls screen.
 */
public final class HologramNudge {
	private static boolean upHeld;
	private static boolean downHeld;
	private static boolean leftHeld;
	private static boolean rightHeld;

	private HologramNudge() {
	}

	/** Horizontal cardinal facing closest to Minecraft yaw (0 = south, 90 = west, 180 = north, 270 = east). */
	public static Direction facingOf(double yaw) {
		return switch (Math.floorMod((int) Math.floor(yaw / 90.0 + 0.5), 4)) {
			case 1 -> Direction.WEST;
			case 2 -> Direction.NORTH;
			case 3 -> Direction.EAST;
			default -> Direction.SOUTH;
		};
	}

	/** Block delta for forward/right/up steps relative to a horizontal look direction. */
	public static BlockPos offset(Direction look, int forward, int right, int up) {
		Direction horizontal = look != null && look.getAxis().isHorizontal() ? look : Direction.SOUTH;
		Direction side = horizontal.rotateYClockwise();
		int dx = horizontal.getOffsetX() * forward + side.getOffsetX() * right;
		int dz = horizontal.getOffsetZ() * forward + side.getOffsetZ() * right;
		return new BlockPos(dx, up, dz);
	}

	/** World-view polling: edge-triggers each arrow key when a hologram is anchored and no screen is open. */
	public static void tick(MinecraftClient client) {
		if (client.currentScreen != null || client.player == null || !DreamTableHologram.canNudge()) {
			reset();
			return;
		}
		boolean up = pressed(client, GLFW.GLFW_KEY_UP);
		boolean down = pressed(client, GLFW.GLFW_KEY_DOWN);
		boolean left = pressed(client, GLFW.GLFW_KEY_LEFT);
		boolean right = pressed(client, GLFW.GLFW_KEY_RIGHT);
		boolean shift = pressed(client, GLFW.GLFW_KEY_LEFT_SHIFT) || pressed(client, GLFW.GLFW_KEY_RIGHT_SHIFT);
		Direction look = client.player.getHorizontalFacing();
		if (up && !upHeld) {
			apply(look, shift ? 0 : 1, 0, shift ? 1 : 0);
		}
		if (down && !downHeld) {
			apply(look, shift ? 0 : -1, 0, shift ? -1 : 0);
		}
		if (left && !leftHeld) {
			apply(look, 0, -1, 0);
		}
		if (right && !rightHeld) {
			apply(look, 0, 1, 0);
		}
		upHeld = up;
		downHeld = down;
		leftHeld = left;
		rightHeld = right;
	}

	/** Map-mode key handling: returns true when an arrow key nudged the anchored hologram. */
	public static boolean handleKey(int keyCode, boolean shift, Direction look) {
		if (!DreamTableHologram.canNudge()) {
			return false;
		}
		return switch (keyCode) {
			case GLFW.GLFW_KEY_UP -> {
				apply(look, shift ? 0 : 1, 0, shift ? 1 : 0);
				yield true;
			}
			case GLFW.GLFW_KEY_DOWN -> {
				apply(look, shift ? 0 : -1, 0, shift ? -1 : 0);
				yield true;
			}
			case GLFW.GLFW_KEY_LEFT -> {
				apply(look, 0, -1, 0);
				yield true;
			}
			case GLFW.GLFW_KEY_RIGHT -> {
				apply(look, 0, 1, 0);
				yield true;
			}
			default -> false;
		};
	}

	public static void reset() {
		upHeld = false;
		downHeld = false;
		leftHeld = false;
		rightHeld = false;
	}

	private static void apply(Direction look, int forward, int right, int up) {
		BlockPos delta = offset(look, forward, right, up);
		DreamTableHologram.nudge(delta.getX(), delta.getY(), delta.getZ());
	}

	private static boolean pressed(MinecraftClient client, int keyCode) {
		//? if <1.21.11 {
		return InputUtil.isKeyPressed(client.getWindow().getHandle(), keyCode);
		//?} else {
		/*return InputUtil.isKeyPressed(client.getWindow(), keyCode);
		*///?}
	}
}
