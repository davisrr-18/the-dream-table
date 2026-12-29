package com.davisr.thedreamtable.screen;

import com.davisr.thedreamtable.Entities;
import com.davisr.thedreamtable.block.entity.BuildIssue;
import com.davisr.thedreamtable.block.entity.DreamTableBlockEntity;
import com.davisr.thedreamtable.DreamTableConfig;
import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.farm.FarmPreferences;
import com.davisr.thedreamtable.block.entity.TableSession;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.MaterialSpec;
import com.davisr.thedreamtable.farm.MaterialSwaps;
import com.davisr.thedreamtable.registry.ModBlocks;
import com.davisr.thedreamtable.registry.ModScreenHandlers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;
//? if <1.21 {
/*import java.util.function.Predicate;
*///?} else {
//?}

public class DreamTableScreenHandler extends ScreenHandler {
	public static final int PAGE_SELECT = 0;
	public static final int PAGE_WORK = 1;
	public static final int PAGE_REQUIREMENTS = 2;
	public static final int PAGE_SCHEMES = 3;
	public static final int PAGE_OPTIONS = 4;
	public static final int PAGE_MATERIALS = 5;
	public static final int PAGE_SWAP = 6;
	public static final int PAGE_SPEED = 7;
	public static final int PAGE_LOADED = 8;
	public static final int PAGE_FARM = 9;
	public static final int PAGE_FARM_INFO = 21;
	/** How It Works on My Schematics. Help only: never saved (see {@code TableSession.savedPage}). */
	public static final int PAGE_SCHEMES_HELP = 22;
	/** How It Works opened from a finished farm's page in My Farms. */
	public static final int PAGE_MY_FARM_INFO = 23;
	/** Mobs and feeding controls for a finished farm in My Farms. */
	public static final int PAGE_FARM_CONTROLS = 24;
	/** Family palettes and saved swap presets, opened from Materials. */
	public static final int PAGE_SWAP_PRESETS = 25;
	/** Co-op trusted players management, opened from Settings. */
	public static final int PAGE_COOP = 26;
	/** Plus the category index, so a reopened menu returns to the same category. */
	public static final int PAGE_CATEGORY = 10;

	public static final int BUTTON_REQUIREMENTS = 100;
	public static final int BUTTON_BUILD = 101;
	public static final int BUTTON_DISCARD = 102;
	// Retired button ids, never reuse: 111, 120, 121, 145, 146.
	public static final int BUTTON_BACK = 103;
	public static final int BUTTON_MENU = 104;
	public static final int BUTTON_PAUSE = 105;
	public static final int BUTTON_DELIVER_ALL = 106;
	public static final int BUTTON_DELIVER_NEARBY = 107;
	public static final int BUTTON_PROTECT_FARMS = 108;
	public static final int BUTTON_RETURN_ALL = 109;
	public static final int BUTTON_FARM_INFO = 113;
	public static final int BUTTON_FARM_INFO_BACK = 114;
	public static final int BUTTON_SCHEMES = 110;
	public static final int BUTTON_SCHEMES_HELP = 112;
	public static final int BUTTON_SCHEMES_HELP_BACK = 115;
	public static final int BUTTON_QUEUE_START = 116;
	public static final int BUTTON_QUEUE_CLEAR = 117;
	public static final int BUTTON_MY_FARM_INFO = 118;
	public static final int BUTTON_FARM_CONTROLS = 119;
	public static final int BUTTON_STORAGE_ALERT = 122;
	public static final int BUTTON_COOP_OPEN = 123;
	public static final int BUTTON_COOP_BACK = 124;
	public static final int BUTTON_SPEED_OPEN = 140;
	public static final int BUTTON_SPEED_BACK = 141;
	public static final int BUTTON_FARM_OPEN = 147;
	public static final int BUTTON_FARM_BACK = 148;
	/** Plus the category index. */
	public static final int BUTTON_CATEGORY = 160;
	public static final int BUTTON_CATEGORY_BACK = 170;
	public static final int BUTTON_MATERIALS = 130;
	public static final int BUTTON_MATERIALS_BACK = 131;
	public static final int BUTTON_SWAP_BACK = 132;
	public static final int BUTTON_SWAP_PRESETS = 133;
	public static final int BUTTON_SWAP_PRESETS_BACK = 134;
	/** Plus the index in {@link BuildPace#LEVELS}. */
	public static final int BUTTON_PACE = 150;
	public static final int BUTTON_SCHEME = 200;
	public static final int BUTTON_SWAP_OPEN = 1000;
	/** Most schematics My Schematics lists: each takes one id from BUTTON_SCHEME up to BUTTON_SWAP_OPEN, where material swaps start. */
	public static final int MAX_SCHEMES = BUTTON_SWAP_OPEN - BUTTON_SCHEME;
	public static final int BUTTON_SWAP_PICK = 2000;
	/** Plus a percentage from 1 to 100, for the custom speed slider. */
	public static final int BUTTON_PACE_CUSTOM = 3000;
	public static final int BUTTON_TAB_BUILD = 3300;
	public static final int BUTTON_TAB_FARMS = 3301;
	public static final int BUTTON_TAB_SCHEMATICS = 3302;
	public static final int BUTTON_TAB_SETTINGS = 3303;

	/** The schematics My Schematics lists and can press: the first MAX_SCHEMES, since a longer list would read its ids as swaps. */
	public static <T> List<T> firstSchemes(List<T> schemes) {
		return schemes.size() > MAX_SCHEMES ? schemes.subList(0, MAX_SCHEMES) : schemes;
	}

	private final ScreenHandlerContext context;
	private final boolean client;
	private static final int PLAYER_SLOTS = 36;
	private final UUID playerId;
	private final PlayerInventory playerInventory;
	private Inventory materialInventory;
	/** What the slots were placed for: cards per row, and the material count that sets how far down the inventory is. */
	private int slotColumns = 1;
	/** Client only: card position of each material (see {@link RequirementsLayout#order}); identity until the page sorts. */
	private int[] slotOrder = identity();
	private int slotsFor;
	private String selectedFarm;
	/** Client: the farm the server's session held when {@link #followServerFarm} last looked; null before the first session. */
	private String syncedFarm;
	private int page;
	//? if <1.21 {
	/*/^* Set by the client's screen: 1.20.1's HandledScreen.drawSlot is private, so slots the scroll view cuts off are disabled instead. ^/
	private Predicate<Slot> shown = slot -> true;
	*///?} else {
	//?}
	private int buildIndex;
	private int phase;
	private int total;
	private int pace = BuildPace.DEFAULT;
	private int blocksPerSecond;
	private int maxRate = BuildPace.MAX_RATE;
	private int previewSwap = -1;
	private int nearbyDelivery;
	private int farmProtection;
	private int social;
	private int storageAlert = FarmPreferences.DEFAULT_STORAGE_ALERT;

	/** Protect My Farms for this player, as synced from the server: off, on, or {@link #PROTECTION_OFF_SERVER}. */
	public static final int PROTECTION_OFF = 0;
	public static final int PROTECTION_ON = 1;
	public static final int PROTECTION_OFF_SERVER = 2;
	/** Bits of the synced Protect My Farms state. */
	private static final int PROTECTION_MASK = 3;
	/** Bit of the synced social state; zero (nothing synced yet) reads as "allowed". */
	private static final int OTHER_FARMS_OFF_SERVER_BIT = 1;
	/** Bit of the synced social state; set when the server enables {@code capture_area_for_all}. */
	private static final int CAPTURE_FOR_ALL_BIT = 2;
	/** Bit of the synced social state; zero (nothing synced yet) reads as "allowed". */
	private static final int TRUSTED_PLAYERS_OFF_SERVER_BIT = 4;

	public DreamTableScreenHandler(int syncId, PlayerInventory inventory, TableSession session) {
		this(syncId, inventory, session.getPos(), session.getMaterials(), session.getSelectedFarm(), session.getPage(), phaseOf(session.getPhase()), session.getBuildIndex());
	}

	public DreamTableScreenHandler(int syncId, PlayerInventory inventory, OpenData data) {
		this(syncId, inventory, data.pos(), new SimpleInventory(FarmTemplate.MAX_SLOTS), data.farm(), data.page(), data.phase(), data.index());
	}

	private DreamTableScreenHandler(int syncId, PlayerInventory inventory, BlockPos pos, Inventory materials, String selectedFarm, int page, int phase, int buildIndex) {
		super(ModScreenHandlers.DREAM_TABLE.get(), syncId);
		this.context = ScreenHandlerContext.create(Entities.world(inventory.player), pos);
		this.client = Entities.world(inventory.player).isClient();
		this.playerId = inventory.player.getUuid();
		this.playerInventory = inventory;
		this.selectedFarm = selectedFarm == null ? "" : selectedFarm;
		this.page = page;
		this.phase = phase;
		this.buildIndex = buildIndex;
		this.total = totalFor(this.selectedFarm);
		addSlots(inventory, materials);
		addProperties(new Properties());
	}

	private void addSlots(PlayerInventory inventory, Inventory materials) {
		materialInventory = materials;
		FarmTemplate template = FarmTemplates.get(selectedFarm);
		slotsFor = template == null ? 0 : template.materials().size();
		for (int index = 0; index < FarmTemplate.MAX_SLOTS; index++) {
			addSlot(materialSlot(index));
		}
		for (int index = 0; index < PLAYER_SLOTS; index++) {
			addSlot(playerSlot(index));
		}
	}

	private static int[] identity() {
		int[] order = new int[FarmTemplate.MAX_SLOTS];
		for (int index = 0; index < order.length; index++) {
			order[index] = index;
		}
		return order;
	}

	private MaterialSlot materialSlot(int index) {
		int position = slotOrder[index];
		return new MaterialSlot(materialInventory, index, RequirementsLayout.slotX(position, slotColumns), RequirementsLayout.slotY(position, slotColumns), this);
	}

	/** Three inventory rows, then the hotbar. */
	private PlayerSlot playerSlot(int index) {
		boolean hotbar = index >= 27;
		return new PlayerSlot(playerInventory, hotbar ? index - 27 : index + 9, RequirementsLayout.playerSlotX(index, slotColumns),
				RequirementsLayout.playerSlotY(index, slotsFor, slotColumns));
	}

	/**
	 * The Requirements page lays its cards out by screen width and by how many materials the farm has, and both can change
	 * while the menu stays open. Slot coordinates are final, so the client replaces the slots (same ids and inventories,
	 * new coordinates) whenever either changes. The server never reads the coordinates.
	 */
	public void alignSlots(int columns) {
		alignSlots(columns, slotOrder);
	}

	/** The card position of a material on the Requirements page. */
	public int cardPosition(int index) {
		return index >= 0 && index < slotOrder.length ? slotOrder[index] : index;
	}

	public void alignSlots(int columns, int[] order) {
		FarmTemplate template = FarmTemplates.get(getSelectedFarm());
		int materials = template == null ? 0 : template.materials().size();
		int[] wanted = identity();
		System.arraycopy(order, 0, wanted, 0, Math.min(order.length, wanted.length));
		if (!client || columns == slotColumns && materials == slotsFor && java.util.Arrays.equals(wanted, slotOrder)) {
			return;
		}
		slotOrder = wanted;
		slotColumns = columns;
		slotsFor = materials;
		for (int index = 0; index < FarmTemplate.MAX_SLOTS; index++) {
			Slot slot = materialSlot(index);
			slot.id = index;
			slots.set(index, slot);
		}
		for (int index = 0; index < PLAYER_SLOTS; index++) {
			Slot slot = playerSlot(index);
			slot.id = FarmTemplate.MAX_SLOTS + index;
			slots.set(slot.id, slot);
		}
	}

	/** On the server the live session decides, since a repair or another action can change its farm without a button press; the client uses its synced copy. */
	public String getSelectedFarm() {
		TableSession table = client ? null : table();
		return table == null ? selectedFarm : table.getSelectedFarm();
	}

	//? if <1.21 {
	/*public void showOnly(Predicate<Slot> shown) {
		this.shown = shown;
	}

	boolean shown(Slot slot) {
		return shown.test(slot);
	}

	*///?} else {
	//?}
	public int getPage() {
		TableSession table = client ? null : table();
		return table == null ? page : table.getPage();
	}

	public int getBuildIndex() {
		return buildIndex;
	}

	public int getPhase() {
		return phase;
	}

	public int getTotal() {
		return total;
	}

	/** The farms this player has queued at this table, in line order, from the synced session. */
	public List<String> getQueuedFarms() {
		TableSession table = table();
		return table == null ? List.of() : table.queuedFarms();
	}

	/**
	 * Client: takes up the farm the server's session changed to on its own, such as the next queued farm starting or the Queue button
	 * clearing the session. The farm is not a menu property, so nothing else would show it. A first session, or one that holds the
	 * same farm, changes nothing, so a page shown ahead of the server stays.
	 */
	public void followServerFarm() {
		if (!client) {
			return;
		}
		String[] farm = {null};
		context.run((world, pos) -> {
			if (world.getBlockEntity(pos) instanceof DreamTableBlockEntity entity && entity.hasOwnSession()) {
				farm[0] = entity.session(playerId).getSelectedFarm();
			}
		});
		if (farm[0] == null) {
			return;
		}
		if (syncedFarm != null && !syncedFarm.equals(farm[0])) {
			selectedFarm = farm[0];
			total = totalFor(farm[0]);
		}
		syncedFarm = farm[0];
	}

	/** Why the build stopped or waits, from this player's synced session, or null. */
	public BuildIssue getIssue() {
		TableSession table = table();
		return table == null ? null : table.build().issue();
	}

	public int getPace() {
		return BuildPace.valid(pace);
	}

	/** The server's actual rate, which counts its configured limit and Creative; estimated from the pace until it arrives. */
	public int getBlocksPerSecond() {
		return blocksPerSecond > 0 ? blocksPerSecond : blocksPerSecondAt(getPace());
	}

	/** Whether the server lets players deliver from containers near the table; synced so the button can say why it is off. */
	public boolean nearbyDeliveryAllowed() {
		return nearbyDelivery != 0;
	}

	/** This player's "Protect My Farms" as the server holds it; {@link #PROTECTION_OFF_SERVER} when the server turned the feature off. */
	public int farmProtection() {
		return farmProtection & PROTECTION_MASK;
	}

	/** Whether the server lets players see other players' farm areas; synced so the Options card can say why it is off. */
	public boolean otherFarmsAllowed() {
		return (social & OTHER_FARMS_OFF_SERVER_BIT) == 0;
	}

	/** Whether the server allows non-operator players to use Capture Area. */
	public boolean captureForAllAllowed() {
		return (social & CAPTURE_FOR_ALL_BIT) != 0;
	}

	/** Whether the server allows co-op trusted players. */
	public boolean trustedPlayersAllowed() {
		return (social & TRUSTED_PLAYERS_OFF_SERVER_BIT) == 0;
	}

	/** The synced social state for the server's "Show Other Farms" switch. */
	static int socialState(boolean otherFarmsEnabled) {
		return socialState(otherFarmsEnabled, false, true);
	}

	static int socialState(boolean otherFarmsEnabled, boolean captureForAll) {
		return socialState(otherFarmsEnabled, captureForAll, true);
	}

	static int socialState(boolean otherFarmsEnabled, boolean captureForAll, boolean trustedPlayersEnabled) {
		return (otherFarmsEnabled ? 0 : OTHER_FARMS_OFF_SERVER_BIT)
				| (captureForAll ? CAPTURE_FOR_ALL_BIT : 0)
				| (trustedPlayersEnabled ? 0 : TRUSTED_PLAYERS_OFF_SERVER_BIT);
	}

	/** This player's storage alert threshold (0 = off, 75..100%), synced from the server. */
	public int storageAlertThreshold() {
		return FarmPreferences.normalizeStorageAlert(storageAlert);
	}

	private int storageAlertOnServer() {
		int[] value = {FarmPreferences.DEFAULT_STORAGE_ALERT};
		context.run((world, pos) -> {
			if (world.getServer() != null) {
				value[0] = FarmPreferences.of(world.getServer()).storageAlertThreshold(playerId);
			}
		});
		return value[0];
	}

	private int socialOnServer() {
		return socialState(DreamTableConfig.showOtherFarmsEnabled(), DreamTableConfig.captureAreaForAll(), DreamTableConfig.trustedPlayersEnabled());
	}

	private int farmProtectionOnServer() {
		if (!DreamTableConfig.farmProtectionEnabled()) {
			return PROTECTION_OFF_SERVER;
		}
		int[] state = {PROTECTION_OFF};
		context.run((world, pos) -> {
			if (world.getServer() != null) {
				state[0] = FarmPreferences.of(world.getServer()).protectsFarms(playerId) ? PROTECTION_ON : PROTECTION_OFF;
			}
		});
		return state[0];
	}

	/** The rate a speed level gives under the server's limit, for the estimates on the Options cards. */
	public int blocksPerSecondAt(int level) {
		return BuildPace.blocksPerSecond(level, maxRate);
	}

	public int deposited(int index) {
		TableSession table = table();
		return table == null ? 0 : table.deposited(index);
	}

	public int supplied(int index) {
		TableSession table = table();
		return table == null ? 0 : table.supplied(index);
	}

	/** True while delivered items wait unused (or sit in a slot), so Return All has something to give back. */
	public boolean holdsDelivered() {
		TableSession table = table();
		return table != null && table.hasDelivered();
	}

	public MaterialSpec material(int index) {
		FarmTemplate template = FarmTemplates.get(getSelectedFarm());
		if (template == null || index < 0 || index >= template.materials().size()) {
			return null;
		}
		return template.materials().get(index);
	}

	/** The item the player delivers for this material, after any swap. */
	public Item materialItem(int index) {
		MaterialSpec spec = material(index);
		if (spec == null) {
			return null;
		}
		TableSession table = table();
		return table == null ? spec.item() : table.resolve(spec.item());
	}

	public List<Item> swapOptions(int index) {
		MaterialSpec spec = material(index);
		return spec == null ? List.of() : MaterialSwaps.options(FarmTemplates.get(getSelectedFarm()), spec.item());
	}

	public boolean canSwap(int index) {
		TableSession table = table();
		return table != null && table.canSwap(index) && !swapOptions(index).isEmpty();
	}

	/** Current original -> replacement pairs active on this table's build. */
	public java.util.Map<Item, Item> activeSwaps() {
		FarmTemplate template = FarmTemplates.get(getSelectedFarm());
		TableSession table = table();
		if (template == null || table == null) {
			return java.util.Map.of();
		}
		java.util.Map<Item, Item> active = new java.util.LinkedHashMap<>();
		for (MaterialSpec spec : template.materials()) {
			Item resolved = table.resolve(spec.item());
			if (resolved != null && resolved != spec.item()) {
				active.put(spec.item(), resolved);
			}
		}
		return active;
	}

	/** True when at least one currently swapped material can still be reset to its original item. */
	public boolean anyActiveSwappable() {
		FarmTemplate template = FarmTemplates.get(getSelectedFarm());
		TableSession table = table();
		if (template == null || table == null) {
			return false;
		}
		for (int index = 0; index < template.materials().size(); index++) {
			Item original = template.materials().get(index).item();
			if (table.resolve(original) != original && canSwap(index)) {
				return true;
			}
		}
		return false;
	}

	public int getSwapMaterial() {
		if (client && previewSwap >= 0) {
			return previewSwap;
		}
		TableSession table = table();
		return table == null ? -1 : table.getSwapMaterial();
	}

	public void previewSwap(int index) {
		previewSwap = index;
	}

	public void previewPace(int value) {
		pace = BuildPace.valid(value);
	}

	/** Shows a page on the client right away, before the server confirms it. */
	public void preview(String farm, int nextPage) {
		this.selectedFarm = farm;
		this.page = nextPage;
		this.total = totalFor(farm);
	}

	public BlockPos getTablePos() {
		return context.get((world, pos) -> pos, BlockPos.ORIGIN);
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		TableSession table = table();
		if (!canUse(player) || !(player instanceof ServerPlayerEntity serverPlayer) || table == null) {
			return false;
		}
		FarmTemplates.refreshImports(Entities.serverWorld(serverPlayer).getServer());
		table.reconcileMaterials(serverPlayer);
		if (!TableButtons.press(table, serverPlayer, id)) {
			return false;
		}
		copyFrom(table);
		return true;
	}

	@Override
	public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
		TableSession table = table();
		int before = table == null ? 0 : table.deliveredCount();
		super.onSlotClick(slotIndex, button, actionType, player);
		if (table != null && player instanceof ServerPlayerEntity serverPlayer && getPage() == PAGE_REQUIREMENTS && table.deliveredCount() > before) {
			table.resumeAfterSlots(serverPlayer);
		}
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int index) {
		if (getPage() != PAGE_REQUIREMENTS) {
			return ItemStack.EMPTY;
		}
		Slot slot = this.slots.get(index);
		if (!slot.hasStack()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getStack();
		ItemStack original = stack.copy();
		boolean moved = index < FarmTemplate.MAX_SLOTS
				? insertItem(stack, FarmTemplate.MAX_SLOTS, this.slots.size(), true)
				: insertItem(stack, 0, FarmTemplate.MAX_SLOTS, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setStack(ItemStack.EMPTY);
		} else {
			slot.markDirty();
		}
		return original;
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return canUse(context, player, ModBlocks.DREAM_TABLE.get());
	}

	public static int phaseOf(String phase) {
		return switch (phase) {
			case DreamTableBlockEntity.PHASE_BUILDING -> 1;
			case DreamTableBlockEntity.PHASE_BLOCKED -> 2;
			case DreamTableBlockEntity.PHASE_DONE -> 3;
			case DreamTableBlockEntity.PHASE_NEED -> 4;
			case DreamTableBlockEntity.PHASE_PAUSED -> 5;
			default -> 0;
		};
	}

	private void copyFrom(TableSession table) {
		selectedFarm = table.getSelectedFarm();
		page = table.getPage();
		phase = phaseOf(table.getPhase());
		buildIndex = table.getBuildIndex();
		total = table.totalSteps();
		pace = table.build().pace();
		blocksPerSecond = table.build().blocksPerSecond();
		maxRate = DreamTableConfig.maxBlocksPerSecond();
	}

	/** This player's session at the table, looked up fresh each time because the client's copy is replaced on every sync. */
	private TableSession table() {
		TableSession[] found = new TableSession[1];
		context.run((world, pos) -> {
			if (world.getBlockEntity(pos) instanceof DreamTableBlockEntity blockEntity) {
				found[0] = blockEntity.session(playerId);
			}
		});
		return found[0];
	}

	private static int totalFor(String farm) {
		FarmTemplate template = FarmTemplates.get(farm);
		return template == null ? 0 : template.steps().size();
	}

	/** Page, build index, phase, step total, speed level, actual rate, server limit, two retired slots (always 0, kept so the indices stay), whether nearby delivery is on, this player's Protect My Farms state and the social state (the server's Show Other Farms switch), read from the table on the server and stored on the client. */
	private final class Properties implements PropertyDelegate {
		@Override
		public int get(int index) {
			TableSession table = client ? null : table();
			if (table != null) {
				return switch (index) {
					case 0 -> table.getPage();
					case 1 -> table.getBuildIndex();
					case 2 -> phaseOf(table.getPhase());
					case 3 -> table.totalSteps();
					case 4 -> table.build().pace();
					case 5 -> table.build().blocksPerSecond();
					case 6 -> DreamTableConfig.maxBlocksPerSecond();
					case 9 -> DreamTableConfig.deliverFromNearby() ? 1 : 0;
					case 10 -> farmProtectionOnServer();
					case 11 -> socialOnServer();
					case 12 -> storageAlertOnServer();
					default -> 0;
				};
			}
			return switch (index) {
				case 0 -> page;
				case 1 -> buildIndex;
				case 2 -> phase;
				case 3 -> total;
				case 4 -> pace;
				case 5 -> blocksPerSecond;
				case 6 -> maxRate;
				case 9 -> nearbyDelivery;
				case 10 -> farmProtection;
				case 11 -> social;
				case 12 -> storageAlert;
				default -> 0;
			};
		}

		@Override
		public void set(int index, int value) {
			switch (index) {
				case 0 -> page = value;
				case 1 -> buildIndex = value;
				case 2 -> phase = value;
				case 3 -> total = value;
				case 4 -> pace = value;
				case 5 -> blocksPerSecond = value;
				case 6 -> maxRate = value;
				case 9 -> nearbyDelivery = value;
				case 10 -> farmProtection = value;
				case 11 -> social = value;
				case 12 -> storageAlert = value;
				default -> {
				}
			}
		}

		@Override
		public int size() {
			return 13;
		}
	}

	private final class PlayerSlot extends Slot {
		private PlayerSlot(PlayerInventory inventory, int index, int x, int y) {
			super(inventory, index, x, y);
		}

		@Override
		public boolean isEnabled() {
			//? if <1.21 {
			/*return getPage() == PAGE_REQUIREMENTS && shown(this);
			*///?} else {
			return getPage() == PAGE_REQUIREMENTS;
			//?}
		}
	}
}
