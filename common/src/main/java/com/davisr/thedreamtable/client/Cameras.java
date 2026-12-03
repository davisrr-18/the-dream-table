package com.davisr.thedreamtable.client;

import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
//? if <1.21.11 {
import org.joml.Vector3f;
//?} else {
/*import org.joml.Vector3fc;
*///?}

/** The camera position and look, written once: 1.21.9 renamed {@code Camera.getPos} to {@code getCameraPos}, and 1.21.11 returns the look as a {@code Vector3fc}. */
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

	/** The camera's full look vector ({@code getHorizontalPlane}, despite its name). */
	public static Vec3d forward(Camera camera) {
		//? if <1.21.11 {
		Vector3f look = camera.getHorizontalPlane();
		//?} else {
		/*Vector3fc look = camera.getHorizontalPlane();
		*///?}
		return new Vec3d(look.x(), look.y(), look.z());
	}
}
