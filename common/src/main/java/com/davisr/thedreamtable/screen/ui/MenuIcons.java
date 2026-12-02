package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.TheDreamTableMod;
import net.minecraft.util.Identifier;

/**
 * The mod's own 16 by 16 icons for the menu entries, in the menu's blue and cream, so the tabs, the home page's side menu and
 * its buttons agree. They are drawn by {@code docs/tasks/2026-12-02-menu-icons/make_icons.py}; the Settings gear is
 * {@code textures/gui/gear.png}.
 */
public final class MenuIcons {
	public static final Identifier BUILD = icon("build");
	public static final Identifier MY_BUILDS = icon("my_builds");
	public static final Identifier SCHEMATICS = icon("schematics");
	public static final Identifier CAPTURE = icon("capture");
	public static final Identifier QUEUE = icon("queue");
	public static final Identifier HOW_IT_WORKS = icon("how_it_works");
	public static final Identifier MATERIALS = icon("materials");
	public static final Identifier REQUIREMENTS = icon("requirements");
	public static final Identifier BACK = icon("back");
	public static final Identifier GEAR = Identifier.of(TheDreamTableMod.MOD_ID, "textures/gui/gear.png");
	/** Pictures for the two big cards, drawn at double size. */
	public static final Identifier WHEAT = icon("art_wheat");
	public static final Identifier COW = icon("art_cow");
	public static final Identifier FURNACE = icon("art_furnace");
	public static final Identifier HOPPER = icon("art_hopper");

	private MenuIcons() {
	}

	private static Identifier icon(String name) {
		return Identifier.of(TheDreamTableMod.MOD_ID, "textures/gui/menu/" + name + ".png");
	}
}
