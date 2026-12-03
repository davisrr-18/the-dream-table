package com.davisr.thedreamtable.block;

import com.davisr.thedreamtable.network.TableNoticePayload;
import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.block.entity.TableBreakGuard;
import com.davisr.thedreamtable.farm.FarmAreas;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.registry.ModBlockEntities;
//? if <1.21 {
//?} else {
import com.mojang.serialization.MapCodec;
//?}
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
//? if <1.21 {
/*import net.minecraft.util.Hand;
*///?} else {
//?}
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.World;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public class DreamTableBlock extends BlockWithEntity {
	//? if <1.21 {
	//?} else {
	public static final MapCodec<DreamTableBlock> CODEC = createCodec(DreamTableBlock::new);

	//?}
	/** Plinth, pillar and top. The same for every facing; the crystals and the hologram above the top are not solid. */
	private static final VoxelShape SHAPE = VoxelShapes.union(
			Block.createCuboidShape(1.0, 0.0, 1.0, 15.0, 3.0, 15.0),
			Block.createCuboidShape(3.0, 3.0, 3.0, 13.0, 10.0, 13.0),
			Block.createCuboidShape(0.0, 10.0, 0.0, 16.0, 13.0, 16.0)
	);

	/** What attached blocks lean on: the shape, plus the full underside the table had before 1.6.2, so levers under it stay. */
	static final VoxelShape SIDES_SHAPE = VoxelShapes.union(SHAPE, Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 1.0, 16.0));

	public DreamTableBlock(Settings settings) {
		super(settings);
		setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH));
	}

	//? if <1.21 {
	//?} else {
	@Override
	protected MapCodec<? extends BlockWithEntity> getCodec() {
		return CODEC;
	}

	//?}
	/**
	 * A null state refuses the placement: BlockItem places nothing. On the server a table can't go inside a farm area, since
	 * builds, take-downs and finished farms keep their blocks as they are. The refused player is told, and their inventory is
	 * sent again, since the client predicted the placement from the same state.
	 */
	@Override
	public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
		if (ctx.getWorld() instanceof ServerWorld world && FarmAreas.of(world).reserved(world, ctx.getBlockPos())) {
			if (ctx.getPlayer() instanceof ServerPlayerEntity player) {
				TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.table_in_farm_area"));
				player.playerScreenHandler.syncState();
			}
			return null;
		}
		return getDefaultState().with(Properties.HORIZONTAL_FACING, ctx.getHorizontalPlayerFacing().getOpposite());
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(Properties.HORIZONTAL_FACING);
	}

	@Override
	//? if <1.21 {
	/*public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
	*///?} else {
	protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
	//?}
		return SHAPE;
	}

	@Override
	//? if <1.21 {
	/*public VoxelShape getSidesShape(BlockState state, BlockView world, BlockPos pos) {
	*///?} else {
	protected VoxelShape getSidesShape(BlockState state, BlockView world, BlockPos pos) {
	//?}
		return SIDES_SHAPE;
	}

	/** Runs on the client of the player who placed the table too: that copy knows its table is new, so it can show the idle hologram before the server's answer arrives. */
	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.onPlaced(world, pos, state, placer, stack);
		if (world.isClient() && world.getBlockEntity(pos) instanceof DreamTableBlockEntity table) {
			table.markPlacedHere();
		}
	}

	@Override
	//? if <1.21 {
	/*public BlockRenderType getRenderType(BlockState state) {
	*///?} else {
	protected BlockRenderType getRenderType(BlockState state) {
	//?}
		return BlockRenderType.MODEL;
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new DreamTableBlockEntity(pos, state);
	}

	/** A faint light mote now and then drifts up from the crystals above the table; the client skips it when particles are minimal. */
	@Override
	public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
		if (random.nextInt(8) == 0) {
			//? if <1.21.11 {
			world.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 1.05,
			//?} else {
			/*world.addParticleClient(ParticleTypes.END_ROD, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 1.05,
			*///?}
					pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5, 0.0, 0.01 + random.nextDouble() * 0.01, 0.0);
		}
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		if (world.isClient()) {
			return null;
		}
		//? if <1.21 {
		/*return checkType(type, ModBlockEntities.DREAM_TABLE.get(), DreamTableBlockEntity::tick);
		*///?} else {
		return validateTicker(type, ModBlockEntities.DREAM_TABLE.get(), DreamTableBlockEntity::tick);
		//?}
	}

	//? if <1.21 {
	/*@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		// Only the server owns the sessions: the client's copy gets this call too when the server's block change arrives.
		if (!world.isClient() && !state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof DreamTableBlockEntity table) {
			table.onBroken(world);
		}
		super.onStateReplaced(state, world, pos, newState, moved);
	}

	/^*
	 * Whoever starts to break the table is told why they can't when another player has materials or work here
	 * ({@link TableBreakGuard}, which also enforces it when the break completes), or else what it costs when a build is running.
	 ^/
	@Override
	public void onBlockBreakStart(BlockState state, World world, BlockPos pos, PlayerEntity player) {
	*///?} elif 1.21.1 {
	@Override
	protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		// Only the server owns the sessions: the client's copy gets this call too when the server's block change arrives.
		if (!world.isClient() && !state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof DreamTableBlockEntity table) {
			table.onBroken(world);
		}
		super.onStateReplaced(state, world, pos, newState, moved);
	}

	/**
	 * Whoever starts to break the table is told why they can't when another player has materials or work here
	 * ({@link TableBreakGuard}, which also enforces it when the break completes), or else what it costs when a build is running.
	 */
	@Override
	protected void onBlockBreakStart(BlockState state, World world, BlockPos pos, PlayerEntity player) {
	//?} else {
	/*/^
	 * The break hook is DreamTableBlockEntity.onBlockReplaced, not Block.onStateReplaced: on 1.21.11 WorldChunk removes the
	 * block entity before onStateReplaced runs, so the table is no longer in the world there. Changes that skip the hook
	 * (/setblock, /fill, structures) are settled at the end of the tick (DreamTableBlockEntity.settleReplaced).
	 ^/

	/^*
	 * Whoever starts to break the table is told why they can't when another player has materials or work here
	 * ({@link TableBreakGuard}, which also enforces it when the break completes), or else what it costs when a build is running.
	 ^/
	@Override
	protected void onBlockBreakStart(BlockState state, World world, BlockPos pos, PlayerEntity player) {
	*///?}
		if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer
				&& world.getBlockEntity(pos) instanceof DreamTableBlockEntity table) {
			Optional<TableBreakGuard.Claim> blocker = TableBreakGuard.blockerAt(serverWorld, serverPlayer, pos);
			if (blocker.isPresent()) {
				TableBreakGuard.tell(serverWorld, serverPlayer, blocker.get());
			} else if (table.hasBuildInProgress()) {
				TableNoticePayload.problem(serverPlayer, Text.translatable("gui.the_dream_table.break_warning"));
			}
		}
	}

	@Override
	//? if <1.21 {
	/*public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer && world.getBlockEntity(pos) instanceof DreamTableBlockEntity table) {
	*///?} elif 1.21.1 {
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer && world.getBlockEntity(pos) instanceof DreamTableBlockEntity table) {
	//?} else {
	/*protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		if (!world.isClient() && player instanceof ServerPlayerEntity serverPlayer && world.getBlockEntity(pos) instanceof DreamTableBlockEntity table) {
	*///?}
			Platform.menus().open(serverPlayer, table);
		}
		return ActionResult.SUCCESS;
	}
}
