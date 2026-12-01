package com.davisr.thedreamtable.fabric;

import com.davisr.thedreamtable.TheDreamTableClient;
import com.davisr.thedreamtable.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;

/** Fabric's client entrypoint: installs the client platform, then runs the loader-neutral client setup. */
public final class TheDreamTableFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		FabricPlatform.installClient();
		FabricHandshakeClient.register();
		TheDreamTableClient.init();
		// NeoForge and Forge read the layer from the model's render_type
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.DREAM_TABLE.get(), RenderLayer.getCutout());
	}
}
