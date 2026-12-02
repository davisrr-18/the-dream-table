package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.TheDreamTableMod;
import net.minecraft.util.Identifier;

/**
 * The mod's own icons for the menu entries (16 by 16 for the tabs, 24 by 24 for the home page), in the menu's blue and cream, so the tabs, the home page's side menu and
 * its buttons agree. They are drawn by {@code docs/tasks/2026-12-02-menu-icons/make_icons.py}; the Settings gear is
 * {@code textures/gui/gear.png}.
 */
public final class MenuIcons {
	/** The 16 by 16 icons of the tabs. */
	public static final Identifier BUILD = icon("build");
	public static final Identifier MY_BUILDS = icon("my_builds");
	public static final Identifier SCHEMATICS = icon("schematics");
	public static final Identifier GEAR = Identifier.of(TheDreamTableMod.MOD_ID, "textures/gui/gear.png");
	/** The size of the icons below, which are drawn for the home page's bigger buttons. */
	public static final int LARGE = 24;
	public static final Identifier BUILD_LARGE = icon("build_l");
	public static final Identifier MY_BUILDS_LARGE = icon("my_builds_l");
	public static final Identifier SCHEMATICS_LARGE = icon("schematics_l");
	public static final Identifier CAPTURE_LARGE = icon("capture_l");
	public static final Identifier QUEUE_LARGE = icon("queue_l");
	public static final Identifier GEAR_LARGE = icon("gear_l");
	public static final Identifier HOW_IT_WORKS_LARGE = icon("how_it_works_l");
	public static final Identifier MATERIALS_LARGE = icon("materials_l");
	public static final Identifier REQUIREMENTS_LARGE = icon("requirements_l");
	public static final Identifier BACK_LARGE = icon("back_l");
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
