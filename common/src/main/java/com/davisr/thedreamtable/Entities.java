package com.davisr.thedreamtable;

import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Entity accessors written once: 1.21.9 renamed {@code getWorld} and {@code getPos} to {@code getEntityWorld} and
 * {@code getEntityPos}, and dropped {@code getServerWorld} and the player's {@code getServer}. Each helper is the call
 * the version had.
 */
public final class Entities {
	private Entities() {
	}

	//? if <1.21.11 {
	public static World world(Entity entity) {
		return entity.getWorld();
	}

	public static ServerWorld serverWorld(ServerPlayerEntity player) {
		return player.getServerWorld();
	}

	public static MinecraftServer server(ServerPlayerEntity player) {
		return player.getServer();
	}

	public static Vec3d pos(Entity entity) {
		return entity.getPos();
	}
	//?} else {
	/*public static World world(Entity entity) {
		return entity.getEntityWorld();
	}

	public static ServerWorld serverWorld(ServerPlayerEntity player) {
		return player.getEntityWorld();
	}

	public static MinecraftServer server(ServerPlayerEntity player) {
		return player.getEntityWorld().getServer();
	}

	public static Vec3d pos(Entity entity) {
		return entity.getEntityPos();
	}
	*///?}
}
