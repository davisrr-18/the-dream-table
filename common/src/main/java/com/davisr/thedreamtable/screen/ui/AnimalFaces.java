package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.Ids;
import com.davisr.thedreamtable.farm.FarmMobs;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.gl.RenderPipelines;
*///?}
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Draws a 16x16 animal face directly from the vanilla entity texture with nearest scaling. */
public final class AnimalFaces {
	//? if <1.21.11 {
	private static final Identifier COW = Ids.of("minecraft", "textures/entity/cow/cow.png");
	private static final Identifier PIG = Ids.of("minecraft", "textures/entity/pig/pig.png");
	private static final int COW_PIG_HEIGHT = 32;
	//?} else {
	/*private static final Identifier COW = Ids.of("minecraft", "textures/entity/cow/temperate_cow.png");
	private static final Identifier PIG = Ids.of("minecraft", "textures/entity/pig/temperate_pig.png");
	private static final int COW_PIG_HEIGHT = 64;
	*///?}
	private static final Identifier SHEEP = Ids.of("minecraft", "textures/entity/sheep/sheep.png");

	private AnimalFaces() {
	}

	/** Draws the animal's 16x16 face at (x, y); does nothing for non-animal mobs or null. */
	public static void draw(DrawContext context, FarmMobs.Mob animal, int x, int y) {
		draw(context, animal, x, y, 16);
	}

	/** Draws the animal's {@code size}x{@code size} face at (x, y); does nothing for non-animal mobs or null. */
	public static void draw(DrawContext context, FarmMobs.Mob animal, int x, int y, int size) {
		if (animal == null || size <= 0) {
			return;
		}
		switch (animal) {
			case COW -> {
				blit(context, COW, x, y, size, size, 6, 6, 8, 8, 64, COW_PIG_HEIGHT);
				//? if >=1.21.11 {
				/*blit(context, COW, x + size / 8, y + size * 5 / 8, size * 3 / 4, size * 3 / 8, 2, 34, 6, 3, 64, COW_PIG_HEIGHT);
				*///?}
			}
			case PIG -> {
				blit(context, PIG, x, y, size, size, 8, 8, 8, 8, 64, COW_PIG_HEIGHT);
				blit(context, PIG, x + size / 4, y + size / 2, size / 2, size * 3 / 8, 17, 17, 4, 3, 64, COW_PIG_HEIGHT);
			}
			case SHEEP -> blit(context, SHEEP, x, y, size, size, 8, 8, 6, 6, 64, 32);
			default -> { }
		}
	}

	/** Draws the unchosen Animal Farm icon (16x16): cow top left, pig top right, sheep bottom centre, 8x8 each. */
	public static void drawGroup(DrawContext context, int x, int y) {
		draw(context, FarmMobs.Mob.COW, x, y, 8);
		draw(context, FarmMobs.Mob.PIG, x + 8, y, 8);
		draw(context, FarmMobs.Mob.SHEEP, x + 4, y + 8, 8);
	}

	private static void blit(DrawContext context, Identifier texture, int x, int y, int width, int height,
			float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
		//? if <1.21.11 {
		context.drawTexture(texture, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
		//?} else {
		/*context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight);
		*///?}
	}
}
