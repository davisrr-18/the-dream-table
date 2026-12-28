package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.block.entity.FarmCare;
import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.network.TableNoticePayload;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.DyeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Wool Farm controls beyond buying sheep: live shear status across dispensers, refilling shears from inventory,
 * and dyeing the flock inside the farm. Never loads an unloaded chunk.
 */
public final class FarmWool {
	private static final IdentityCache<FarmTemplate, List<FarmStep>> DISPENSERS = new IdentityCache<>();

	public record Status(boolean present, int dispensersReady, int dispensersTotal) {
		public static final Status NONE = new Status(false, 0, 0);

		public static Status unloaded(int total) {
			return new Status(true, FarmLoader.UNKNOWN, total);
		}

		public boolean loaded() {
			return present && dispensersReady >= 0;
		}
	}

	private FarmWool() {
	}

	public static boolean isWoolId(String farmId) {
		return FarmOptions.WOOL.id().equals(FarmTemplates.baseId(farmId));
	}

	public static List<FarmStep> dispensers(FarmTemplate template) {
		return DISPENSERS.get(template, t -> t.steps().stream()
				.filter(step -> !step.isEntity() && step.state() != null && step.state().getBlock() instanceof DispenserBlock)
				.toList());
	}

	public static Status read(ServerWorld world, FarmTemplate template, FarmSite site) {
		if (template == null || !isWoolId(template.id())) {
			return Status.NONE;
		}
		List<FarmStep> steps = dispensers(template);
		if (steps.isEmpty()) {
			return Status.NONE;
		}
		int ready = 0;
		for (FarmStep step : steps) {
			BlockPos pos = site.target(template, step);
			if (!world.isChunkLoaded(pos)) {
				return Status.unloaded(steps.size());
			}
			if (world.getBlockEntity(pos) instanceof DispenserBlockEntity dispenser && countShears(dispenser) > 0) {
				ready++;
			}
		}
		return new Status(true, ready, steps.size());
	}

	/** Places plain shears from the player's inventory (or Creative) into dispensers, filling empty ones first. */
	public static boolean refillShears(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm) {
		if (farm.farm().operation() != FarmOperation.READY) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_busy"));
			return false;
		}
		FarmTemplate template = FarmCare.checked(session, player, farm);
		if (template == null || !isWoolId(template.id())) {
			return false;
		}
		ServerWorld world = farm.world();
		FarmSite site = farm.farm().site();
		List<FarmStep> steps = dispensers(template);
		if (steps.isEmpty()) {
			return false;
		}
		List<DispenserBlockEntity> list = new ArrayList<>();
		for (FarmStep step : steps) {
			BlockPos pos = site.target(template, step);
			if (!world.isChunkLoaded(pos)) {
				TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_unloaded"));
				return false;
			}
			if (world.getBlockEntity(pos) instanceof DispenserBlockEntity dispenser) {
				list.add(dispenser);
			}
		}
		if (list.isEmpty()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.wool_no_dispensers"));
			return false;
		}
		boolean creative = player.isCreative();
		int available = creative ? list.size() : FarmCare.held(player, Items.SHEARS);
		if (available <= 0) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.wool_no_shears"));
			return false;
		}
		int placed = refillPrioritized(list, available);
		if (placed <= 0) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.wool_shears_full"));
			return false;
		}
		if (!creative) {
			FarmCare.take(player, Items.SHEARS, placed);
		}
		TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.wool_shears_added", placed));
		return true;
	}

	/** Prioritizes dispensers with the fewest shears so every empty pod gets a pair first. */
	static int refillPrioritized(List<? extends Inventory> dispensers, int available) {
		List<Inventory> ordered = new ArrayList<>(dispensers);
		ordered.sort(Comparator.comparingInt(FarmWool::countShears));
		int placed = 0;
		for (Inventory dispenser : ordered) {
			if (placed >= available) {
				break;
			}
			if (insertSingleShear(dispenser)) {
				placed++;
			}
		}
		return placed;
	}

	/** Dyes alive sheep inside the Wool Farm to {@code color}, costing 1 matching dye per sheep (free in Creative). */
	public static boolean dyeSheep(TableSession session, ServerPlayerEntity player, FarmLoader.Located farm, DyeColor color) {
		if (farm.farm().operation() != FarmOperation.READY) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.repair_busy"));
			return false;
		}
		FarmTemplate template = FarmCare.checked(session, player, farm);
		if (template == null || color == null || !isWoolId(template.id())) {
			return false;
		}
		ServerWorld world = farm.world();
		FarmSite site = farm.farm().site();
		if (!FarmCare.mobsLoaded(world, template, site)) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_unloaded"));
			return false;
		}
		List<? extends Entity> all = FarmCare.mobsInFarm(world, template, site, farm.farm().instanceId(), FarmMobs.Mob.WOOL_SHEEP, entity -> entity instanceof SheepEntity);
		if (all.isEmpty()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.wool_no_sheep"));
			return false;
		}
		List<SheepEntity> targets = all.stream()
				.map(SheepEntity.class::cast)
				.filter(sheep -> sheep.getColor() != color)
				.toList();
		if (targets.isEmpty()) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.wool_already_color", colorName(color)));
			return false;
		}
		boolean creative = player.isCreative();
		Item dye = DyeItem.byColor(color);
		int canDye = creative ? targets.size() : Math.min(targets.size(), FarmCare.held(player, dye));
		if (canDye <= 0) {
			TableNoticePayload.problem(player, Text.translatable("gui.the_dream_table.mobs_missing", 1, dye.getName()));
			return false;
		}
		for (int i = 0; i < canDye; i++) {
			targets.get(i).setColor(color);
		}
		if (!creative) {
			FarmCare.take(player, dye, canDye);
		}
		TableNoticePayload.info(player, Text.translatable("gui.the_dream_table.wool_dyed", canDye, colorName(color)));
		return true;
	}

	public static Text colorName(DyeColor color) {
		return Text.translatable("color.minecraft." + color.asString());
	}

	static int countShears(Inventory dispenser) {
		int count = 0;
		for (int slot = 0; slot < dispenser.size(); slot++) {
			if (dispenser.getStack(slot).isOf(Items.SHEARS)) {
				count++;
			}
		}
		return count;
	}

	private static boolean insertSingleShear(Inventory dispenser) {
		for (int slot = 0; slot < dispenser.size(); slot++) {
			if (dispenser.getStack(slot).isEmpty()) {
				dispenser.setStack(slot, new ItemStack(Items.SHEARS));
				dispenser.markDirty();
				return true;
			}
		}
		return false;
	}
}
