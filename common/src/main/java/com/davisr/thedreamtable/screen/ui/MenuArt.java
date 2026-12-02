package com.davisr.thedreamtable.screen.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Mobs drawn by the game itself, for the pictures of the menu. */
public final class MenuArt {
	/** The body turned so the face looks toward the front right. */
	private static final float YAW = 140.0F;
	private static final Map<EntityType<?>, LivingEntity> MOBS = new HashMap<>();
	private static net.minecraft.world.World world;

	private MenuArt() {
	}

	/** The mob that stands for a built-in farm, or null when its picture is the farm's item. */
	public static @Nullable EntityType<? extends LivingEntity> mobFor(String farm) {
		return switch (farm) {
			case "chicken" -> EntityType.CHICKEN;
			case "animal" -> EntityType.COW;
			case "creeper" -> EntityType.CREEPER;
			case "mob_dark_room" -> EntityType.ZOMBIE;
			case "iron_golem" -> EntityType.IRON_GOLEM;
			case "honey" -> EntityType.BEE;
			default -> null;
		};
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

	/** One mob per kind and world, never added to the world. */
	private static @Nullable LivingEntity create(EntityType<? extends LivingEntity> type) {
		net.minecraft.world.World current = MinecraftClient.getInstance().world;
		if (current != world) {
			MOBS.clear();
			world = current;
		}
		if (current == null) {
			return null;
		}
		return MOBS.computeIfAbsent(type, key -> {
			if (key.create(current) instanceof LivingEntity living) {
				living.setOnGround(true);
				return living;
			}
			return null;
		});
	}
}
