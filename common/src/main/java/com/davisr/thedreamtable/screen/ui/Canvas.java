package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.screen.ui.ScreenFont.Weight;
import com.davisr.thedreamtable.screen.ui.layout.MenuLayout;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.List;
import java.util.Map;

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

	private static final Map<String, EntityType<? extends LivingEntity>> MOB_FARMS = Map.of(
			"chicken", EntityType.CHICKEN, "creeper", EntityType.CREEPER, "iron_golem", EntityType.IRON_GOLEM,
			"animal", EntityType.COW, "mob_dark_room", EntityType.ZOMBIE);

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
		Rounded.cardShadow(context, x, y, width, height, radius);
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

	/** A text cut into lines no wider than {@code width} design units. */
	public static List<OrderedText> wrap(Text label, Face face, int width, MenuLayout layout) {
		return ScreenFont.wrap(face.weight, face.size, label, width, layout.scale() * ScreenFont.guiScale());
	}

	/** One line from {@link #wrap}, left aligned. */
	public void line(OrderedText line, Face face, int x, int middle, int color) {
		ScreenFont.draw(context, face.weight, face.size, line, x, middle, color);
	}

	/** A built-in farm's picture in a square: its mob, its machine or the item it makes; a structure block for the rest. */
	public void farm(String farm, int x, int y, int size) {
		String base = FarmTemplates.baseId(farm);
		EntityType<? extends LivingEntity> mob = MOB_FARMS.get(base);
		if (mob != null) {
			MenuArt.mob(context, mob, x, y, size, size);
			return;
		}
		ItemStack icon = FarmOptions.byId(base).map(option -> option.icon().getDefaultStack()).orElseGet(() -> new ItemStack(Items.STRUCTURE_BLOCK));
		item(icon, x + size / 10, y + size / 10, size * 4 / 5);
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
