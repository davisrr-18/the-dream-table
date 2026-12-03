package com.davisr.thedreamtable.fabric.mixin;

import com.davisr.thedreamtable.fabric.FabricGriefHooks;
//? if <1.21.11 {
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Final;
//?} else {
/*import net.minecraft.util.math.BlockPos;
import net.minecraft.world.explosion.ExplosionImpl;
*///?}
import org.spongepowered.asm.mixin.Mixin;
//? if <1.21.11 {
import org.spongepowered.asm.mixin.Shadow;
//?} else {
//?}
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if <1.21.11 {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?} else {
/*import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
*///?}

/** Fabric API has no explosion event: this is the hook {@code ServerEvents.onExplosion} uses on Fabric. */
//? if <1.21.11 {
@Mixin(Explosion.class)
//?} else {
/*@Mixin(ExplosionImpl.class)
*///?}
abstract class ExplosionMixin {
	//? if <1.21.11 {
	@Shadow
	@Final
	private World world;

	/** Before the blocks of a server-side explosion are destroyed (and before the client is told which ones). */
	@Inject(method = "affectWorld(Z)V", at = @At("HEAD"))
	private void thedreamtable$filterBlocks(boolean particles, CallbackInfo info) {
		if (world instanceof ServerWorld serverWorld) {
			Explosion self = (Explosion) (Object) this;
			FabricGriefHooks.filterExplosion(serverWorld, self.getCausingEntity(), self.getAffectedBlocks());
		}
	//?} else {
	/*/^*
	 * Where the server-side explosion has chosen its blocks and nothing is destroyed yet. The returned list is the one
	 * {@code explode()} destroys, burns and counts, so removing positions here protects them from all three.
	 ^/
	@Inject(method = "getBlocksToDestroy()Ljava/util/List;", at = @At("RETURN"))
	private void thedreamtable$filterBlocks(CallbackInfoReturnable<List<BlockPos>> info) {
		ExplosionImpl self = (ExplosionImpl) (Object) this;
		FabricGriefHooks.filterExplosion(self.getWorld(), self.getCausingEntity(), info.getReturnValue());
	*///?}
	}
}
