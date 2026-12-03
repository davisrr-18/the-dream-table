package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.platform.RenderFrame;
//? if <1.21.11 {
import net.minecraft.client.render.RenderLayer;
//?} else {
/*import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
*///?}
import net.minecraft.client.render.VertexConsumer;
//? if <1.21.11 {
import net.minecraft.client.render.WorldRenderer;
//?} else {
/*import net.minecraft.client.render.VertexRendering;
*///?}
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.util.math.ColorHelper;
*///?}
import net.minecraft.util.math.Vec3d;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.util.shape.VoxelShapes;
*///?}

import java.util.function.Consumer;

/** Draws farm areas as box outlines in the world: the one place that sets up the camera-relative line drawing, shared by {@link OtherFarms} and {@link QueuedFarms}. */
final class AreaOutlines {
	private AreaOutlines() {
	}

	/** One box outline in a colour; each component is 0 to 1. */
	interface Outliner {
		void box(Box box, float red, float green, float blue, float alpha);
	}

	/** Runs {@code boxes} with an outliner that draws into this frame; draws nothing when the loader gave the frame no buffers. */
	static void draw(RenderFrame context, Consumer<Outliner> boxes) {
		if (context.consumers() == null || context.matrixStack() == null) {
			return;
		}
		//? if <1.21.11 {
		Vec3d camera = context.camera().getPos();
		//?} else {
		/*Vec3d camera = context.camera().getCameraPos();
		*///?}
		MatrixStack matrices = context.matrixStack();
		//? if <1.21.11 {
		VertexConsumer lines = context.consumers().getBuffer(RenderLayer.getLines());
		//?} else {
		/*VertexConsumer lines = context.consumers().getBuffer(RenderLayers.lines());
		// Lines carry their width per vertex in 1.21.11; the game's own selection outline uses this width.
		float width = MinecraftClient.getInstance().getWindow().getMinimumLineWidth();
		*///?}
		matrices.push();
		matrices.translate(-camera.x, -camera.y, -camera.z);
		//? if <1.21.11 {
		boxes.accept((box, red, green, blue, alpha) -> WorldRenderer.drawBox(matrices, lines, box, red, green, blue, alpha));
		//?} else {
		/*boxes.accept((box, red, green, blue, alpha) ->
				VertexRendering.drawOutline(matrices, lines, VoxelShapes.cuboid(box), 0.0, 0.0, 0.0, ColorHelper.fromFloats(alpha, red, green, blue), width));
		*///?}
		matrices.pop();
	}
}
