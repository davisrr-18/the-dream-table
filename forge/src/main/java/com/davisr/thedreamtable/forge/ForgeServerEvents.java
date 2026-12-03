package com.davisr.thedreamtable.forge;

//? if <1.21.11 {
//?} else {
/*import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.farm.GuardedGoal;
*///?}
import com.davisr.thedreamtable.platform.ServerEvents;
import com.mojang.brigadier.CommandDispatcher;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.entity.ai.goal.Goal;
*///?}
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
//? if <1.21.11 {
import net.minecraftforge.common.MinecraftForge;
//?} else {
/*import net.minecraftforge.common.util.Result;
*///?}
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
//? if <1.21.11 {
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
//?} else {
/*import net.minecraftforge.event.entity.EntityJoinLevelEvent;
*///?}
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
//? if <1.21.11 {
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
//?}

import java.util.function.BiConsumer;
import java.util.function.Consumer;

//? if <1.21.11 {
import static com.davisr.thedreamtable.forge.ForgePlatform.listen;

/** Forge's server lifecycle, tick and connection events. */
final class ForgeServerEvents implements ServerEvents {
	private static final IEventBus BUS = MinecraftForge.EVENT_BUS;

//?} else {
/*/^* Forge's server lifecycle, tick and connection events. Forge 61 events carry their own {@code BUS}. ^/
final class ForgeServerEvents implements ServerEvents {
*///?}
	@Override
	public void onServerStarting(Consumer<MinecraftServer> listener) {
		// Forge's ServerStartingEvent fires after the worlds load; this one fires before, like Fabric's SERVER_STARTING.
		//? if <1.21.11 {
		listen(BUS, ServerAboutToStartEvent.class, event -> listener.accept(event.getServer()));
		//?} else {
		/*ServerAboutToStartEvent.BUS.addListener(event -> listener.accept(event.getServer()));
		*///?}
	}

	@Override
	public void onServerStarted(Consumer<MinecraftServer> listener) {
		//? if <1.21.11 {
		listen(BUS, ServerStartedEvent.class, event -> listener.accept(event.getServer()));
		//?} else {
		/*ServerStartedEvent.BUS.addListener(event -> listener.accept(event.getServer()));
		*///?}
	}

	@Override
	public void onServerStopped(Consumer<MinecraftServer> listener) {
		//? if <1.21.11 {
		listen(BUS, ServerStoppedEvent.class, event -> listener.accept(event.getServer()));
		//?} else {
		/*ServerStoppedEvent.BUS.addListener(event -> listener.accept(event.getServer()));
		*///?}
	}

	@Override
	public void onTickEnd(Consumer<MinecraftServer> listener) {
		//? if <1.21 {
		/*listen(BUS, TickEvent.ServerTickEvent.class, event -> {
			if (event.phase == TickEvent.Phase.END) {
				listener.accept(event.getServer());
			}
		});
		*///?} elif 1.21.1 {
		listen(BUS, TickEvent.ServerTickEvent.Post.class, event -> listener.accept(event.getServer()));
		//?} else {
		/*TickEvent.ServerTickEvent.Post.BUS.addListener(event -> listener.accept(event.server()));
		*///?}
	}

	@Override
	public void onPlayerJoin(BiConsumer<ServerPlayerEntity, MinecraftServer> listener) {
		//? if <1.21.11 {
		listen(BUS, PlayerEvent.PlayerLoggedInEvent.class, event -> {
		//?} else {
		/*PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
		*///?}
			if (event.getEntity() instanceof ServerPlayerEntity player) {
				//? if <1.21.11 {
				listener.accept(player, player.server);
				//?} else {
				/*listener.accept(player, player.getEntityWorld().getServer());
				*///?}
			}
		});
	}

	@Override
	public void onCommandRegistration(Consumer<CommandDispatcher<ServerCommandSource>> listener) {
		//? if <1.21.11 {
		listen(BUS, RegisterCommandsEvent.class, event -> listener.accept(event.getDispatcher()));
		//?} else {
		/*RegisterCommandsEvent.BUS.addListener(event -> listener.accept(event.getDispatcher()));
		*///?}
	}

	@Override
	public void onBlockBreak(BlockBreakCheck check) {
		//? if <1.21.11 {
		listen(BUS, BlockEvent.BreakEvent.class, event -> {
		//?} else {
		/*// Forge 61 stops a break only when the result is DENY. Not canceled, so later listeners still see the event.
		BlockEvent.BreakEvent.BUS.addListener((BlockEvent.BreakEvent event) -> {
		*///?}
			if (event.getLevel() instanceof ServerWorld world && event.getPlayer() instanceof ServerPlayerEntity player
					&& !check.allows(world, player, event.getPos(), event.getState())) {
				//? if <1.21.11 {
				event.setCanceled(true);
				//?} else {
				/*event.setResult(Result.DENY);
				*///?}
			}
		});
	}

	@Override
	public void onExplosion(ExplosionFilter filter) {
		// Detonate fires after the explosion chose its blocks and before it destroys them; its list is the one the game uses.
		//? if <1.21.11 {
		listen(BUS, ExplosionEvent.Detonate.class, event -> {
		//?} else {
		/*ExplosionEvent.Detonate.BUS.addListener(event -> {
		*///?}
			if (event.getLevel() instanceof ServerWorld world) {
				filter.filter(world, event.getExplosion().getCausingEntity(), event.getAffectedBlocks());
			}
		});
	}

	//? if <1.21.11 {
	//?} else {
	/*private static boolean warnedUnguarded;

	*///?}
	@Override
	public void onEndermanGrief(EndermanCheck check) {
		//? if <1.21.11 {
		// The enderman's pickup goal asks this event (through ForgeEventFactory.getMobGriefingEvent); only a refusal sets a result.
		// Its place goal asks too, so only an empty-handed enderman is checked, as on Fabric.
		listen(BUS, EntityMobGriefingEvent.class, event -> {
			if (event.getEntity() instanceof EndermanEntity enderman && enderman.getCarriedBlock() == null
					&& enderman.getWorld() instanceof ServerWorld world && !check.allows(world, enderman)) {
				event.setResult(Event.Result.DENY);
		//?} else {
		/*// Forge 61 never asks EntityMobGriefingEvent from the enderman's pickup goal, so the goal itself is swapped for a
		// guarded one when the enderman joins a world. Its goals are rebuilt every time it loads, so each is wrapped once.
		EntityJoinLevelEvent.BUS.addListener((EntityJoinLevelEvent event) -> {
			if (event.getEntity() instanceof EndermanEntity enderman && event.getLevel() instanceof ServerWorld
					&& !GuardedGoal.guard(enderman.goalSelector, ForgeServerEvents::isPickUpGoal,
							() -> !(enderman.getEntityWorld() instanceof ServerWorld world) || check.allows(world, enderman))
					&& !warnedUnguarded) {
				// Once per run: a missing goal (renamed class, or a modpack removed it) would otherwise log on every enderman.
				warnedUnguarded = true;
				TheDreamTableMod.LOGGER.warn("An enderman ({}) has no block pickup goal that Protect My Farms can guard", enderman.getClass().getName());
		*///?}
			}
		});
	}

	//? if <1.21.11 {
	//?} else {
	/*/^* The pickup goal is a package-private inner class of the enderman, found by name: yarn's in development, Mojang's in the game. ^/
	private static boolean isPickUpGoal(Goal goal) {
		Class<?> type = goal.getClass();
		return type.getEnclosingClass() == EndermanEntity.class
				&& (type.getSimpleName().equals("PickUpBlockGoal") || type.getSimpleName().equals("EndermanTakeBlockGoal"));
	}

	*///?}
	@Override
	public void onPlayerDisconnect(BiConsumer<ServerPlayerEntity, MinecraftServer> listener) {
		//? if <1.21.11 {
		listen(BUS, PlayerEvent.PlayerLoggedOutEvent.class, event -> {
		//?} else {
		/*PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(event -> {
		*///?}
			if (event.getEntity() instanceof ServerPlayerEntity player) {
				//? if <1.21.11 {
				listener.accept(player, player.server);
				//?} else {
				/*listener.accept(player, player.getEntityWorld().getServer());
				*///?}
			}
		});
	}
}
