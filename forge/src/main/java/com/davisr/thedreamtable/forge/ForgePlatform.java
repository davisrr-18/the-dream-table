package com.davisr.thedreamtable.forge;

import com.davisr.thedreamtable.platform.Platform;
//? if <1.21.11 {
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
/*import net.minecraftforge.eventbus.api.bus.BusGroup;
*///?}

//? if <1.21.11 {
import java.util.function.Consumer;

/** Installs the Forge implementations of the platform seams. */
final class ForgePlatform {
//?} else {
/*/^* Installs the Forge implementations of the platform seams. Forge 61 events carry their own static {@code BUS}. ^/
final class ForgePlatform {
*///?}
	private ForgePlatform() {
	}

	//? if <1.21.11 {
	static ForgeServerNetwork install(IEventBus modBus) {
	//?} else {
	/*static ForgeServerNetwork install(BusGroup modBus) {
	*///?}
		ForgeServerNetwork network = new ForgeServerNetwork();
		Platform.install(new ForgePaths(), new ForgeBlockBreakGuard(), new ForgeBlockPlaceGuard(),
				network, new ForgeServerEvents(), new ForgeMenus(), new ForgeContent(modBus));
		Platform.installModInfo(new ForgeModInfo());
		return network;
	}

	//? if <1.21.11 {
	static void installClient(IEventBus modBus, ForgeServerNetwork network) {
		Platform.installClient(new ForgeClientNetwork(network), new ForgeClientEvents(modBus), new ForgeClientRendering(modBus));
	}

	/** Names the event type outright: Forge's lambda type lookup cannot always resolve it. Canceled events are skipped. */
	static <T extends Event> void listen(IEventBus bus, Class<T> type, Consumer<T> listener) {
		bus.addListener(EventPriority.NORMAL, false, type, listener);
	//?} else {
	/*static void installClient(BusGroup modBus, ForgeServerNetwork network) {
		Platform.installClient(new ForgeClientNetwork(network), new ForgeClientEvents(), new ForgeClientRendering(modBus));
	*///?}
	}
}
