package com.davisr.thedreamtable.client;

import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

/** The camera position, written once: 1.21.9 renamed {@code Camera.getPos} to {@code getCameraPos}. */
public final class Cameras {
	private Cameras() {
	}

	public static Vec3d pos(Camera camera) {
		//? if <1.21.11 {
		return camera.getPos();
		//?} else {
		/*return camera.getCameraPos();
		*///?}
	}
}
