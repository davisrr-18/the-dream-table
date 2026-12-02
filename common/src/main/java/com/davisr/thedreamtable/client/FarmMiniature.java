package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.farm.FarmTemplate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.RotationAxis;

import java.util.List;

/**
 * A small turning model of the local player's chosen farm floating above the table, with their material swaps. Without
 * a chosen farm it draws the table's block hologram ({@link TableHologram}) instead. It draws the visible faces from {@link FarmFaces}, worked out once per farm, and only within {@link #RENDER_DISTANCE}
 * blocks, since a large farm or schematic can have thousands of blocks.
 */
public final class FarmMiniature implements BlockEntityRenderer<DreamTableBlockEntity> {
	private static final int RENDER_DISTANCE = 32;
	private static final float MAX_WIDTH = 1.4F;
	private static final float MAX_HEIGHT = 1.8F;
	private static final float LIFT = 1.5F;
	private static final float DEGREES_PER_TICK = 0.75F;

	private final BlockRenderManager blocks;

	public FarmMiniature(BlockEntityRendererFactory.Context context) {
		this.blocks = context.getRenderManager();
	}

	@Override
	public void render(DreamTableBlockEntity table, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
		PlayerEntity player = MinecraftClient.getInstance().player;
		// A broken table can stay in the renderer's list of unculled block entities: when its chunk section is left with only
		// air, the game rebuilds the section without updating that list, so the model would float there until the chunk unloads.
		if (player == null || table.getWorld() == null || table.isRemoved()) {
			return;
		}
		float time = table.getWorld().getTime() + tickDelta;
		TableHologram.crystals(matrices, consumers, time, LightmapTextureManager.MAX_LIGHT_COORDINATE);
		// Until the server sent it, this copy can't tell an idle table from one whose farm it hasn't heard of.
		if (!table.hasOwnSession()) {
			OwnSessions.want(table.getPos());
			if (table.placedHere()) {
				TableHologram.draw(matrices, consumers, time);
			}
			return;
		}
		TableSession session = table.session(player);
		if (session.getSelectedFarm().isEmpty()) {
			TableHologram.draw(matrices, consumers, time);
			return;
		}
		// Null while a server schematic is on its way, or when the chosen file is gone.
		FarmTemplate template = session.template();
		if (template == null || template.steps().isEmpty()) {
			return;
		}
		List<FarmFaces.Part> parts = FarmFaces.outside(template, session.swapKey(), session::swapState);
		FarmModel.Bounds bounds = FarmModel.bounds(template);
		float scale = Math.min(MAX_WIDTH / bounds.width(), MAX_HEIGHT / bounds.height());
		matrices.push();
		matrices.translate(0.5F, LIFT + 0.05F * (float) Math.sin(time * 0.05F), 0.5F);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * DEGREES_PER_TICK % 360.0F));
		matrices.scale(scale, scale, scale);
		matrices.translate(-bounds.centerX(), -bounds.bottom(), -bounds.centerZ());
		FarmModel.drawParts(blocks, parts, matrices, consumers);
		matrices.pop();
	}

	@Override
	public boolean rendersOutsideBoundingBox(DreamTableBlockEntity table) {
		return true;
	}

	@Override
	public int getRenderDistance() {
		return RENDER_DISTANCE;
	}
}
