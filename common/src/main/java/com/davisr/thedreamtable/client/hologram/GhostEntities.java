package com.davisr.thedreamtable.client.hologram;

import com.davisr.thedreamtable.client.FarmFaces;
import com.davisr.thedreamtable.farm.FarmStep;
//? if <1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem;
//?} else {
//?}
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
//? if <1.21 {
/*import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
*///?} elif 1.21.1 {
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.util.BufferAllocator;
//?} else {
/*import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.MovingBlockRenderState;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.command.OrderedRenderCommandQueueImpl;
import net.minecraft.client.render.command.RenderCommandQueue;
import net.minecraft.client.render.command.RenderDispatcher;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BlockStateModel;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
*///?}
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws animated block-entity parts (chests, beds, signs, banners, heads, shulker boxes) in the world hologram using
 * the game's own block entity renderers instead of a fallback cube, tinted and translucent to match the quad ghosts.
 * Dummy block entities are cached with the farm's parts and never added to the world.
 */
final class GhostEntities {
	/** Below the world so vanilla double-block lookups (chests, beds) never read real world blocks or touch chunks. */
	private static final BlockPos DUMMY_POS = new BlockPos(0, -1000, 0);
	static final GhostEntities EMPTY = new GhostEntities(List.of(), new BitSet());

	//? if <1.21 {
	/*private static final Map<RenderLayer, RenderLayer> TRANSLUCENT_LAYERS = new HashMap<>();
	private static final TintedProvider TINTED_PROVIDER = new TintedProvider();
	private static BufferBuilder immediateBuffer;
	private static VertexConsumerProvider.Immediate immediate;
	*///?} elif 1.21.1 {
	private static final Map<RenderLayer, RenderLayer> TRANSLUCENT_LAYERS = new HashMap<>();
	private static final TintedProvider TINTED_PROVIDER = new TintedProvider();
	private static BufferAllocator immediateBuffer;
	private static VertexConsumerProvider.Immediate immediate;
	//?} else {
	/*private static final CameraRenderState CAMERA_STATE = new CameraRenderState();
	private static final TintedCommandQueue TINTED_QUEUE = new TintedCommandQueue();
	private static OrderedRenderCommandQueueImpl commandQueue;
	private static BufferAllocator immediateBuffer;
	private static VertexConsumerProvider.Immediate immediate;
	private static RenderDispatcher dispatcher;
	*///?}

	/** How one part of a farm is drawn in the world hologram. */
	enum Path {
		/** Baked or live quads from the block model. */
		QUADS,
		/** Drawn with its block entity renderer, never baked as a fallback cube. */
		BLOCK_ENTITY,
		/** Plain cube with the particle sprite: no quads and no block entity renderer. */
		FALLBACK_CUBE
	}

	private final List<Entry> entries;
	private final BitSet indices;

	private GhostEntities(List<Entry> entries, BitSet indices) {
		this.entries = entries;
		this.indices = indices;
	}

	/** Decides which draw path a part takes. */
	static Path path(boolean hasQuads, boolean animated, boolean hasRenderer) {
		if (hasQuads) {
			return Path.QUADS;
		}
		return animated && hasRenderer ? Path.BLOCK_ENTITY : Path.FALLBACK_CUBE;
	}

	/** Whether a block-entity part is shown for the current build progress and layer window. */
	static boolean visible(int step, int layer, int shownPlaced, int window) {
		return step >= shownPlaced && layer <= window;
	}

	/** Multiplies an ARGB color by a ghost tint. */
	static int tintArgb(int argb, GhostRenderer.Tint tint) {
		int a = ((argb >>> 24) & 255) * tint.alpha() / 255;
		int r = Math.min(255, (int) (((argb >>> 16) & 255) * tint.red()));
		int g = Math.min(255, (int) (((argb >>> 8) & 255) * tint.green()));
		int b = Math.min(255, (int) ((argb & 255) * tint.blue()));
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	boolean has(int partIndex) {
		return indices.get(partIndex);
	}

	boolean isEmpty() {
		return entries.isEmpty();
	}

	/** Builds the cached dummy block entities (or 1.21.11 render states) for every animated part that has a renderer. */
	static GhostEntities collect(List<FarmFaces.Part> parts, List<FarmStep> steps) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientWorld world = client.world;
		if (world == null) {
			return EMPTY;
		}
		//? if <1.21.11 {
		BlockEntityRenderDispatcher renderDispatcher = client.getBlockEntityRenderDispatcher();
		//?} else {
		/*BlockEntityRenderManager renderManager = client.getBlockEntityRenderDispatcher();
		*///?}
		List<Entry> found = null;
		BitSet mask = null;
		for (int index = 0; index < parts.size(); index++) {
			FarmFaces.Part part = parts.get(index);
			if (path(!part.quads().isEmpty(), part.animated(), part.state().getBlock() instanceof BlockEntityProvider) != Path.BLOCK_ENTITY) {
				continue;
			}
			BlockEntityProvider provider = (BlockEntityProvider) part.state().getBlock();
			try {
				BlockEntity entity = provider.createBlockEntity(DUMMY_POS, part.state());
				if (entity == null) {
					continue;
				}
				entity.setWorld(world);
				//? if <1.21.11 {
				if (renderDispatcher.get(entity) == null) {
					continue;
				}
				if (found == null) {
					found = new ArrayList<>();
					mask = new BitSet();
				}
				found.add(new Entry(part.step(), steps.get(part.step()).y(), part.pos(), entity));
				//?} else {
				/*BlockEntityRenderState renderState = buildRenderState(renderManager, entity);
				if (renderState == null) {
					continue;
				}
				if (found == null) {
					found = new ArrayList<>();
					mask = new BitSet();
				}
				found.add(new Entry(part.step(), steps.get(part.step()).y(), part.pos(), renderState));
				*///?}
				mask.set(index);
			} catch (RuntimeException ignored) {
				// Fall back to ghostCube if a modded block entity cannot be created off-world.
			}
		}
		return found == null ? EMPTY : new GhostEntities(List.copyOf(found), mask);
	}

	/** Draws every visible block-entity part with the same tint and shrink as the quad ghosts. */
	static void draw(MatrixStack matrices, GhostEntities entities, int shownPlaced, boolean blocked, boolean refused, int window, float wave) {
		if (entities.isEmpty()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientWorld world = client.world;
		if (world == null) {
			return;
		}
		//? if <1.21.11 {
		BlockEntityRenderDispatcher renderDispatcher = client.getBlockEntityRenderDispatcher();
		VertexConsumerProvider.Immediate consumers = immediate();
		boolean any = false;
		for (Entry entry : entities.entries) {
			if (!visible(entry.step(), entry.layer(), shownPlaced, window)) {
				continue;
			}
			GhostRenderer.Tint tint = GhostRenderer.Tint.of(entry.step() == shownPlaced, blocked, refused, wave);
			TINTED_PROVIDER.prepare(consumers, tint);
			if (entry.entity().getWorld() != world) {
				entry.entity().setWorld(world);
			}
			matrices.push();
			matrices.translate(entry.pos().getX() + 0.01F, entry.pos().getY() + 0.01F, entry.pos().getZ() + 0.01F);
			matrices.scale(0.98F, 0.98F, 0.98F);
			try {
				renderEntity(renderDispatcher, entry.entity(), matrices, TINTED_PROVIDER);
				any = true;
			} catch (RuntimeException ignored) {
			}
			matrices.pop();
		}
		if (any) {
			consumers.draw();
		}
		//?} else {
		/*BlockEntityRenderManager renderManager = client.getBlockEntityRenderDispatcher();
		RenderDispatcher renderDispatcher = dispatcher(client);
		boolean any = false;
		for (Entry entry : entities.entries) {
			if (!visible(entry.step(), entry.layer(), shownPlaced, window)) {
				continue;
			}
			GhostRenderer.Tint tint = GhostRenderer.Tint.of(entry.step() == shownPlaced, blocked, refused, wave);
			TINTED_QUEUE.prepare(commandQueue, tint);
			matrices.push();
			matrices.translate(entry.pos().getX() + 0.01F, entry.pos().getY() + 0.01F, entry.pos().getZ() + 0.01F);
			matrices.scale(0.98F, 0.98F, 0.98F);
			try {
				renderManager.render(entry.renderState(), matrices, TINTED_QUEUE, CAMERA_STATE);
				any = true;
			} catch (RuntimeException ignored) {
			}
			matrices.pop();
		}
		if (any) {
			renderDispatcher.render();
			renderDispatcher.endLayeredCustoms();
			immediate.draw();
			commandQueue.clear();
		}
		*///?}
	}

	/** Frees cached buffers and render layer wrappers. Called from {@link GhostRenderer#release()}. */
	static void release() {
		//? if <1.21 {
		/*// The buffer is kept: 1.20.1's BufferBuilder cannot be closed, so a new one each time would leak native memory.
		TRANSLUCENT_LAYERS.clear();
		*///?} elif 1.21.1 {
		TRANSLUCENT_LAYERS.clear();
		immediate = null;
		if (immediateBuffer != null) {
			immediateBuffer.close();
			immediateBuffer = null;
		}
		//?} else {
		/*if (dispatcher != null) {
			dispatcher.close();
			dispatcher = null;
		}
		if (immediateBuffer != null) {
			immediateBuffer.close();
			immediateBuffer = null;
		}
		immediate = null;
		commandQueue = null;
		*///?}
	}

	//? if <1.21.11 {
	private record Entry(int step, int layer, BlockPos pos, BlockEntity entity) {
	}

	private static <E extends BlockEntity> void renderEntity(BlockEntityRenderDispatcher dispatcher, E entity, MatrixStack matrices, VertexConsumerProvider consumers) {
		BlockEntityRenderer<E> renderer = dispatcher.get(entity);
		if (renderer != null) {
			renderer.render(entity, 0.0F, matrices, consumers, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
		}
	}

	private static VertexConsumerProvider.Immediate immediate() {
		if (immediate == null) {
			//? if <1.21 {
			/*immediateBuffer = new BufferBuilder(4096);
			*///?} else {
			immediateBuffer = new BufferAllocator(4096);
			//?}
			immediate = VertexConsumerProvider.immediate(immediateBuffer);
		}
		return immediate;
	}

	private static RenderLayer translucent(RenderLayer delegate) {
		return TRANSLUCENT_LAYERS.computeIfAbsent(delegate, TranslucentLayer::new);
	}

	/** Wraps any entity render layer with alpha blending enabled so solid and cutout block entity models draw translucent. */
	private static final class TranslucentLayer extends RenderLayer {
		private TranslucentLayer(RenderLayer delegate) {
			super(
					"the_dream_table_ghost",
					delegate.getVertexFormat(),
					delegate.getDrawMode(),
					delegate.getExpectedBufferSize(),
					false,
					true,
					() -> {
						delegate.startDrawing();
						RenderSystem.enableBlend();
						RenderSystem.defaultBlendFunc();
					},
					() -> {
						RenderSystem.disableBlend();
						delegate.endDrawing();
					}
			);
		}
	}

	private static final class TintedProvider implements VertexConsumerProvider {
		private VertexConsumerProvider delegate;
		private GhostRenderer.Tint tint;

		void prepare(VertexConsumerProvider delegate, GhostRenderer.Tint tint) {
			this.delegate = delegate;
			this.tint = tint;
		}

		@Override
		public VertexConsumer getBuffer(RenderLayer layer) {
			return new TintedConsumer(delegate.getBuffer(translucent(layer)), tint);
		}
	}
	//?} else {
	/*private record Entry(int step, int layer, BlockPos pos, BlockEntityRenderState renderState) {
	}

	private static <E extends BlockEntity, S extends BlockEntityRenderState> S buildRenderState(BlockEntityRenderManager manager, E entity) {
		BlockEntityRenderer<E, S> renderer = manager.get(entity);
		if (renderer == null) {
			return null;
		}
		S state = renderer.createRenderState();
		renderer.updateRenderState(entity, state, 0.0F, Vec3d.ZERO, null);
		state.lightmapCoordinates = LightmapTextureManager.MAX_LIGHT_COORDINATE;
		return state;
	}

	private static RenderDispatcher dispatcher(MinecraftClient client) {
		if (dispatcher == null) {
			commandQueue = new OrderedRenderCommandQueueImpl();
			immediateBuffer = new BufferAllocator(4096);
			immediate = VertexConsumerProvider.immediate(immediateBuffer);
			dispatcher = new RenderDispatcher(
					commandQueue,
					client.getBlockRenderManager(),
					immediate,
					client.getAtlasManager(),
					client.getBufferBuilders().getOutlineVertexConsumers(),
					client.getBufferBuilders().getEffectVertexConsumers(),
					client.textRenderer
			);
		}
		return dispatcher;
	}

	/^* Forwards render commands to the batching queue, switching atlas-backed layers to entityTranslucent and multiplying colors by the ghost tint. ^/
	private static class TintedBatchQueue implements RenderCommandQueue {
		protected RenderCommandQueue delegate;
		protected GhostRenderer.Tint tint;

		private TintedBatchQueue(RenderCommandQueue delegate, GhostRenderer.Tint tint) {
			this.delegate = delegate;
			this.tint = tint;
		}

		@Override
		public void submitShadowPieces(MatrixStack matrices, float shadowRadius, List<EntityRenderState.ShadowPiece> shadowPieces) {
			delegate.submitShadowPieces(matrices, shadowRadius, shadowPieces);
		}

		@Override
		public void submitLabel(MatrixStack matrices, Vec3d nameLabelPos, int y, Text label, boolean notSneaking, int light, double squaredDistanceToCamera, CameraRenderState cameraState) {
			delegate.submitLabel(matrices, nameLabelPos, y, label, notSneaking, light, squaredDistanceToCamera, cameraState);
		}

		@Override
		public void submitText(MatrixStack matrices, float x, float y, OrderedText text, boolean dropShadow, TextRenderer.TextLayerType layerType, int light, int color, int backgroundColor, int outlineColor) {
			delegate.submitText(matrices, x, y, text, dropShadow, layerType, LightmapTextureManager.MAX_LIGHT_COORDINATE, tintArgb(color, tint), backgroundColor, outlineColor);
		}

		@Override
		public void submitFire(MatrixStack matrices, EntityRenderState renderState, Quaternionf rotation) {
			delegate.submitFire(matrices, renderState, rotation);
		}

		@Override
		public void submitLeash(MatrixStack matrices, EntityRenderState.LeashData leashData) {
			delegate.submitLeash(matrices, leashData);
		}

		@Override
		public <S> void submitModel(Model<? super S> model, S state, MatrixStack matrices, RenderLayer renderLayer, int light, int overlay, int tintedColor, Sprite sprite, int outlineColor, ModelCommandRenderer.CrumblingOverlayCommand crumblingOverlay) {
			RenderLayer layer = sprite != null ? RenderLayers.entityTranslucent(sprite.getAtlasId()) : renderLayer;
			delegate.submitModel(model, state, matrices, layer, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, tintArgb(tintedColor, tint), sprite, 0, null);
		}

		@Override
		public void submitModelPart(ModelPart part, MatrixStack matrices, RenderLayer renderLayer, int light, int overlay, Sprite sprite, boolean sheeted, boolean hasGlint, int tintedColor, ModelCommandRenderer.CrumblingOverlayCommand crumblingOverlay, int outlineColor) {
			RenderLayer layer = sprite != null ? RenderLayers.entityTranslucent(sprite.getAtlasId()) : renderLayer;
			delegate.submitModelPart(part, matrices, layer, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, sprite, sheeted, false, tintArgb(tintedColor, tint), null, 0);
		}

		@Override
		public void submitBlock(MatrixStack matrices, BlockState state, int light, int overlay, int outlineColor) {
			delegate.submitBlock(matrices, state, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, 0);
		}

		@Override
		public void submitMovingBlock(MatrixStack matrices, MovingBlockRenderState state) {
			delegate.submitMovingBlock(matrices, state);
		}

		@Override
		public void submitBlockStateModel(MatrixStack matrices, RenderLayer renderLayer, BlockStateModel model, float r, float g, float b, int light, int overlay, int outlineColor) {
			delegate.submitBlockStateModel(matrices, renderLayer, model, r * tint.red(), g * tint.green(), b * tint.blue(), LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, 0);
		}

		@Override
		public void submitItem(MatrixStack matrices, ItemDisplayContext displayContext, int light, int overlay, int outlineColor, int[] tints, List<BakedQuad> quads, RenderLayer renderLayer, ItemRenderState.Glint glint) {
			delegate.submitItem(matrices, displayContext, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, 0, tints, quads, renderLayer, ItemRenderState.Glint.NONE);
		}

		@Override
		public void submitCustom(MatrixStack matrices, RenderLayer renderLayer, OrderedRenderCommandQueue.Custom customRenderer) {
			GhostRenderer.Tint current = tint;
			delegate.submitCustom(matrices, renderLayer, (entry, consumer) -> customRenderer.render(entry, new TintedConsumer(consumer, current)));
		}

		@Override
		public void submitCustom(OrderedRenderCommandQueue.LayeredCustom customRenderer) {
			delegate.submitCustom(customRenderer);
		}
	}

	private static final class TintedCommandQueue extends TintedBatchQueue implements OrderedRenderCommandQueue {
		private OrderedRenderCommandQueue ordered;

		private TintedCommandQueue() {
			super(null, null);
		}

		void prepare(OrderedRenderCommandQueue delegate, GhostRenderer.Tint tint) {
			this.ordered = delegate;
			this.delegate = delegate;
			this.tint = tint;
		}

		@Override
		public RenderCommandQueue getBatchingQueue(int order) {
			return new TintedBatchQueue(ordered.getBatchingQueue(order), tint);
		}
	}
	*///?}

	/** Multiplies every vertex's color and alpha by the ghost tint. */
	private static final class TintedConsumer implements VertexConsumer {
		private final VertexConsumer delegate;
		private final GhostRenderer.Tint tint;

		private TintedConsumer(VertexConsumer delegate, GhostRenderer.Tint tint) {
			this.delegate = delegate;
			this.tint = tint;
		}

		//? if <1.21 {
		/*@Override
		public VertexConsumer vertex(double x, double y, double z) {
			delegate.vertex(x, y, z);
			return this;
		}
		*///?} else {
		@Override
		public VertexConsumer vertex(float x, float y, float z) {
			delegate.vertex(x, y, z);
			return this;
		}
		//?}

		@Override
		public VertexConsumer color(int red, int green, int blue, int alpha) {
			delegate.color(
					Math.min(255, (int) (red * tint.red())),
					Math.min(255, (int) (green * tint.green())),
					Math.min(255, (int) (blue * tint.blue())),
					Math.min(255, (alpha * tint.alpha()) / 255)
			);
			return this;
		}

		//? if <1.21.11 {
		//?} else {
		/*@Override
		public VertexConsumer color(int argb) {
			delegate.color(tintArgb(argb, tint));
			return this;
		}

		@Override
		public VertexConsumer lineWidth(float width) {
			delegate.lineWidth(width);
			return this;
		}
		*///?}

		@Override
		public VertexConsumer texture(float u, float v) {
			delegate.texture(u, v);
			return this;
		}

		@Override
		public VertexConsumer overlay(int u, int v) {
			delegate.overlay(u, v);
			return this;
		}

		@Override
		public VertexConsumer light(int u, int v) {
			delegate.light(u, v);
			return this;
		}

		@Override
		public VertexConsumer normal(float x, float y, float z) {
			delegate.normal(x, y, z);
			return this;
		}

		//? if <1.21 {
		/*@Override
		public void next() {
			delegate.next();
		}

		@Override
		public void fixedColor(int red, int green, int blue, int alpha) {
			delegate.fixedColor(
					Math.min(255, (int) (red * tint.red())),
					Math.min(255, (int) (green * tint.green())),
					Math.min(255, (int) (blue * tint.blue())),
					Math.min(255, (alpha * tint.alpha()) / 255)
			);
		}

		@Override
		public void unfixColor() {
			delegate.unfixColor();
		}
		*///?} else {
		//?}
	}
}
