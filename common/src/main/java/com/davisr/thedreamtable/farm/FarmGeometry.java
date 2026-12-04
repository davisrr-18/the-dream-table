package com.davisr.thedreamtable.farm;

import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.block.enums.StairShape;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class FarmGeometry {
	public static final int FORWARD_GAP = 2;
	public static final int AIM_RANGE = 48;
	/** The flip a mirrored farm gets before it is turned: east and west swap, in the template's own frame. */
	public static final BlockMirror MIRROR = BlockMirror.FRONT_BACK;

	private FarmGeometry() {
	}

	/** Whether a farm anchored at {@code anchor} is within the reach a table places farms at. */
	public static boolean withinReach(BlockPos table, BlockPos anchor) {
		return anchor.getSquaredDistance(table) <= (double) AIM_RANGE * AIM_RANGE;
	}

	public static BlockRotation rotation(Direction facing) {
		return switch (facing) {
			case EAST -> BlockRotation.COUNTERCLOCKWISE_90;
			case WEST -> BlockRotation.CLOCKWISE_90;
			case NORTH -> BlockRotation.CLOCKWISE_180;
			default -> BlockRotation.NONE;
		};
	}

	/**
	 * Position of a step when the farm sits in front of the table. Here a mirror negates x about the table-side origin
	 * (there is no footprint to keep in place), which is not used for aimed farms.
	 */
	public static BlockPos toWorld(BlockPos table, Direction facing, boolean mirrored, FarmStep step) {
		BlockPos local = turn(step.x(), step.y(), step.z(), facing, mirrored);
		return table.offset(facing, FORWARD_GAP).add(local);
	}

	/** Position of a step when the farm is anchored at a block the player aimed at. Mirroring keeps the footprint in place. */
	public static BlockPos toAimed(BlockPos anchor, Direction facing, boolean mirrored, FarmTemplate template, FarmStep step) {
		BlockPos center = template.center();
		// Mirror inside the footprint (x -> mirrorSum - x), then measure from the center, so both orientations cover the same cells.
		int x = mirrored ? template.mirrorSum() - step.x() : step.x();
		BlockPos local = turn(x - center.getX(), step.y() - center.getY(), step.z() - center.getZ(), facing, false);
		return anchor.add(local);
	}

	/** Mirrors the offset when asked, then turns it to the facing. A block state must be {@link #orient}ed the same way. */
	private static BlockPos turn(int x, int y, int z, Direction facing, boolean mirrored) {
		return new BlockPos(mirrored ? -x : x, y, z).rotate(rotation(facing));
	}

	/** Continuous center in world space for unanchored placement, matching {@link #toWorld} on block centers. */
	public static Vec3d toWorldCenter(BlockPos table, Direction facing, boolean mirrored, double x, double y, double z) {
		double mx = mirrored ? 1.0 - x : x;
		Vec3d offset = rotateOffset(mx - 0.5, y - 0.5, z - 0.5, facing);
		BlockPos origin = table.offset(facing, FORWARD_GAP);
		return new Vec3d(origin.getX() + 0.5 + offset.x, origin.getY() + 0.5 + offset.y, origin.getZ() + 0.5 + offset.z);
	}

	/** Continuous center in world space for anchored placement, matching {@link #toAimed} on block centers. */
	public static Vec3d toAimedCenter(BlockPos anchor, Direction facing, boolean mirrored, FarmTemplate template, double x, double y, double z) {
		BlockPos center = template.center();
		double mx = mirrored ? (template.mirrorSum() + 1.0) - x : x;
		Vec3d offset = rotateOffset(mx - (center.getX() + 0.5), y - (center.getY() + 0.5), z - (center.getZ() + 0.5), facing);
		return new Vec3d(anchor.getX() + 0.5 + offset.x, anchor.getY() + 0.5 + offset.y, anchor.getZ() + 0.5 + offset.z);
	}

	private static Vec3d rotateOffset(double dx, double dy, double dz, Direction facing) {
		return switch (facing) {
			case EAST -> new Vec3d(dz, dy, -dx);
			case WEST -> new Vec3d(-dz, dy, dx);
			case NORTH -> new Vec3d(-dx, dy, -dz);
			default -> new Vec3d(dx, dy, dz);
		};
	}

	/** A template direction as it stands in the world: mirrored first when asked, then turned. Vertical directions stay vertical. */
	public static Direction orient(Direction entityFacing, Direction farmFacing, boolean mirrored) {
		Direction result = mirrored ? MIRROR.apply(entityFacing) : entityFacing;
		return rotation(farmFacing).rotate(result);
	}

	/**
	 * A template block state as it stands in the world: mirrored first when asked, then turned, the same order
	 * {@link #toAimed} uses for positions. Vanilla's chest mirroring only turns the facing and leaves the halves of a
	 * double chest on the side they were, which would split the pair, so left and right are swapped here; stairs get their
	 * corner fixed the same way.
	 */
	public static BlockState orient(BlockState state, Direction facing, boolean mirrored) {
		if (mirrored) {
			StairShape stairs = state.getBlock() instanceof StairsBlock ? state.get(StairsBlock.SHAPE) : null;
			state = state.mirror(MIRROR);
			if (stairs != null) {
				state = state.with(StairsBlock.SHAPE, mirrorStairShape(stairs));
			}
			if (state.getBlock() instanceof ChestBlock && state.contains(ChestBlock.CHEST_TYPE)) {
				ChestType type = state.get(ChestBlock.CHEST_TYPE);
				if (type != ChestType.SINGLE) {
					state = state.with(ChestBlock.CHEST_TYPE, type.getOpposite());
				}
			}
		}
		return state.rotate(rotation(facing));
	}

	/**
	 * Vanilla's stairs mirroring leaves the corner on the wrong side (verified against the block shapes): it keeps
	 * inner corners as they were and swaps outer corners only for stairs facing east or west. A mirror always puts the
	 * corner on the other side, so the shape is swapped here whatever vanilla did.
	 */
	private static StairShape mirrorStairShape(StairShape shape) {
		return switch (shape) {
			case INNER_LEFT -> StairShape.INNER_RIGHT;
			case INNER_RIGHT -> StairShape.INNER_LEFT;
			case OUTER_LEFT -> StairShape.OUTER_RIGHT;
			case OUTER_RIGHT -> StairShape.OUTER_LEFT;
			default -> shape;
		};
	}
}
