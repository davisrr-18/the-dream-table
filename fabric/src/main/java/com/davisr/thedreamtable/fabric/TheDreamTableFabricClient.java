package com.davisr.thedreamtable.fabric;

import com.davisr.thedreamtable.TheDreamTableClient;
import com.davisr.thedreamtable.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.render.BlockRenderLayer;

/** Fabric's client entrypoint: installs the client platform, then runs the loader-neutral client setup. */
public final class TheDreamTableFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		FabricPlatform.installClient();
		FabricHandshakeClient.register();
		TheDreamTableClient.init();
		// NeoForge reads the layer from the model's render_type; Forge 61 registers it in TheDreamTableForgeClient.
		BlockRenderLayerMap.putBlock(ModBlocks.DREAM_TABLE.get(), BlockRenderLayer.CUTOUT);
	}
}
