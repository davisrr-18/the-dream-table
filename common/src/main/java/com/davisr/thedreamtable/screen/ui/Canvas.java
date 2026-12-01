package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.screen.ui.ScreenFont.Weight;
import com.davisr.thedreamtable.screen.ui.layout.MenuLayout;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** Drawing in the menu design's own units: open it, draw with design coordinates, close it. */
public final class Canvas implements AutoCloseable {
	/** The design's text styles: weight and size in design units. */
	public enum Face {
		BODY(Weight.REGULAR, 10.5F), STATUS(Weight.REGULAR, 11), VERSION(Weight.REGULAR, 10), STATE(Weight.MEDIUM, 9.5F),
		TILE(Weight.SEMIBOLD, 8.6F), QUEUE(Weight.SEMIBOLD, 9.8F), BUTTON(Weight.SEMIBOLD, 10), PERCENT(Weight.SEMIBOLD, 11),
		MENU(Weight.SEMIBOLD, 12.5F), PANEL(Weight.BOLD, 11.5F), NUMBER(Weight.BOLD, 12), NAME(Weight.BOLD, 13.5F),
		BRAND(Weight.EXTRABOLD, 15), HERO(Weight.EXTRABOLD, 17);

		private final Weight weight;
		private final float size;

		Face(Weight weight, float size) {
			this.weight = weight;
			this.size = size;
		}
	}

	public enum Align {
		LEFT, CENTER, RIGHT
	}

	private final DrawContext context;
	private final MenuLayout layout;

	public Canvas(DrawContext context, MenuLayout layout) {
		this.context = context;
		this.layout = layout;
		context.getMatrices().push();
		context.getMatrices().translate(layout.x(), layout.y(), 0);
		context.getMatrices().scale(layout.scale(), layout.scale(), 1.0F);
	}

	@Override
	public void close() {
		context.getMatrices().pop();
	}

	public DrawContext context() {
		return context;
	}

	/** A card: soft shadow, rounded, outlined. */
	public void card(int x, int y, int width, int height, int radius, int fill, int edge) {
		Rounded.fill(context, x, y + 2, width, height, radius, SHADOW);
		Rounded.fill(context, x - 1, y + 1, width + 2, height + 3, radius + 1, SHADOW);
		Rounded.box(context, x, y, width, height, radius, fill, edge);
	}

	/** A panel of the home page: a card with a title over a dividing line. */
	public void panel(int x, int y, int width, int height, Text title) {
		card(x, y, width, height, 7, CARD_FILL, EDGE);
		text(title, Face.PANEL, x + 14, y + 17, width - 28, NAME, Align.LEFT);
		context.fill(x + 2, y + 31, x + width - 2, y + 32, EDGE);
	}

	/** Text whose capitals are centred on {@code middle}; longer than {@code width}, it scrolls inside it. */
	public void text(Text label, Face face, int x, int middle, int width, int color, Align align) {
		OrderedText line = label.asOrderedText();
		float textWidth = ScreenFont.width(face.weight, face.size, line, layout.scale() * ScreenFont.guiScale());
		float left = align == Align.LEFT ? x : align == Align.CENTER ? x - Math.min(width, textWidth) / 2.0F : x - Math.min(width, textWidth);
		boolean scrolls = textWidth > width;
		float shift = 0;
		if (scrolls) {
			// The scissor takes screen units, not design ones.
			int from = layout.x() + Math.round(left * layout.scale());
			context.enableScissor(from, layout.y() + layout.size(middle - 12), from + layout.size(width), layout.y() + layout.size(middle + 12));
			shift = Marquee.offset((int) Math.ceil(textWidth), width, Util.getMeasuringTimeMs());
		}
		ScreenFont.draw(context, face.weight, face.size, line, left - shift, middle, color);
		if (scrolls) {
			context.disableScissor();
		}
	}

	/** An item {@code size} units wide. */
	public void item(ItemStack stack, int x, int y, int size) {
		context.getMatrices().push();
		context.getMatrices().translate(x, y, 0);
		context.getMatrices().scale(size / 16.0F, size / 16.0F, size / 16.0F);
		context.drawItem(stack, 0, 0);
		context.getMatrices().pop();
	}

	/** One of the menu's own flat icons ({@code textures/gui/menu}), centred and tinted. */
	public void icon(String name, int centerX, int centerY, int color) {
		Identifier id = Identifier.of(TheDreamTableMod.MOD_ID, "textures/gui/menu/" + name + ".png");
		MinecraftClient.getInstance().getTextureManager().getTexture(id).setFilter(true, false);
		RenderSystem.enableBlend();
		context.setShaderColor((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, (color >>> 24) / 255.0F);
		context.drawTexture(id, centerX - 12, centerY - 12, 24, 24, 0.0F, 0.0F, 48, 48, 48, 48);
		context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.disableBlend();
	}
}
