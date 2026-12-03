package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.farm.FarmStep;
import com.davisr.thedreamtable.farm.FarmTemplate;
import net.minecraft.client.MinecraftClient;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.render.BlockRenderLayers;
*///?}
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
//? if <1.21.11 {
import net.minecraft.client.render.RenderLayers;
//?} else {
/*import net.minecraft.client.render.RenderLayer;
*///?}
import net.minecraft.client.render.VertexConsumer;
//? if <1.21.11 {
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
//?} else {
//?}
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
*///?}
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.RotationAxis;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.util.math.Vec3d;
*///?}

import java.util.HashMap;
import java.util.List;
import java.util.Map;

//? if <1.21.11 {
/**
 * A small turning model of the local player's chosen farm floating above the table, with their material swaps. Without
 * a chosen farm it draws the table's block hologram ({@link TableHologram}) instead. It draws the visible faces from {@link FarmFaces}, worked out once per farm, and only within {@link #RENDER_DISTANCE}
 * blocks, since a large farm or schematic can have thousands of blocks.
 */
public final class FarmMiniature implements BlockEntityRenderer<DreamTableBlockEntity> {
//?} else {
/*/^*
 * A small turning model of the local player's chosen farm floating above the table, with their material swaps. Without
 * a chosen farm it draws the table's block hologram ({@link TableHologram}) instead. It draws the visible faces from
 * {@link FarmFaces}, worked out once per farm, and only within {@link #RENDER_DISTANCE} blocks, since a large farm or
 * schematic can have thousands of blocks.
 * <p>
 * 1.21.11 renders block entities in two steps: {@link #updateRenderState} reads the table and the player's session into a
 * {@link State} (the only place that touches the block entity, and where {@code isRemoved()} is checked), then {@link #render}
 * submits quads from the state to the command queue.
 ^/
public final class FarmMiniature implements BlockEntityRenderer<DreamTableBlockEntity, FarmMiniature.State> {
*///?}
	private static final int RENDER_DISTANCE = 32;
	private static final float MAX_WIDTH = 1.4F;
	private static final float MAX_HEIGHT = 1.8F;
	private static final float LIFT = 1.5F;
	private static final float DEGREES_PER_TICK = 0.75F;
	private static final Map<String, Fit> FITS = new HashMap<>();

	//? if <1.21.11 {
	private final BlockRenderManager blocks;

	//?} else {
	//?}
	public FarmMiniature(BlockEntityRendererFactory.Context context) {
		//? if <1.21.11 {
		this.blocks = context.getRenderManager();
		//?} else {
		//?}
	}

	/** How to center and shrink a farm to fit above the table. */
	private record Fit(long signature, float centerX, float bottom, float centerZ, float scale) {
	}

	//? if <1.21.11 {
	//?} else {
	/*/^* What one frame draws. An empty part list without {@link #idleHologram} draws nothing: no session yet, no player, or the table is gone. ^/
	public static final class State extends BlockEntityRenderState {
		private List<FarmFaces.Part> parts = List.of();
		private Fit fit;
		private float time;
		private boolean idleHologram;
		/^* Whether the four crystals are drawn: they show on every table, with or without a session. ^/
		private boolean crystals;
	}

	*///?}
	@Override
	//? if <1.21.11 {
	public void render(DreamTableBlockEntity table, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
	//?} else {
	/*public State createRenderState() {
		return new State();
	}

	@Override
	public void updateRenderState(DreamTableBlockEntity table, State state, float tickProgress, Vec3d cameraPos,
			ModelCommandRenderer.CrumblingOverlayCommand crumblingOverlay) {
		BlockEntityRenderState.updateBlockEntityRenderState(table, state, crumblingOverlay);
		state.parts = List.of();
		state.idleHologram = false;
		state.crystals = false;
	*///?}
		PlayerEntity player = MinecraftClient.getInstance().player;
		// A broken table can stay in the renderer's list of unculled block entities: when its chunk section is left with only
		// air, the game rebuilds the section without updating that list, so the model would float there until the chunk unloads.
		if (player == null || table.getWorld() == null || table.isRemoved()) {
			return;
		}
		//? if <1.21.11 {
		float time = table.getWorld().getTime() + tickDelta;
		TableHologram.crystals(matrices, consumers, time, LightmapTextureManager.MAX_LIGHT_COORDINATE);
		//?} else {
		/*state.crystals = true;
		state.time = table.getWorld().getTime() + tickProgress;
		*///?}
		// Until the server sent it, this copy can't tell an idle table from one whose farm it hasn't heard of.
		if (!table.hasOwnSession()) {
			OwnSessions.want(table.getPos());
			//? if <1.21.11 {
			if (table.placedHere()) {
				TableHologram.draw(matrices, consumers, time);
			}
			//?} else {
			/*state.idleHologram = table.placedHere();
			*///?}
			return;
		}
		TableSession session = table.session(player);
		if (session.getSelectedFarm().isEmpty()) {
			//? if <1.21.11 {
			TableHologram.draw(matrices, consumers, time);
			//?} else {
			/*state.idleHologram = true;
			*///?}
			return;
		}
		// Null while a server schematic is on its way, or when the chosen file is gone.
		FarmTemplate template = session.template();
		if (template == null || template.steps().isEmpty()) {
			return;
		}
		//? if <1.21.11 {
		List<FarmFaces.Part> parts = FarmFaces.outside(template, session.swapKey(), session::swapState);
		Fit fit = fit(template);
		//?} else {
		/*state.parts = FarmFaces.outside(template, session.swapKey(), session::swapState);
		state.fit = fit(template);
	}

	@Override
	public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
		if (state.crystals) {
			TableHologram.crystals(matrices, queue, state.time, LightmapTextureManager.MAX_LIGHT_COORDINATE);
		}
		if (state.idleHologram) {
			TableHologram.draw(matrices, queue, state.time);
			return;
		}
		if (state.parts.isEmpty()) {
			return;
		}
		Fit fit = state.fit;
		*///?}
		matrices.push();
		//? if <1.21.11 {
		matrices.translate(0.5F, LIFT + 0.05F * (float) Math.sin(time * 0.05F), 0.5F);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * DEGREES_PER_TICK % 360.0F));
		//?} else {
		/*matrices.translate(0.5F, LIFT + 0.05F * (float) Math.sin(state.time * 0.05F), 0.5F);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.time * DEGREES_PER_TICK % 360.0F));
		*///?}
		matrices.scale(fit.scale(), fit.scale(), fit.scale());
		matrices.translate(-fit.centerX(), -fit.bottom(), -fit.centerZ());
		//? if <1.21.11 {
		for (FarmFaces.Part part : parts) {
		//?} else {
		/*for (FarmFaces.Part part : state.parts) {
		*///?}
			matrices.push();
			matrices.translate(part.pos().getX(), part.pos().getY(), part.pos().getZ());
			if (part.animated()) {
				//? if <1.21.11 {
				blocks.renderBlockAsEntity(part.state(), matrices, consumers, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
				//?} else {
				/*queue.submitBlock(matrices, part.state(), LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, 0);
				*///?}
			} else {
				//? if <1.21.11 {
				draw(part, matrices.peek(), consumers.getBuffer(RenderLayers.getEntityBlockLayer(part.state(), false)));
				//?} else {
				/*RenderLayer layer = BlockRenderLayers.getEntityBlockLayer(part.state());
				queue.submitCustom(matrices, layer, (entry, buffer) -> draw(part, entry, buffer));
				*///?}
			}
			matrices.pop();
		}
		matrices.pop();
	}

	private static void draw(FarmFaces.Part part, MatrixStack.Entry entry, VertexConsumer buffer) {
		for (int index = 0; index < part.quads().size(); index++) {
			int tint = part.tints()[index];
			float red = tint == -1 ? 1.0F : ((tint >> 16) & 255) / 255.0F;
			float green = tint == -1 ? 1.0F : ((tint >> 8) & 255) / 255.0F;
			float blue = tint == -1 ? 1.0F : (tint & 255) / 255.0F;
			//? if <1.21 {
			/*buffer.quad(entry, part.quads().get(index), red, green, blue, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
			*///?} else {
			buffer.quad(entry, part.quads().get(index), red, green, blue, 1.0F, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
			//?}
		}
	}

	private static Fit fit(FarmTemplate template) {
		Fit cached = FITS.get(template.id());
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
		float width = Math.max(high[0] - low[0], high[2] - low[2]) + 1;
		float height = high[1] - low[1] + 1;
		Fit fit = new Fit(signature, (low[0] + high[0] + 1) / 2.0F, low[1], (low[2] + high[2] + 1) / 2.0F, Math.min(MAX_WIDTH / width, MAX_HEIGHT / height));
		FITS.put(template.id(), fit);
		return fit;
	}

	@Override
	//? if <1.21.11 {
	public boolean rendersOutsideBoundingBox(DreamTableBlockEntity table) {
	//?} else {
	/*public boolean rendersOutsideBoundingBox() {
	*///?}
		return true;
	}

	@Override
	public int getRenderDistance() {
		return RENDER_DISTANCE;
	}
}
