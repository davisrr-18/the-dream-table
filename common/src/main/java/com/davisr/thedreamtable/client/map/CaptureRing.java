package com.davisr.thedreamtable.client.map;

import com.davisr.thedreamtable.client.Cameras;
import com.davisr.thedreamtable.client.hologram.OutlineRenderer;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.platform.RenderFrame;
import com.davisr.thedreamtable.platform.RenderStage;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Draws the table's range ring in the capture map, as the placement map does (the same {@link MapTerrain.Ring} and edge
 * brackets), since the placement hologram that draws it there is switched off in the capture variant.
 */
public final class CaptureRing {
	private static MapTerrain.Ring ring;

	private CaptureRing() {
	}

	public static void register() {
		//? if <1.21.11 {
		Platform.clientRendering().onWorldRender(RenderStage.AFTER_TRANSLUCENT, CaptureRing::render);
		//?} else {
		/*// 1.21.11 has no after-translucent event: like the hologram, the ring draws at the end of the main pass.
		Platform.clientRendering().onWorldRender(RenderStage.END_MAIN, CaptureRing::render);
		*///?}
	}

	private static void render(RenderFrame context) {
		BlockPos table = MapMode.capture() ? MapMode.tablePos() : null;
		if (table == null || context.world() == null || context.matrixStack() == null) {
			ring = null;
			return;
		}
		ring = MapTerrain.follow(ring, context.world(), table);
		if (ring.edge().isEmpty()) {
			return;
		}
		Vec3d camera = Cameras.pos(context.camera());
		MatrixStack matrices = context.matrixStack();
		matrices.push();
		matrices.translate(-camera.x, -camera.y, -camera.z);
		OutlineRenderer.drawEdge(matrices, ring.edge(), camera, Cameras.forward(context.camera()));
		matrices.pop();
	}
}
