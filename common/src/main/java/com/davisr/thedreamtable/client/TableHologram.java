package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.TheDreamTableMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Atlases;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * The see-through block and its crystal over an idle table. They are not part of the block model, because whether they
 * show depends on the local player's own session. The item model has the same two cubes.
 */
final class TableHologram {
	/** Each face as four corners of a unit cube, counter-clockwise from outside, starting at the texture's top left. */
	private static final float[][][] FACES = {
			{{1, 1, 0}, {1, 0, 0}, {0, 0, 0}, {0, 1, 0}},
			{{0, 1, 1}, {0, 0, 1}, {1, 0, 1}, {1, 1, 1}},
			{{0, 1, 0}, {0, 0, 0}, {0, 0, 1}, {0, 1, 1}},
			{{1, 1, 1}, {1, 0, 1}, {1, 0, 0}, {1, 1, 0}},
			{{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}},
			{{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}},
	};

	private TableHologram() {
	}

	static void draw(MatrixStack matrices, OrderedRenderCommandQueue queue) {
		RenderLayer layer = RenderLayers.entityCutoutNoCull(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
		Sprite cube = sprite("cube");
		Sprite crystal = sprite("crystal");
		matrices.push();
		matrices.translate(0.5F, 0.0F, 0.5F);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(45.0F));
		queue.submitCustom(matrices, layer, (entry, buffer) -> {
			cube(entry, buffer, cube, 16.5F, 5.0F);
			cube(entry, buffer, crystal, 18.25F, 1.5F);
		});
		matrices.pop();
	}

	private static Sprite sprite(String name) {
		return MinecraftClient.getInstance().getAtlasManager().getAtlasTexture(Atlases.BLOCKS)
				.getSprite(Identifier.of(TheDreamTableMod.MOD_ID, "block/dream_table/" + name));
	}

	/** A cube centered on the table, {@code bottom} and {@code size} in sixteenths of a block. */
	private static void cube(MatrixStack.Entry entry, VertexConsumer buffer, Sprite sprite, float bottom, float size) {
		float[] u = {sprite.getMinU(), sprite.getMinU(), sprite.getMaxU(), sprite.getMaxU()};
		float[] v = {sprite.getMinV(), sprite.getMaxV(), sprite.getMaxV(), sprite.getMinV()};
		for (float[][] face : FACES) {
			for (int corner = 0; corner < face.length; corner++) {
				float[] at = face[corner];
				// the normal points up on every face, so the entity shading leaves the light evenly bright
				buffer.vertex(entry, (at[0] - 0.5F) * size / 16, (bottom + at[1] * size) / 16, (at[2] - 0.5F) * size / 16)
						.color(255, 255, 255, 255)
						.texture(u[corner], v[corner])
						.overlay(OverlayTexture.DEFAULT_UV)
						.light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
						.normal(entry, 0.0F, 1.0F, 0.0F);
			}
		}
	}
}
