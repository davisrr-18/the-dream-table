package com.davisr.thedreamtable.farm;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.entity.decoration.GlowItemFrameEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.decoration.painting.PaintingVariant;
//? if <1.21 {
/*import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
*///?} else {
import net.minecraft.registry.RegistryKeys;
//?}
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** Placement, attachment position and matching for item frames, glow item frames and paintings. */
final class HangingEntities {
	private HangingEntities() {
	}

	static boolean isHanging(EntityType<?> type) {
		return type == EntityType.ITEM_FRAME || type == EntityType.GLOW_ITEM_FRAME || type == EntityType.PAINTING;
	}

	static @Nullable Entity create(ServerWorld world, FarmTemplate template, FarmSite site, FarmStep step) {
		if (step.entityFacing() == null) {
			return null;
		}
		Direction facing = site.orient(step.entityFacing());
		BlockPos attach = attachPos(world, template, site, step);
		if (step.entity() == EntityType.ITEM_FRAME) {
			return new ItemFrameEntity(world, attach, facing);
		}
		if (step.entity() == EntityType.GLOW_ITEM_FRAME) {
			return new GlowItemFrameEntity(world, attach, facing);
		}
		if (step.entity() == EntityType.PAINTING && facing.getAxis().isHorizontal()) {
			RegistryEntry<PaintingVariant> variant = paintingVariant(world, step.entityVariant());
			if (variant == null) {
				variant = defaultPaintingVariant(world);
			}
			return new PaintingEntity(world, attach, facing, variant);
		}
		return null;
	}

	static BlockPos attachPos(ServerWorld world, FarmTemplate template, FarmSite site, FarmStep step) {
		if (step.entity() != EntityType.PAINTING || step.entityFacing() == null) {
			return site.target(template, step);
		}
		RegistryEntry<PaintingVariant> variant = paintingVariant(world, step.entityVariant());
		if (variant == null) {
			return site.target(template, step);
		}
		return attachPos(template, site, step, widthBlocks(variant.value()), heightBlocks(variant.value()));
	}

	static BlockPos attachPos(FarmTemplate template, FarmSite site, FarmStep step, int width, int height) {
		Direction templateFacing = step.entityFacing();
		if (step.entity() != EntityType.PAINTING || templateFacing == null || !templateFacing.getAxis().isHorizontal()) {
			return site.target(template, step);
		}
		Direction worldFacing = site.orient(templateFacing);
		Direction templateRight = templateFacing.rotateYCounterclockwise();
		double tx = step.x() + (width % 2 == 0 && templateRight.getOffsetX() != 0 ? 0.0 : 0.5);
		double ty = step.y() + (height % 2 == 0 ? 0.0 : 0.5);
		double tz = step.z() + (width % 2 == 0 && templateRight.getOffsetZ() != 0 ? 0.0 : 0.5);
		Vec3d worldCenter = site.targetCenter(template, tx, ty, tz);
		Direction worldRight = worldFacing.rotateYCounterclockwise();
		int ax = MathHelper.floor(worldCenter.x - (width % 2 == 0 ? 0.5 * worldRight.getOffsetX() : 0.0));
		int ay = MathHelper.floor(worldCenter.y - (height % 2 == 0 ? 0.5 : 0.0));
		int az = MathHelper.floor(worldCenter.z - (width % 2 == 0 ? 0.5 * worldRight.getOffsetZ() : 0.0));
		return new BlockPos(ax, ay, az);
	}

	static @Nullable BlockPos attachedPosOf(Entity entity) {
		if (!(entity instanceof AbstractDecorationEntity deco)) {
			return null;
		}
		//? if <1.21 {
		/*return deco.getDecorationBlockPos();
		*///?} else {
		return deco.getAttachedBlockPos();
		//?}
	}

	static @Nullable Direction facingOf(Entity entity) {
		return entity instanceof AbstractDecorationEntity deco ? deco.getHorizontalFacing() : null;
	}

	static @Nullable String variantOf(Entity entity) {
		if (entity instanceof PaintingEntity painting) {
			return painting.getVariant().getKey().map(key -> key.getValue().toString()).orElse(null);
		}
		return null;
	}

	/** Resolved variant id in {@code world}, or {@code null} when missing or unregistered so spawn and match agree. */
	static @Nullable String resolvedVariantId(ServerWorld world, FarmStep step) {
		if (step.entity() != EntityType.PAINTING || step.entityFacing() == null) {
			return null;
		}
		RegistryEntry<PaintingVariant> variant = paintingVariant(world, step.entityVariant());
		return variant == null ? null : variant.getKey().map(key -> key.getValue().toString()).orElse(null);
	}

	static boolean matches(BlockPos attachPos, @Nullable Direction expectedFacing, @Nullable String expectedVariant,
			BlockPos entitySpot, @Nullable Direction entityFacing, @Nullable String entityVariant) {
		if (!entitySpot.equals(attachPos)) {
			return false;
		}
		if (expectedFacing != null && entityFacing != expectedFacing) {
			return false;
		}
		return expectedVariant == null || expectedVariant.equals(entityVariant);
	}

	private static @Nullable RegistryEntry<PaintingVariant> paintingVariant(ServerWorld world, @Nullable String variantId) {
		if (variantId == null) {
			return null;
		}
		Identifier id = Identifier.tryParse(variantId);
		if (id == null) {
			return null;
		}
		//? if <1.21 {
		/*return Registries.PAINTING_VARIANT.getEntry(RegistryKey.of(RegistryKeys.PAINTING_VARIANT, id)).orElse(null);
		*///?} elif 1.21.1 {
		return world.getRegistryManager().get(RegistryKeys.PAINTING_VARIANT).getEntry(id).orElse(null);
		//?} else {
		/*return world.getRegistryManager().getOrThrow(RegistryKeys.PAINTING_VARIANT).getEntry(id).orElse(null);
		*///?}
	}

	private static RegistryEntry<PaintingVariant> defaultPaintingVariant(ServerWorld world) {
		//? if <1.21 {
		/*return Registries.PAINTING_VARIANT.getEntry(RegistryKey.of(RegistryKeys.PAINTING_VARIANT, Identifier.tryParse("minecraft:kebab")))
				.orElseGet(() -> Registries.PAINTING_VARIANT.streamEntries().findFirst().orElseThrow());
		*///?} elif 1.21.1 {
		var registry = world.getRegistryManager().get(RegistryKeys.PAINTING_VARIANT);
		return registry.getEntry(Identifier.ofVanilla("kebab"))
				.orElseGet(() -> registry.streamEntries().findFirst().orElseThrow());
		//?} else {
		/*var registry = world.getRegistryManager().getOrThrow(RegistryKeys.PAINTING_VARIANT);
		return registry.getEntry(Identifier.ofVanilla("kebab"))
				.orElseGet(() -> registry.streamEntries().findFirst().orElseThrow());
		*///?}
	}

	private static int widthBlocks(PaintingVariant variant) {
		//? if <1.21 {
		/*return Math.max(1, variant.getWidth() / 16);
		*///?} else {
		return variant.width();
		//?}
	}

	private static int heightBlocks(PaintingVariant variant) {
		//? if <1.21 {
		/*return Math.max(1, variant.getHeight() / 16);
		*///?} else {
		return variant.height();
		//?}
	}
}
