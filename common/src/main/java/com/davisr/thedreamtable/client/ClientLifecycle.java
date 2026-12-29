package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.client.hologram.GhostRenderer;
import com.davisr.thedreamtable.client.map.MapMode;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.client.world.ClientWorld;

/**
 * Drops client state that belongs to one world: the table the hologram follows and the other farms' areas
 * when the world or dimension changes, and everything the server sent when the player leaves it.
 */
public final class ClientLifecycle {
	private static ClientWorld world;

	private ClientLifecycle() {
	}

	public static void register() {
		Platform.clientEvents().onTickEnd(client -> {
			if (client.world != world) {
				world = client.world;
				leaveWorld();
			}
		});
		// No leaveWorld here: Fabric raises this on the network thread and the hologram's buffers may only be freed on the
		// render thread. The tick above sees the world go away.
		Platform.clientEvents().onDisconnect(client -> leaveServer());
	}

	static void leaveWorld() {
		DreamTableHologram.clear();
		HologramNudge.reset();
		BuildProgressLine.clear();
		OtherFarms.clear();
		GhostRenderer.release();
	}

	static void leaveServer() {
		LoadedFarmsView.reset();
		CoopView.invalidate();
		TrackedFarmHud.clear();
		TableNotices.clear();
		MapMode.setServerCaptureForAll(false);
	}
}
