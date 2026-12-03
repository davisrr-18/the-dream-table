package com.davisr.thedreamtable.client.hologram;

//? if <1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem;
//?} else {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
*///?}
import net.minecraft.client.render.BufferBuilder;
//? if <1.21 {
/*import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BufferBuilder.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
*///?} elif 1.21.1 {
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
//?} else {
/*import net.minecraft.client.render.BuiltBuffer;
*///?}
import net.minecraft.client.render.Tessellator;
//? if <1.21.11 {
import net.minecraft.client.render.VertexFormat;
//?} else {
//?}
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
//? if <1.21.11 {
//?} else {
/*import org.joml.Matrix4fc;
*///?}

import java.util.List;

/**
 * Draws the placement's outlines as quads from {@link PlacementOutline}: the farm's footprint frame, the aimed block's brackets
 * and beam, and the map's edge brackets. The ghost blocks are {@link GhostRenderer}'s.
 */
public final class OutlineRenderer {
	/** Half width of the frame per block of distance (about four pixels across), and the plane it is cut at in front of the camera. */
	private static final double RIBBON_HALF_WIDTH = 0.0026;
	private static final double RIBBON_NEAR = 0.1;
	/** The aimed block's brackets and beam: widths as multiples of the frame's, and the most they widen in world blocks. */
	private static final double BRACKET_WIDTH_FACTOR = 4.0;
	private static final double BRACKET_MAX_HALF = 0.05;
	private static final double BEAM_WIDTH_FACTOR = 1.5;
	private static final double BEAM_MAX_HALF = 0.04;
	private static final double BEAM_HEIGHT = 1.5;
	/** The colour of the brackets on the map's edge blocks. */
	private static final float[] EDGE_RGB = {0.55F, 0.85F, 1.0F};
	/** The frame sits this far outside the footprint so the ghost blocks never hide it. */
	private static final double OUTLINE_GROW = 0.01;

	private OutlineRenderer() {
	}

	/**
	 * The farm's footprint as a frame of camera-facing ribbons, coloured by what the server said about the spot, and the
	 * aimed block marked with L-shaped corner brackets on its edges and a short fading beam above it when the player is still aiming (a null footprint draws only that mark). Ribbons keep one width on screen, so the frame reads the same near and far.
	 * There is no filled floor: under a farm with gaps in its lowest layer it looked like extra blocks.
	 */
	public static void drawOutline(MatrixStack matrices, Box footprint, BlockPos anchor, PlacementOutline.Status status, Vec3d camera, Vec3d forward) {
		float[] rgb = status.rgb();
		// The frame is drawn as ribbons that face the camera and widen with distance, so it keeps one width on screen
		// and never splits or stretches; the aimed block gets corner brackets and a short beam that fades upward, and only the beam is translucent.
		//? if <1.21.11 {
		RenderSystem.enableDepthTest();
		RenderSystem.disableCull();
		RenderSystem.setShader(GameRenderer::getPositionColorProgram);
		//?} else {
		//?}
		Matrix4f matrix = matrices.peek().getPositionMatrix();
		//? if <1.21.11 {
		//?} else {
		/*Matrix4f view = GhostDraw.view();
		*///?}
		// One buffer at a time: the passes share the tessellator's memory, so each is drawn before the next is begun.
		if (footprint != null) {
			//? if <1.21 {
			/*BufferBuilder frame = GhostRenderer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
			*///?} elif 1.21.1 {
			BufferBuilder frame = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
			//?} else {
			/*BufferBuilder frame = colorBuffer();
			*///?}
			emit(frame, matrix, PlacementOutline.ribbons(footprint.expand(OUTLINE_GROW), camera, forward, RIBBON_NEAR, RIBBON_HALF_WIDTH), rgb);
			//? if <1.21.11 {
			drawPass(frame, false);
			//?} else {
			/*drawColor(GhostDraw.SOLID, frame, view);
			*///?}
		}
		if (anchor != null) {
			// The block's corners are bracketed right on its edges, and a beam fading upward finds the spot from far away.
			//? if <1.21 {
			/*BufferBuilder brackets = GhostRenderer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
			*///?} elif 1.21.1 {
			BufferBuilder brackets = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
			//?} else {
			/*BufferBuilder brackets = colorBuffer();
			*///?}
			emit(brackets, matrix, PlacementOutline.brackets(anchor, camera, forward, RIBBON_NEAR, RIBBON_HALF_WIDTH * BRACKET_WIDTH_FACTOR, BRACKET_MAX_HALF), rgb);
			//? if <1.21 {
			/*drawPass(brackets, false);
			BufferBuilder beam = GhostRenderer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
			*///?} elif 1.21.1 {
			drawPass(brackets, false);
			BufferBuilder beam = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
			//?} else {
			/*drawColor(GhostDraw.SOLID, brackets, view);
			BufferBuilder beam = colorBuffer();
			*///?}
			float[] alpha = {1.0F, 1.0F, 0.0F, 0.0F};
			for (Vec3d[] ribbon : PlacementOutline.beam(anchor, BEAM_HEIGHT, camera, forward, RIBBON_NEAR, RIBBON_HALF_WIDTH * BEAM_WIDTH_FACTOR, BEAM_MAX_HALF)) {
				for (int corner = 0; corner < ribbon.length; corner++) {
					//? if <1.21 {
					/*beam.vertex(matrix, (float) ribbon[corner].x, (float) ribbon[corner].y, (float) ribbon[corner].z).color(rgb[0], rgb[1], rgb[2], alpha[corner]).next();
					*///?} else {
					beam.vertex(matrix, (float) ribbon[corner].x, (float) ribbon[corner].y, (float) ribbon[corner].z).color(rgb[0], rgb[1], rgb[2], alpha[corner]);
					//?}
				}
			}
			//? if <1.21.11 {
			drawPass(beam, true);
			//?} else {
			/*drawColor(GhostDraw.TRANSLUCENT, beam, view);
			*///?}
		}
		//? if <1.21.11 {
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
		RenderSystem.disableBlend();
		//?} else {
		//?}
	}

	/**
	 * The map's reach: each ground block on its edge gets L brackets on all its corners, so the limit reads from any side. They
	 * are drawn over the terrain, so no block hides them. Blocks outside the view cone are skipped.
	 */
	public static void drawEdge(MatrixStack matrices, List<BlockPos> edge, Vec3d camera, Vec3d forward) {
		//? if <1.21.11 {
		RenderSystem.disableDepthTest();
		RenderSystem.disableCull();
		RenderSystem.setShader(GameRenderer::getPositionColorProgram);
		//?} else {
		//?}
		Matrix4f matrix = matrices.peek().getPositionMatrix();
		//? if <1.21 {
		/*BufferBuilder corners = GhostRenderer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
		*///?} elif 1.21.1 {
		BufferBuilder corners = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
		//?} else {
		/*BufferBuilder corners = colorBuffer();
		*///?}
		for (BlockPos pos : edge) {
			if (PlacementOutline.outsideView(Vec3d.ofCenter(pos).subtract(camera), forward)) {
				continue;
			}
			emit(corners, matrix, PlacementOutline.cornerBrackets(pos, camera, forward, RIBBON_NEAR, RIBBON_HALF_WIDTH * BRACKET_WIDTH_FACTOR, BRACKET_MAX_HALF), EDGE_RGB);
		}
		//? if <1.21.11 {
		drawPass(corners, false);
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
		RenderSystem.disableBlend();
		RenderSystem.enableDepthTest();
		//?} else {
		/*drawColor(GhostDraw.OVER_TERRAIN, corners, GhostDraw.view());
		*///?}
	}

	//? if <1.21.11 {
	/** Draws one finished buffer, solid (no blending, writes depth) or translucent (blended, no depth write). */
	private static void drawPass(BufferBuilder buffer, boolean translucent) {
	//?} else {
	/*private static BufferBuilder colorBuffer() {
		return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
	}

	/^* Draws one finished colour buffer with the pipeline; nothing when it holds no vertex. ^/
	private static void drawColor(RenderPipeline pipeline, BufferBuilder buffer, Matrix4fc view) {
	*///?}
		BuiltBuffer built = buffer.endNullable();
		//? if <1.21.11 {
		if (built == null) {
			return;
		//?} else {
		/*if (built != null) {
			GhostDraw.draw(pipeline, built, view, GhostDraw.WHITE);
		*///?}
		}
		//? if <1.21.11 {
		if (translucent) {
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();
			RenderSystem.depthMask(false);
		} else {
			RenderSystem.disableBlend();
			RenderSystem.depthMask(true);
		}
		BufferRenderer.drawWithGlobalProgram(built);
		//?} else {
		//?}
	}

	private static void emit(BufferBuilder buffer, Matrix4f matrix, List<Vec3d[]> ribbons, float[] rgb) {
		for (Vec3d[] ribbon : ribbons) {
			for (Vec3d corner : ribbon) {
				//? if <1.21 {
				/*buffer.vertex(matrix, (float) corner.x, (float) corner.y, (float) corner.z).color(rgb[0], rgb[1], rgb[2], 1.0F).next();
				*///?} else {
				buffer.vertex(matrix, (float) corner.x, (float) corner.y, (float) corner.z).color(rgb[0], rgb[1], rgb[2], 1.0F);
				//?}
			}
		}
	}
}
