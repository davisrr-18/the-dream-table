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
		if (animal == null) {
			return;
		}
		switch (animal) {
			case COW -> {
				blit(context, COW, x, y, 16, 16, 6, 6, 8, 8, 64, COW_PIG_HEIGHT);
				//? if >=1.21.11 {
				/*blit(context, COW, x + 2, y + 10, 12, 6, 2, 34, 6, 3, 64, COW_PIG_HEIGHT);
				*///?}
			}
			case PIG -> {
				blit(context, PIG, x, y, 16, 16, 8, 8, 8, 8, 64, COW_PIG_HEIGHT);
				blit(context, PIG, x + 4, y + 8, 8, 6, 17, 17, 4, 3, 64, COW_PIG_HEIGHT);
			}
			case SHEEP -> blit(context, SHEEP, x, y, 16, 16, 8, 8, 6, 6, 64, 32);
			default -> { }
		}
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
