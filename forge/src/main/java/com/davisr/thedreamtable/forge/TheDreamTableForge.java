package com.davisr.thedreamtable.forge;

import com.davisr.thedreamtable.TheDreamTableMod;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge's entrypoint: installs the platform, then runs the loader-neutral setup, and the client's on a client. */
@Mod(TheDreamTableMod.MOD_ID)
public final class TheDreamTableForge {
	//? if <1.21 {
	/*// No-arg constructor: NeoForge 47.1 (forked before Forge 47.2) cannot inject the loading context.
	@SuppressWarnings("removal")
	public TheDreamTableForge() {
		FMLJavaModLoadingContext context = FMLJavaModLoadingContext.get();
		ForgeServerNetwork network = ForgePlatform.install(context.getModEventBus());
	*///?} elif 1.21.1 {
	public TheDreamTableForge(FMLJavaModLoadingContext context) {
		ForgeServerNetwork network = ForgePlatform.install(context.getModEventBus());
	//?} else {
	/*public TheDreamTableForge(FMLJavaModLoadingContext context) {
		ForgeServerNetwork network = ForgePlatform.install(context.getModBusGroup());
	*///?}
		TheDreamTableMod.init();
		// Every payload is registered by now; Forge needs the whole channel at once.
		network.build();
		if (FMLEnvironment.dist.isClient()) {
			//? if <1.21.11 {
			TheDreamTableForgeClient.init(context.getModEventBus(), network);
			//?} else {
			/*TheDreamTableForgeClient.init(context.getModBusGroup(), network);
			*///?}
		}
	}
}
