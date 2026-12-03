package com.davisr.thedreamtable.forge;

import com.davisr.thedreamtable.platform.BlockBreakGuard;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
//? if <1.21.11 {
import net.minecraftforge.common.MinecraftForge;
//?} else {
/*import net.minecraftforge.common.util.Result;
*///?}
import net.minecraftforge.event.level.BlockEvent;

/** Asks Forge's block break event, which claim mods cancel. */
final class ForgeBlockBreakGuard implements BlockBreakGuard {
	@Override
	public boolean allowsBreak(ServerWorld world, PlayerEntity player, BlockPos pos, BlockState state) {
		//? if <1.21.11 {
		//?} else {
		/*BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(world, pos, state, player, Result.DEFAULT);
		*///?}
		// post returns true when a listener canceled the event.
		//? if <1.21.11 {
		return !MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(world, pos, state, player));
		//?} else {
		/*boolean canceled = BlockEvent.BreakEvent.BUS.post(event);
		return !canceled && !event.getResult().isDenied();
		*///?}
	}
}
