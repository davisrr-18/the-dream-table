package com.davisr.thedreamtable.fabric;

import com.davisr.thedreamtable.platform.ClientRendering;
import com.davisr.thedreamtable.platform.RenderFrame;
import com.davisr.thedreamtable.platform.RenderStage;
//? if <1.21.11 {
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
*///?}
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.MinecraftClient;
*///?}
import net.minecraft.client.gui.DrawContext;
//? if <1.21.11 {
//?} else {
/*import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.util.Identifier;
*///?}
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Fabric API's world render and HUD events. Only loaded by the client entrypoint. */
final class FabricClientRendering implements ClientRendering {
	@Override
	public void onWorldRender(RenderStage stage, Consumer<RenderFrame> listener) {
		switch (stage) {
			case AFTER_ENTITIES -> WorldRenderEvents.AFTER_ENTITIES.register(context -> listener.accept(frame(context)));
			//? if <1.21.11 {
			case AFTER_TRANSLUCENT -> WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> listener.accept(frame(context)));
			//?} else {
			/*case END_MAIN -> WorldRenderEvents.END_MAIN.register(context -> listener.accept(frame(context)));
			*///?}
		}
	}

	@Override
	public void hideBlockOutlineWhen(BooleanSupplier hidden) {
		//? if <1.21.11 {
		WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) -> !hidden.getAsBoolean());
		//?} else {
		/*WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) -> !hidden.getAsBoolean());
		*///?}
	}

	//? if <1.21.11 {
	//?} else {
	/*private static int hudElements;

	*///?}
	@Override
	public void onHud(Consumer<DrawContext> listener) {
		//? if <1.21.11 {
		HudRenderCallback.EVENT.register((context, tickCounter) -> listener.accept(context));
		//?} else {
		/*HudElementRegistry.addLast(Identifier.of("the_dream_table", "hud_" + hudElements++), (context, tickCounter) -> listener.accept(context));
		*///?}
	}

	@Override
	public <T extends ScreenHandler, S extends Screen & ScreenHandlerProvider<T>> void registerScreen(Supplier<? extends ScreenHandlerType<? extends T>> type, ScreenFactory<T, S> factory) {
		HandledScreens.register(type.get(), factory::create);
	}

	@Override
	//? if <1.21.11 {
	public <T extends BlockEntity> void registerBlockEntityRenderer(Supplier<? extends BlockEntityType<? extends T>> type, BlockEntityRendererFactory<T> factory) {
	//?} else {
	/*public <T extends BlockEntity, S extends BlockEntityRenderState> void registerBlockEntityRenderer(Supplier<? extends BlockEntityType<? extends T>> type,
			BlockEntityRendererFactory<T, S> factory) {
	*///?}
		BlockEntityRendererFactories.register(type.get(), factory);
	}

	private static RenderFrame frame(WorldRenderContext context) {
		//? if <1.21.11 {
		return new RenderFrame(context.world(), context.matrixStack(), context.consumers(), context.camera());
		//?} else {
		/*MinecraftClient client = MinecraftClient.getInstance();
		return new RenderFrame(client.world, context.matrices(), context.consumers(), client.gameRenderer.getCamera());
		*///?}
	}
}
