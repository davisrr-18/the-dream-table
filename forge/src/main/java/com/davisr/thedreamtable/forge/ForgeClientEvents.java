package com.davisr.thedreamtable.forge;

import com.davisr.thedreamtable.platform.ClientEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
//? if <1.21.11 {
import net.minecraftforge.common.MinecraftForge;
//?} else {
//?}
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
//? if <1.21.11 {
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
//?}

import java.util.function.Consumer;

//? if <1.21.11 {
import static com.davisr.thedreamtable.forge.ForgePlatform.listen;

/** Forge's client tick, connection, input and resource events. Only loaded by the client setup. */
final class ForgeClientEvents implements ClientEvents {
	private static final IEventBus BUS = MinecraftForge.EVENT_BUS;

	private final IEventBus modBus;

	ForgeClientEvents(IEventBus modBus) {
		this.modBus = modBus;
	}

//?} else {
/*/^*
 * Forge's client tick, connection, input and resource events. Only loaded by the client setup. Forge 61 events carry
 * their own {@code BUS}; the registration events are no longer on a mod bus.
 ^/
final class ForgeClientEvents implements ClientEvents {
*///?}
	@Override
	public void onTickEnd(Consumer<MinecraftClient> listener) {
		//? if <1.21 {
		/*listen(BUS, TickEvent.ClientTickEvent.class, event -> {
			if (event.phase == TickEvent.Phase.END) {
				listener.accept(MinecraftClient.getInstance());
			}
		});
		*///?} elif 1.21.1 {
		listen(BUS, TickEvent.ClientTickEvent.Post.class, event -> listener.accept(MinecraftClient.getInstance()));
		//?} else {
		/*TickEvent.ClientTickEvent.Post.BUS.addListener(event -> listener.accept(MinecraftClient.getInstance()));
		*///?}
	}

	@Override
	public void onJoin(Consumer<MinecraftClient> listener) {
		//? if <1.21.11 {
		listen(BUS, ClientPlayerNetworkEvent.LoggingIn.class, event -> listener.accept(MinecraftClient.getInstance()));
		//?} else {
		/*ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(event -> listener.accept(MinecraftClient.getInstance()));
		*///?}
	}

	@Override
	public void onDisconnect(Consumer<MinecraftClient> listener) {
		//? if <1.21.11 {
		listen(BUS, ClientPlayerNetworkEvent.LoggingOut.class, event -> listener.accept(MinecraftClient.getInstance()));
		//?} else {
		/*ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> listener.accept(MinecraftClient.getInstance()));
		*///?}
	}

	@Override
	public void onUseBlock(UseBlockListener listener) {
		//? if <1.21.11 {
		listen(BUS, PlayerInteractEvent.RightClickBlock.class, event -> {
		//?} else {
		/*// A listener that returns true cancels the event; a canceled event never reaches the later listeners.
		PlayerInteractEvent.RightClickBlock.BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
		*///?}
			ActionResult result = listener.use(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
			if (result != ActionResult.PASS) {
				//? if <1.21.11 {
				event.setCanceled(true);
				//?} else {
				//?}
				event.setCancellationResult(result);
				//? if <1.21.11 {
				//?} else {
				/*return true;
				*///?}
			}
			//? if <1.21.11 {
			//?} else {
			/*return false;
			*///?}
		});
	}

	@Override
	public KeyBinding registerKeyBinding(KeyBinding key) {
		//? if <1.21.11 {
		listen(modBus, RegisterKeyMappingsEvent.class, event -> event.register(key));
		//?} else {
		/*RegisterKeyMappingsEvent.BUS.addListener(event -> event.register(key));
		*///?}
		return key;
	}

	@Override
	public void onResourcesReloaded(Identifier id, Consumer<ResourceManager> listener) {
		//? if <1.21.11 {
		listen(modBus, RegisterClientReloadListenersEvent.class,
		//?} else {
		/*RegisterClientReloadListenersEvent.BUS.addListener(
		*///?}
				event -> event.registerReloadListener((SynchronousResourceReloader) listener::accept));
	}
}
