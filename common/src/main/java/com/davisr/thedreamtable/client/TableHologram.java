package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.TheDreamTableMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.render.RenderLayers;
*///?}
import net.minecraft.client.render.VertexConsumer;
//? if <1.21.11 {
import net.minecraft.client.render.VertexConsumerProvider;
//?} else {
/*import net.minecraft.client.render.command.OrderedRenderCommandQueue;
*///?}
import net.minecraft.client.texture.Sprite;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.texture.SpriteAtlasTexture;
*///?}
import net.minecraft.client.util.math.MatrixStack;
//? if <1.21.11 {
import net.minecraft.screen.PlayerScreenHandler;
//?} else {
/*import net.minecraft.util.Atlases;
*///?}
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

	private static final int MAX_LIGHT = LightmapTextureManager.MAX_LIGHT_COORDINATE;
	/** Where the crystal stacks stand, in sixteenths of a block from the table's corner. */
	private static final float[][] CORNERS = {{1.25F, 1.25F}, {1.25F, 14.75F}, {14.75F, 1.25F}, {14.75F, 14.75F}};

	private TableHologram() {
	}

	//? if <1.21.11 {
	static void draw(MatrixStack matrices, VertexConsumerProvider consumers, float time) {
		VertexConsumer buffer = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE));
	//?} else {
	/*static void draw(MatrixStack matrices, OrderedRenderCommandQueue queue, float time) {
		RenderLayer layer = RenderLayers.entityCutoutNoCull(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
		Sprite cube = sprite("cube");
		Sprite crystal = sprite("crystal");
	*///?}
		matrices.push();
		// the cube turns slowly and bobs, and the crystal inside follows it
		matrices.translate(0.5F, 0.04F * (float) Math.sin(time * 0.06F), 0.5F);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(45.0F + time * 1.5F % 360.0F));
		//? if <1.21.11 {
		cube(matrices.peek(), buffer, sprite("cube"), 16.5F, 5.0F);
		//?} else {
		/*queue.submitCustom(matrices, layer, (entry, buffer) -> cube(entry, buffer, cube, 16.5F, 5.0F));
		*///?}
		// the crystal inside the cube turns on its own axis and bobs a little
		matrices.push();
		matrices.translate(0.0F, (19.0F + 0.5F * (float) Math.sin(time * 0.1F)) / 16, 0.0F);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 4.0F % 360.0F));
		matrices.translate(0.0F, -19.0F / 16, 0.0F);
		//? if <1.21.11 {
		cube(matrices.peek(), buffer, sprite("crystal"), 18.25F, 1.5F);
		//?} else {
		/*queue.submitCustom(matrices, layer, (entry, buffer) -> cube(entry, buffer, crystal, 18.25F, 1.5F));
		*///?}
		matrices.pop();
		matrices.pop();
	}

	private static Sprite sprite(String name) {
		//? if <1.21 {
		/*return MinecraftClient.getInstance().getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE)
				.apply(new Identifier(TheDreamTableMod.MOD_ID, "block/dream_table/" + name));
		*///?} elif 1.21.1 {
		return MinecraftClient.getInstance().getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE)
				.apply(Identifier.of(TheDreamTableMod.MOD_ID, "block/dream_table/" + name));
		//?} else {
		/*return MinecraftClient.getInstance().getAtlasManager().getAtlasTexture(Atlases.BLOCKS)
				.getSprite(Identifier.of(TheDreamTableMod.MOD_ID, "block/dream_table/" + name));
		*///?}
	}

	/** A cube centered on the table, {@code bottom} and {@code size} in sixteenths of a block. */
	private static void cube(MatrixStack.Entry entry, VertexConsumer buffer, Sprite sprite, float bottom, float size) {
		box(entry, buffer, sprite, bottom, size, size, MAX_LIGHT);
	}

	/** The four crystal stacks on the table's corners: each bobs and turns slowly on its own beat. They are not part of the block model so they can move. */
	//? if <1.21.11 {
	static void crystals(MatrixStack matrices, VertexConsumerProvider consumers, float time, int light) {
		VertexConsumer buffer = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE));
	//?} else {
	/*static void crystals(MatrixStack matrices, OrderedRenderCommandQueue queue, float time, int light) {
		RenderLayer layer = RenderLayers.entityCutoutNoCull(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
	*///?}
		Sprite sprite = sprite("crystal");
		for (int corner = 0; corner < CORNERS.length; corner++) {
			matrices.push();
			matrices.translate(CORNERS[corner][0] / 16, 0.03F * (float) Math.sin(time * 0.08F + corner * 1.6F), CORNERS[corner][1] / 16);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(45.0F + (corner % 2 == 0 ? 1 : -1) * time * 2.0F));
			//? if <1.21.11 {
			box(matrices.peek(), buffer, sprite, 15.0F, 0.7F, 0.8F, light);
			box(matrices.peek(), buffer, sprite, 15.8F, 1.8F, 1.6F, light);
			box(matrices.peek(), buffer, sprite, 17.4F, 0.7F, 1.2F, light);
			//?} else {
			/*queue.submitCustom(matrices, layer, (entry, buffer) -> {
				box(entry, buffer, sprite, 15.0F, 0.7F, 0.8F, light);
				box(entry, buffer, sprite, 15.8F, 1.8F, 1.6F, light);
				box(entry, buffer, sprite, 17.4F, 0.7F, 1.2F, light);
			});
			*///?}
			matrices.pop();
		}
	}

	private static void box(MatrixStack.Entry entry, VertexConsumer buffer, Sprite sprite, float bottom, float width, float height, int light) {
		float[] u = {sprite.getMinU(), sprite.getMinU(), sprite.getMaxU(), sprite.getMaxU()};
		float[] v = {sprite.getMinV(), sprite.getMaxV(), sprite.getMaxV(), sprite.getMinV()};
		for (float[][] face : FACES) {
			for (int corner = 0; corner < face.length; corner++) {
				float[] at = face[corner];
				// the normal points up on every face, so the entity shading leaves the light evenly bright
				//? if <1.21 {
				/*buffer.vertex(entry.getPositionMatrix(), (at[0] - 0.5F) * width / 16, (bottom + at[1] * height) / 16, (at[2] - 0.5F) * width / 16)
				*///?} else {
				buffer.vertex(entry, (at[0] - 0.5F) * width / 16, (bottom + at[1] * height) / 16, (at[2] - 0.5F) * width / 16)
				//?}
						.color(255, 255, 255, 255)
						.texture(u[corner], v[corner])
						.overlay(OverlayTexture.DEFAULT_UV)
						.light(light)
						//? if <1.21 {
						/*.normal(entry.getNormalMatrix(), 0.0F, 1.0F, 0.0F)
						.next();
						*///?} else {
						.normal(entry, 0.0F, 1.0F, 0.0F);
						//?}
			}
		}
	}
}
