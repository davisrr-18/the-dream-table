package com.davisr.thedreamtable.screen.ui;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** The menu's pictures, drawn by the game itself: mobs and blocks as they look in the world. */
public final class MenuArt {
	/** The body turned so the face looks toward the front right. */
	private static final float YAW = 140.0F;
	private static final Map<EntityType<?>, LivingEntity> MOBS = new HashMap<>();
	private static World world;

	private MenuArt() {
	}

	/** Forgets the mobs and their world, so a world that was left is not kept in memory. */
	public static void forget() {
		MOBS.clear();
		world = null;
	}

	/** A mob standing in the box, its feet at the bottom. Nothing outside a world. */
	public static void mob(DrawContext context, EntityType<? extends LivingEntity> type, int x, int y, int width, int height) {
		LivingEntity mob = create(type);
		if (mob == null) {
			return;
		}
		float size = Math.min(height / (mob.getHeight() + 0.15F), width / (mob.getWidth() + 0.5F));
		mob.bodyYaw = mob.prevBodyYaw = YAW;
		mob.headYaw = mob.prevHeadYaw = YAW;
		mob.setYaw(YAW);
		mob.setPitch(0);
		Quaternionf tilt = new Quaternionf().rotateX((float) Math.toRadians(-18));
		Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI).mul(tilt);
		InventoryScreen.drawEntity(context, x + width / 2.0F, y + height, size, new Vector3f(), pose, tilt, mob);
	}

	/** A block seen from a corner, filling a square about {@code size} units wide. */
	public static void block(DrawContext context, BlockState state, int x, int y, int size) {
		MinecraftClient client = MinecraftClient.getInstance();
		context.getMatrices().push();
		context.getMatrices().translate(x + size / 2.0F, y + size / 2.0F, 150);
		float edge = size * 0.62F;
		context.getMatrices().scale(edge, -edge, edge);
		context.getMatrices().multiply(RotationAxis.POSITIVE_X.rotationDegrees(30));
		context.getMatrices().multiply(RotationAxis.POSITIVE_Y.rotationDegrees(225));
		context.getMatrices().translate(-0.5F, -0.5F, -0.5F);
		client.getBlockRenderManager().renderBlockAsEntity(state, context.getMatrices(), context.getVertexConsumers(), 0xF000F0, OverlayTexture.DEFAULT_UV);
		context.draw();
		context.getMatrices().pop();
	}

	/** One mob per kind and world, never added to the world. */
	private static LivingEntity create(EntityType<? extends LivingEntity> type) {
		World current = MinecraftClient.getInstance().world;
		if (current != world) {
			MOBS.clear();
			world = current;
		}
		if (current == null) {
			return null;
		}
		return MOBS.computeIfAbsent(type, key -> {
			Entity entity = key.create(current);
			return entity instanceof LivingEntity living ? living : null;
		});
	}
}
