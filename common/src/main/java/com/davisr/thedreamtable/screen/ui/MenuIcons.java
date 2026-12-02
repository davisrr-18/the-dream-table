package com.davisr.thedreamtable.screen.ui;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * The item each menu entry wears, in one place so the tabs, the home page's side menu and its buttons agree. Each says what
 * its entry holds: bricks to build, a chest for what you built, a painting for schematics, a clock for what waits in the queue.
 */
public final class MenuIcons {
	private MenuIcons() {
	}

	public static ItemStack build() {
		return Items.BRICKS.getDefaultStack();
	}

	public static ItemStack myBuilds() {
		return Items.CHEST.getDefaultStack();
	}

	public static ItemStack schematics() {
		return Items.PAINTING.getDefaultStack();
	}

	public static ItemStack capture() {
		return Items.SPYGLASS.getDefaultStack();
	}

	public static ItemStack queue() {
		return Items.CLOCK.getDefaultStack();
	}

	public static ItemStack howItWorks() {
		return Items.KNOWLEDGE_BOOK.getDefaultStack();
	}

	public static ItemStack materials() {
		return Items.BARREL.getDefaultStack();
	}

	public static ItemStack requirements() {
		return Items.PAPER.getDefaultStack();
	}

	public static ItemStack back() {
		return Items.OAK_DOOR.getDefaultStack();
	}
}
