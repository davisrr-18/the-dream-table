package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.block.DreamTableBlock;
import com.davisr.thedreamtable.block.entity.AimedSpot;
import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.client.hologram.GhostRenderer;
import com.davisr.thedreamtable.client.hologram.OutlineRenderer;
import com.davisr.thedreamtable.client.hologram.PlacementOutline;
import com.davisr.thedreamtable.client.map.MapMode;
import com.davisr.thedreamtable.client.map.MapTerrain;
import com.davisr.thedreamtable.farm.FarmGeometry;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.network.CheckPlacementPayload;
import com.davisr.thedreamtable.network.PlacementResultPayload;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.platform.RenderFrame;
import com.davisr.thedreamtable.platform.RenderStage;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * Where the farm preview sits. Before the build the player aims, anchors with a right-click, rotates with R and mirrors with M;
 * once building, the table's saved anchor and facing are used instead.
 */
public final class DreamTableHologram {
	private static BlockPos tablePos;
	private static String farmId = "";
	private static int placed;
	private static boolean blocked;
	private static BlockPos aimed;
	private static boolean anchored;
	private static Direction previewFacing;
	private static boolean previewMirrored;
	private static int lastPlaceAge = -1;
	private static final int RECHECK_TICKS = 40;
	/** The aimed spot is asked about at most this often; the server allows four checks per second and rotating needs some too. */
	private static final int HOVER_TICKS = 8;
	/** While building, the hologram shows the layer being built and this many above it, unless all layers are on. */
	private static final int LAYERS_AHEAD = 1;
	private static boolean allLayers;
	/** The player stopped placing: right-clicks and the aim marker go back to normal while the farm, its materials and any placed spot stay. */
	private static boolean placingOff;
	/**
	 * What J leaves of the hologram, kept across tables: 0 everything, 1 the outline without the farm's blocks, 2 only the
	 * aimed block's marker.
	 */
	private static Placement checked;
	private static String problem = "";
	private static int existing;
	private static int recheckTicks;
	/** The spot under the crosshair, its answer, and the ticks since it was last asked. */
	private static Placement hover;
	private static Placement hoverChecked;
	private static String hoverProblem = "";
	private static int hoverTicks;
	/** Map mode: while active, the aimed spot is the one under the crosshair as the map camera draws it. */
	private static boolean mapActive;
	private static BlockPos mapCursor;
	/** The map's range ring, made when the mode opens and rescanned a slice per tick. Null outside map mode. */
	private static MapTerrain.Ring mapRing;
	/** Long enough to reach past the table's whole aim range from any point the map camera can take. */
	private static final double MAP_RAY_LENGTH = 128.0;

	private DreamTableHologram() {
	}

	public static void register() {
		//? if <1.21.11 {
		Platform.clientRendering().onWorldRender(RenderStage.AFTER_TRANSLUCENT, DreamTableHologram::render);
		//?} else {
		/*// 1.21.11 has no after-translucent event: the hologram draws at the end of the main pass (see RenderStage.END_MAIN).
		Platform.clientRendering().onWorldRender(RenderStage.END_MAIN, DreamTableHologram::render);
		*///?}
		Platform.clientRendering().hideBlockOutlineWhen(DreamTableHologram::hidesBlockOutline);
	}

	public static void registerChecks() {
		Platform.clientNetwork().registerReceiver(PlacementResultPayload.ID, payload -> {
			if (payload.table().equals(tablePos)) {
				Placement answered = new Placement(payload.anchor(), payload.facing(), payload.mirrored());
				if (hasPlacement() && answered.equals(placedSpot())) {
					checked = answered;
					problem = payload.problem();
					if (payload.existing() != PlacementResultPayload.UNCHANGED) {
						existing = payload.existing();
					}
				} else {
					hoverChecked = answered;
					hoverProblem = payload.problem();
				}
			}
		});
		Platform.clientEvents().onTickEnd(client -> {
			if (++recheckTicks >= RECHECK_TICKS) {
				recheckTicks = 0;
				if (hasPlacement() && !locked()) {
					send(false);
				}
			}
			adoptKeptSpot();
			askAboutHover();
		});
	}

	/**
	 * A spot the server kept for this player (its project came back into this table, or the table was reopened) is shown again
	 * as if just placed, so Build works from it. Only a spot kept for the farm chosen here is taken.
	 */
	private static void adoptKeptSpot() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (hasPlacement() || tablePos == null || client.world == null || !chunkLoaded(client.world, tablePos)) {
			return;
		}
		TableSession table = localSession(client.world.getBlockEntity(tablePos));
		AimedSpot spot = table == null ? null : table.aim();
		if (spot == null || !farmId.equals(table.getSelectedFarm())) {
			return;
		}
		anchor(spot.anchor());
		previewFacing = spot.facing();
		previewMirrored = spot.mirrored();
		check();
	}

	/** Whether the map mode may open: a table is followed, a farm is chosen and no build is running. */
	public static boolean mapAvailable() {
		return tablePos != null && !farmId.isEmpty() && !locked();
	}

	/** Map mode aims with the crosshair of the map camera, which is the same ray as the game's; leaving the mode forgets the spot. */
	public static void setMapActive(boolean active) {
		mapActive = active;
		mapCursor = null;
		mapRing = null;
	}

	/** Places the farm at the spot under the map's crosshair, as a right-click would; false when there is no valid spot there. */
	public static boolean mapPlace() {
		PlayerEntity player = MinecraftClient.getInstance().player;
		if (player == null || mapCursor == null || !mapAvailable() || mapCursor.equals(tablePos)) {
			return false;
		}
		anchor(mapCursor);
		check();
		player.swingHand(Hand.MAIN_HAND);
		player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_PLACE, 0.7F, 1.4F);
		return true;
	}

	/** The followed table, for map mode to centre on. Null when none. */
	public static BlockPos mapTable() {
		return tablePos;
	}

	/** While a farm spot is being aimed, the game's selection outline of the cube underneath would only add noise to the marker. */
	static boolean hidesBlockOutline() {
		return hover != null;
	}

	/** Asks the server about the spot under the crosshair when it changed (or its turn did), so the outline can be coloured before the click. */
	private static void askAboutHover() {
		hoverTicks++;
		// Once a spot is placed its own checks use the server's budget; an unanswered hover question is asked again.
		if (hover == null || hasPlacement() || hover.equals(hoverChecked) || hoverTicks < HOVER_TICKS || tablePos == null
				|| !Platform.clientNetwork().canSend(CheckPlacementPayload.ID)) {
			return;
		}
		hoverTicks = 0;
		Platform.clientNetwork().send(new CheckPlacementPayload(tablePos, hover.anchor(), hover.facing(), hover.mirrored(), false));
	}

	/** What the outline of the aimed spot shows: checking until the server answers about exactly this spot. */
	private static PlacementOutline.Status hoverStatus() {
		return PlacementOutline.status(hover != null && hover.equals(hoverChecked), hoverProblem);
	}

	private static Placement placedSpot() {
		return new Placement(aimed, previewFacing(), previewMirrored);
	}

	/** The server's reason this placement can't be built, as a lang key, or empty. Only valid for the placement it was asked about. */
	public static String placementProblem() {
		return checkedNow() ? problem : "";
	}

	/** How much of this farm already stands at the placement, in percent, so an older farm can be built over and protected. */
	public static int existingPercent() {
		return checkedNow() ? existing : 0;
	}

	private static boolean checkedNow() {
		return hasPlacement() && new Placement(aimed, previewFacing(), previewMirrored).equals(checked);
	}

	/** A new placement forgets the old answer; the regular recheck keeps showing it until the new one arrives. */
	private static void check() {
		checked = null;
		problem = "";
		existing = 0;
		recheckTicks = 0;
		send(true);
	}

	private static void send(boolean announce) {
		if (hasPlacement() && Platform.clientNetwork().canSend(CheckPlacementPayload.ID)) {
			Platform.clientNetwork().send(new CheckPlacementPayload(tablePos, aimed, previewFacing(), previewMirrored, announce));
		}
	}

	public static void registerClicks() {
		Platform.clientEvents().onUseBlock((player, world, hand, hit) -> {
			if (!world.isClient() || hand != Hand.MAIN_HAND || !tryPlace(player, hit)) {
				return ActionResult.PASS;
			}
			return ActionResult.FAIL;
		});
	}

	public static void show(BlockPos pos, String farm, int placedBlocks, boolean nextBlocked) {
		String nextFarm = farm == null ? "" : farm;
		// Another farm or another table starts over: a placement made for one table means nothing at the next.
		if (!nextFarm.equals(farmId) || (tablePos != null && !tablePos.equals(pos))) {
			followed = false;
			hoverChecked = null;
			hoverProblem = "";
			aimed = null;
			anchored = false;
			previewFacing = null;
			previewMirrored = false;
			checked = null;
			problem = "";
			existing = 0;
			placingOff = false;
		}
		tablePos = pos;
		farmId = nextFarm;
		placed = placedBlocks;
		blocked = nextBlocked;
	}

	/** The placing key: right-clicks stop being taken for placing (chests and doors work again) until it is pressed once more. */
	public static void togglePlacing() {
		if (tablePos == null || farmId.isEmpty() || locked()) {
			return;
		}
		placingOff = !placingOff;
		hover = null;
		PlayerEntity player = MinecraftClient.getInstance().player;
		if (player != null) {
			player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5F, placingOff ? 0.9F : 1.2F);
		}
		TableNotices.info(Text.translatable(placingOff ? "gui.the_dream_table.placing_off" : "gui.the_dream_table.placing_on"));
	}

	public static boolean placingOff() {
		return placingOff;
	}

	public static void rotate() {
		if (tablePos == null || farmId.isEmpty() || locked()) {
			return;
		}
		previewFacing = previewFacing().rotateYClockwise();
		check();
		PlayerEntity player = MinecraftClient.getInstance().player;
		if (player != null) {
			player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5F, 1.15F);
		}
	}

	/** M flips the preview left to right. It turns and mirrors independently, so any of the eight orientations is reachable. */
	public static void mirror() {
		if (tablePos == null || farmId.isEmpty() || locked()) {
			return;
		}
		previewMirrored = !previewMirrored;
		check();
		PlayerEntity player = MinecraftClient.getInstance().player;
		if (player != null) {
			player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5F, previewMirrored ? 1.25F : 1.05F);
			TableNotices.info(Text.translatable(previewMirrored ? "gui.the_dream_table.mirror_on" : "gui.the_dream_table.mirror_off"));
		}
	}

	/** H switches a running build's hologram between the next layers only and the whole farm. */
	public static void toggleLayers() {
		if (!flipLayers()) {
			return;
		}
		PlayerEntity player = MinecraftClient.getInstance().player;
		if (player != null) {
			player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5F, allLayers ? 1.2F : 0.9F);
			TableNotices.info(Text.translatable(allLayers ? "gui.the_dream_table.layers_all" : "gui.the_dream_table.layers_current"));
		}
	}

	/** J steps through the hologram: the whole hologram, then the outline only, then only the aimed block's marker, then back. */
	public static void toggleGhosts() {
		ClientSettings.setHologramLevel(ClientSettings.hologramLevel() + 1);
		int hiddenLevel = ClientSettings.hologramLevel();
		PlayerEntity player = MinecraftClient.getInstance().player;
		if (player != null) {
			player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5F, 1.2F - 0.15F * hiddenLevel);
			String[] notices = {"gui.the_dream_table.hologram_on", "gui.the_dream_table.hologram_off", "gui.the_dream_table.hologram_marker"};
			TableNotices.info(Text.translatable(notices[hiddenLevel]));
		}
	}

	/** Flips the layer mode, only while a table and farm are being followed: H does nothing without a hologram. */
	static boolean flipLayers() {
		if (tablePos == null || farmId.isEmpty()) {
			return false;
		}
		allLayers = !allLayers;
		return true;
	}

	static boolean allLayers() {
		return allLayers;
	}

	public static Direction previewFacing() {
		if (previewFacing == null) {
			PlayerEntity player = MinecraftClient.getInstance().player;
			previewFacing = player == null ? Direction.SOUTH : player.getHorizontalFacing();
		}
		return previewFacing;
	}

	/** The facing the aimed spot would take: the chosen one, or the player's own until a spot is placed, without choosing it yet. */
	private static Direction aimFacing() {
		PlayerEntity player = MinecraftClient.getInstance().player;
		return previewFacing != null || player == null ? previewFacing() : player.getHorizontalFacing();
	}

	public static boolean previewMirrored() {
		return previewMirrored;
	}

	public static boolean hasPlacement() {
		return anchored && aimed != null;
	}

	/** Whether the anchored hologram can be fine-positioned by one block. */
	public static boolean canNudge() {
		return hasPlacement() && !locked();
	}

	/** Shifts an anchored, unstarted hologram by one step and re-checks the new spot. */
	public static boolean nudge(int dx, int dy, int dz) {
		if (!canNudge() || tablePos == null || (dx == 0 && dy == 0 && dz == 0)) {
			return false;
		}
		BlockPos next = aimed.add(dx, dy, dz);
		MinecraftClient client = MinecraftClient.getInstance();
		World world = client.world;
		if (next.equals(tablePos) || !FarmGeometry.withinReach(tablePos, next) || (world != null && !inWorldHeight(world, next.getY()))) {
			TableNotices.problem(Text.translatable("gui.the_dream_table.nudge_limit"));
			return false;
		}
		anchor(next);
		check();
		PlayerEntity player = client.player;
		if (player != null) {
			player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.15F);
		}
		TableNotices.info(Text.translatable("gui.the_dream_table.nudge_moved", next.getX(), next.getY(), next.getZ()));
		return true;
	}

	private static boolean inWorldHeight(World world, int y) {
		//? if <1.21.11 {
		return y >= world.getBottomY() && y < world.getTopY();
		//?} else {
		/*return y >= world.getBottomY() && y <= world.getTopYInclusive();
		*///?}
	}

	public static BlockPos anchorForBuild() {
		return hasPlacement() ? aimed : BlockPos.ORIGIN;
	}

	public static BlockPos trackedTable() {
		return tablePos;
	}

	/** Whether the table's session has held the followed farm, so an empty session afterwards means it let the farm go. */
	private static boolean followed;

	public static void clear() {
		followed = false;
		tablePos = null;
		farmId = "";
		placed = 0;
		blocked = false;
		aimed = null;
		anchored = false;
		previewFacing = null;
		previewMirrored = false;
		allLayers = false;
		placingOff = false;
		checked = null;
		problem = "";
		existing = 0;
		hover = null;
		hoverChecked = null;
		hoverProblem = "";
		mapActive = false;
		mapCursor = null;
		suppressed = false;
	}

	/** While the capture map is open nothing of farm placement is aimed or drawn. */
	private static boolean suppressed;

	public static void setSuppressed(boolean hidden) {
		suppressed = hidden;
		hover = null;
	}

	private static void render(RenderFrame context) {
		GhostRenderer.beginFrame();
		hover = null;
		if (suppressed) {
			return;
		}
		if (tablePos == null || context.world() == null || context.matrixStack() == null || !tableStillThere(context.world())) {
			return;
		}
		BlockEntity tableEntity = context.world().getBlockEntity(tablePos);
		TableSession table = localSession(tableEntity);
		boolean synced = table != null && !table.getSelectedFarm().isEmpty();
		if (followed && table != null && !synced && !awaitingSession(tableEntity)) {
			// The table let this farm go by itself, as after finishing it, so nothing is left to show or place.
			clear();
			return;
		}
		followed |= synced && farmId.equals(table.getSelectedFarm());
		FarmTemplate template = FarmTemplates.get(synced ? table.getSelectedFarm() : farmId);
		if (template == null) {
			return;
		}
		int shownPlaced = synced ? table.getBuildIndex() : placed;
		boolean shownBlocked = synced ? DreamTableBlockEntity.PHASE_BLOCKED.equals(table.getPhase()) : blocked;
		boolean idle = table == null || DreamTableBlockEntity.PHASE_IDLE.equals(table.getPhase());
		Placement placement = placement(table);
		// A table whose chunk just loaded again reads as idle until the server sends the session, so no aim marker yet.
		if (mapActive) {
			updateMap(context);
		}
		BlockPos cursor = showsAim(idle, placingOff, mapActive, awaitingSession(tableEntity)) ? aim(context) : null;
		hover = cursor == null ? null : new Placement(cursor, aimFacing(), previewMirrored);
		// In map mode the reach is drawn even when the crosshair points past it, so the limit is always in sight.
		if (placement == null && cursor == null && !mapActive) {
			return;
		}
		Vec3d camera = Cameras.pos(context.camera());
		Vec3d forward = Cameras.forward(context.camera());
		MatrixStack matrices = context.matrixStack();
		float wave = (float) (0.5 + 0.5 * Math.sin(context.world().getTime() * 0.3));
		matrices.push();
		matrices.translate(-camera.x, -camera.y, -camera.z);
		if (mapActive && mapRing != null && !mapRing.edge().isEmpty()) {
			OutlineRenderer.drawEdge(matrices, mapRing.edge(), camera, forward);
		}
		if (cursor != null && (placement == null || !cursor.equals(placement.anchor()))) {
			// Once a spot is placed the aim is only a marker; its own outline would need checks the placed spot is using.
			Box aimedFootprint = placement == null && !template.steps().isEmpty() && ClientSettings.hologramLevel() < 2
					? PlacementOutline.footprint(template, tablePos, cursor, aimFacing(), previewMirrored) : null;
			PlacementOutline.Status aimStatus = placement == null ? hoverStatus() : PlacementOutline.Status.CHECKING;
			OutlineRenderer.drawOutline(matrices, aimedFootprint, cursor, aimStatus, camera, forward);
			if (aimedFootprint != null && ClientSettings.hologramLevel() == 0) {
				// The farm itself follows the aim, so turning and mirroring can be judged before the click.
				GhostRenderer.drawGhosts(matrices, template, table, cursor, aimFacing(), previewMirrored, 0, false, aimStatus == PlacementOutline.Status.REFUSED, Integer.MAX_VALUE, wave);
			}
		}
		if (placement != null) {
			boolean refused = idle && !placementProblem().isEmpty();
			int topLayer = topLayer(template, shownPlaced, idle);
			if (idle && !template.steps().isEmpty()) {
				PlacementOutline.Status status = checkedNow() ? PlacementOutline.status(true, placementProblem()) : PlacementOutline.Status.CHECKING;
				if (ClientSettings.hologramLevel() < 2) {
					Box footprint = PlacementOutline.footprint(template, tablePos, placement.anchor(), placement.facing(), placement.mirrored());
					OutlineRenderer.drawOutline(matrices, footprint, ClientSettings.hologramLevel() == 0 ? null : placement.anchor(), status, camera, forward);
				} else {
					OutlineRenderer.drawOutline(matrices, null, placement.anchor(), status, camera, forward);
				}
			}
			if (ClientSettings.hologramLevel() == 0) {
				GhostRenderer.drawGhosts(matrices, template, table, placement.anchor(), placement.facing(), placement.mirrored(), shownPlaced, shownBlocked, refused, topLayer, wave);
			}
		}
		matrices.pop();
	}

	/**
	 * The highest template layer to draw. Placing shows the whole farm to judge the spot; a running build shows the layer
	 * of its next block and the one above, which keeps tall farms readable and cheap to draw.
	 */
	private static int topLayer(FarmTemplate template, int placed, boolean idle) {
		if (idle || allLayers || placed >= template.steps().size()) {
			return Integer.MAX_VALUE;
		}
		return template.steps().get(placed).y() + LAYERS_AHEAD;
	}

	private static boolean locked() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null || tablePos == null || !chunkLoaded(client.world, tablePos)) {
			return true;
		}
		BlockEntity tableEntity = client.world.getBlockEntity(tablePos);
		if (awaitingSession(tableEntity)) {
			return true;
		}
		TableSession table = localSession(tableEntity);
		if (table == null) {
			return false;
		}
		return table.hasAnchor() && !DreamTableBlockEntity.PHASE_IDLE.equals(table.getPhase());
	}

	/** Where the followed table is, as far as this client can tell. */
	enum TableView {
		/** Its chunk is not loaded on the client (the player walked away): nothing can be seen, so nothing is forgotten. */
		AWAY,
		STANDING,
		/** Its chunk is loaded and holds no table: it was broken. */
		GONE
	}

	static TableView viewOf(boolean chunkLoaded, boolean tableBlock) {
		if (!chunkLoaded) {
			return TableView.AWAY;
		}
		return tableBlock ? TableView.STANDING : TableView.GONE;
	}

	/**
	 * Whether the followed table stands. While its chunk is not loaded on the client it reads as air, so the placement is
	 * kept and nothing is drawn; only a table seen gone from a loaded chunk forgets the farm.
	 */
	private static boolean tableStillThere(World world) {
		if (tablePos == null) {
			return false;
		}
		boolean loaded = chunkLoaded(world, tablePos);
		return settle(viewOf(loaded, loaded && world.getBlockState(tablePos).getBlock() instanceof DreamTableBlock));
	}

	static boolean settle(TableView view) {
		if (view == TableView.GONE) {
			clear();
		}
		return view == TableView.STANDING;
	}

	/**
	 * Whether the chunk is loaded on the client. {@code ClientWorld.isChunkLoaded} is hard-wired to true, so the world's
	 * own answer says nothing here; the client chunk manager only holds the chunks the server has sent.
	 */
	static boolean chunkLoaded(World world, BlockPos pos) {
		return world.getChunkManager().isChunkLoaded(ChunkSectionPos.getSectionCoord(pos.getX()), ChunkSectionPos.getSectionCoord(pos.getZ()));
	}

	/** The table is here but the server has not yet sent this player's session, as after its chunk loaded again. */
	private static boolean awaitingSession(BlockEntity blockEntity) {
		return blockEntity instanceof DreamTableBlockEntity table && !table.hasOwnSession();
	}

	private static boolean tryPlace(PlayerEntity player, BlockHitResult hit) {
		if (placingOff || !tableStillThere(Entities.world(player)) || farmId.isEmpty() || locked()) {
			return false;
		}
		if (Entities.world(player).getBlockState(hit.getBlockPos()).getBlock() instanceof DreamTableBlock) {
			return false;
		}
		BlockPos anchor = anchorFrom(hit, Entities.world(player));
		if (anchor == null) {
			return false;
		}
		if (player.age == lastPlaceAge) {
			return true;
		}
		lastPlaceAge = player.age;
		anchor(anchor);
		check();
		player.swingHand(Hand.MAIN_HAND);
		player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_PLACE, 0.7F, 1.4F);
		return true;
	}

	static void anchor(BlockPos anchor) {
		aimed = anchor;
		anchored = true;
	}

	private static Placement placement(TableSession table) {
		if (table != null && table.hasAnchor() && !DreamTableBlockEntity.PHASE_IDLE.equals(table.getPhase())) {
			return new Placement(table.getFarmAnchor(), table.getFarmFacing(), table.getFarmMirrored());
		}
		return hasPlacement() ? new Placement(aimed, previewFacing(), previewMirrored) : null;
	}

	/** Finds the spot under the map's crosshair and keeps the range circle up to date. */
	private static void updateMap(RenderFrame context) {
		mapCursor = mapAim(context.world(), MinecraftClient.getInstance());
		mapRing = MapTerrain.follow(mapRing, context.world(), tablePos);
	}

	/** Map mode aims with the map crosshair even when placing is toggled off, so left-click placement stays visible. */
	static boolean showsAim(boolean idle, boolean placingOff, boolean mapActive, boolean awaitingSession) {
		return idle && (mapActive || !placingOff) && !awaitingSession;
	}

	/** The anchor the crosshair's ray meets first, by the same rules as the crosshair aim; null when it meets no block in reach. */
	private static BlockPos mapAim(World world, MinecraftClient client) {
		Vec3d origin = MapMode.rayOrigin(client);
		Vec3d direction = MapMode.rayDirection(client);
		if (origin == null || direction == null || client.player == null) {
			return null;
		}
		Vec3d end = origin.add(direction.multiply(MAP_RAY_LENGTH));
		BlockHitResult hit = world.raycast(new RaycastContext(origin, end, RaycastContext.ShapeType.OUTLINE,
				RaycastContext.FluidHandling.NONE, client.player));
		return hit.getType() == HitResult.Type.BLOCK ? anchorFrom(hit, world) : null;
	}

	private static BlockPos aim(RenderFrame context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || context.world() == null || tablePos == null) {
			return null;
		}
		if (mapActive) {
			return mapCursor;
		}
		HitResult hit = client.player.raycast(FarmGeometry.AIM_RANGE, 1.0F, false);
		if (!(hit instanceof BlockHitResult block) || block.getType() != HitResult.Type.BLOCK) {
			return null;
		}
		return anchorFrom(block, context.world());
	}

	private static BlockPos anchorFrom(BlockHitResult hit, World world) {
		if (tablePos == null) {
			return null;
		}
		BlockPos pos = hit.getBlockPos();
		if (world.getBlockState(pos).getBlock() instanceof DreamTableBlock) {
			return null;
		}
		if (!world.getBlockState(pos).isReplaceable()) {
			pos = pos.offset(hit.getSide());
		}
		// The server refuses a spot outside the world's height, so the aim offers none there.
		if (pos.equals(tablePos) || world.isOutOfHeightLimit(pos)
				|| pos.getSquaredDistance(tablePos) > (double) FarmGeometry.AIM_RANGE * FarmGeometry.AIM_RANGE) {
			return null;
		}
		return pos;
	}

	/** The local player's own session; the hologram never shows another player's farm. */
	private static TableSession localSession(BlockEntity blockEntity) {
		PlayerEntity player = MinecraftClient.getInstance().player;
		return player != null && blockEntity instanceof DreamTableBlockEntity table ? table.session(player) : null;
	}

	private record Placement(BlockPos anchor, Direction facing, boolean mirrored) {
	}
}
