package com.davisr.thedreamtable.forge;

import com.davisr.thedreamtable.TheDreamTableClient;
//? if <1.21.11 {
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
/*import com.davisr.thedreamtable.registry.ModBlocks;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.BlockRenderLayers;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
*///?}

/** The client half of the Forge entrypoint, kept apart so a dedicated server never loads client classes. */
final class TheDreamTableForgeClient {
	private TheDreamTableForgeClient() {
	}

	//? if <1.21.11 {
	static void init(IEventBus modBus, ForgeServerNetwork network) {
	//?} else {
	/*static void init(BusGroup modBus, ForgeServerNetwork network) {
	*///?}
		ForgePlatform.installClient(modBus, network);
		TheDreamTableClient.init();
		//? if <1.21.11 {
		//?} else {
		/*// Forge 61's vanilla model deserializer does not read render_type from block model JSONs.
		FMLClientSetupEvent.getBus(modBus).addListener(event ->
				event.enqueueWork(() -> BlockRenderLayers.setRenderLayer(ModBlocks.DREAM_TABLE.get(), BlockRenderLayer.CUTOUT)));
		*///?}
	}
}
