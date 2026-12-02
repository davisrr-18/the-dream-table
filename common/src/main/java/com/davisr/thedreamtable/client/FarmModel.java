package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.farm.FarmStep;
import com.davisr.thedreamtable.farm.FarmTemplate;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.util.math.MatrixStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Shared bounds and block-part drawing for turning 3D farm models in the world and in the menu. */
public final class FarmModel {
	private static final Map<String, Bounds> BOUNDS = new HashMap<>();

	private FarmModel() {
	}

	/** Center and span of a template's steps in blocks, cached per template id and signature. */
	public record Bounds(long signature, float centerX, float centerY, float bottom, float centerZ, float width, float diagonal, float height) {
	}

	public static Bounds bounds(FarmTemplate template) {
		Bounds cached = BOUNDS.get(template.id());
		long signature = template.signature();
		if (cached != null && cached.signature() == signature) {
			return cached;
		}
		int[] low = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
		int[] high = {Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
		for (FarmStep step : template.steps()) {
			int[] at = {step.x(), step.y(), step.z()};
			for (int axis = 0; axis < 3; axis++) {
				low[axis] = Math.min(low[axis], at[axis]);
				high[axis] = Math.max(high[axis], at[axis]);
			}
		}
		float spanX = high[0] - low[0] + 1;
		float spanY = high[1] - low[1] + 1;
		float spanZ = high[2] - low[2] + 1;
		Bounds bounds = new Bounds(signature, (low[0] + high[0] + 1) / 2.0F, (low[1] + high[1] + 1) / 2.0F, low[1],
				(low[2] + high[2] + 1) / 2.0F, Math.max(spanX, spanZ), (float) Math.hypot(spanX, spanZ), spanY);
		BOUNDS.put(template.id(), bounds);
		return bounds;
	}

	public static void drawParts(BlockRenderManager blocks, List<FarmFaces.Part> parts, MatrixStack matrices, VertexConsumerProvider consumers) {
		for (FarmFaces.Part part : parts) {
			matrices.push();
			matrices.translate(part.pos().getX(), part.pos().getY(), part.pos().getZ());
			if (part.animated()) {
				blocks.renderBlockAsEntity(part.state(), matrices, consumers, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
			} else {
				drawPart(part, matrices.peek(), consumers.getBuffer(RenderLayers.getEntityBlockLayer(part.state(), false)));
			}
			matrices.pop();
		}
	}

	private static void drawPart(FarmFaces.Part part, MatrixStack.Entry entry, VertexConsumer buffer) {
		for (int index = 0; index < part.quads().size(); index++) {
			int tint = part.tints()[index];
			float red = tint == -1 ? 1.0F : ((tint >> 16) & 255) / 255.0F;
			float green = tint == -1 ? 1.0F : ((tint >> 8) & 255) / 255.0F;
			float blue = tint == -1 ? 1.0F : (tint & 255) / 255.0F;
			buffer.quad(entry, part.quads().get(index), red, green, blue, 1.0F, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
		}
	}
}
