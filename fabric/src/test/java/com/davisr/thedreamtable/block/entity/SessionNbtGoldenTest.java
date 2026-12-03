package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.farm.FarmDismantler;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmBuilder;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.ParkedProjects;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a table session saves when its project ends or moves, frozen as saved NBT: after a discard, when the table breaks and parks it, and
 * when another farm is chosen. The state is built through the session's own methods (a few steps of progress come from the build
 * progress writer, since starting a build needs a player), and every saved form must read back and save again as the same NBT. Without a
 * world nothing is handed to a player and no farm is taken apart; that part is not covered here (see each test).
 */
class SessionNbtGoldenTest {
	private static final UUID PLAYER = UUID.fromString("10000000-0000-0000-0000-000000000003");
	private static final String OVERWORLD = "minecraft:overworld";

	private static String cane() {
		return FarmOptions.SUGAR_CANE.id();
	}

	/** The static registries resolve items; the empty manager resolves none. */
	private static DynamicRegistryManager registries() {
		return DynamicRegistryManager.of(Registries.REGISTRIES);
	}

	private static void golden(String expected, NbtCompound actual) {
		assertEquals(expected, actual.toString());
	}

	private static NbtCompound saved(TableSession session) {
		NbtCompound nbt = new NbtCompound();
		session.write(nbt, registries());
		return nbt;
	}

	private static TableSession loaded(DreamTableBlockEntity table, NbtCompound nbt) {
		TableSession session = new TableSession(table, PLAYER);
		session.read(nbt, registries());
		return session;
	}

	/** Reading a saved session and saving it again must change nothing. */
	private static void assertSavesBackAsRead(DreamTableBlockEntity table, NbtCompound nbt) {
		assertEquals(nbt, saved(loaded(table, nbt)));
	}

	/**
	 * A session the way a player leaves it: a farm chosen, a material swapped and delivered ({@code hoppers} above the 11 the farm needs leave
	 * a surplus in the slot), a spot placed and aimed at, a farm queued behind.
	 */
	private static NbtCompound project(DreamTableBlockEntity table, int hoppers) {
		TableSession session = new TableSession(table, PLAYER);
		session.setSelectedFarm(cane(), null);
		session.restoreSwaps(Map.of(Items.GLASS, Items.WHITE_STAINED_GLASS));
		// A slot takes the material of its own index (stone bricks 0, hopper 1, chest 2, glass 5); what a card does not need stays in the slot.
		session.getMaterials().setStack(0, new ItemStack(Items.STONE_BRICKS, 40));
		session.getMaterials().setStack(1, new ItemStack(Items.HOPPER, hoppers));
		session.getMaterials().setStack(2, new ItemStack(Items.CHEST, 1));
		session.getMaterials().setStack(5, new ItemStack(Items.WHITE_STAINED_GLASS, 12));
		session.setPage(DreamTableScreenHandler.PAGE_MATERIALS);
		session.setPlacement(new BlockPos(10, 64, -20), Direction.EAST, true);
		session.rememberAim(Identifier.tryParse(OVERWORLD), new BlockPos(10, 64, -20), Direction.EAST, true);
		NbtCompound nbt = saved(session);
		NbtList queue = new NbtList();
		queue.add(SessionQueue.entry(FarmOptions.BAMBOO.id(), new AimedSpot(new BlockPos(200, 64, 0), Direction.NORTH, false, Identifier.tryParse(OVERWORLD)), Map.of()));
		nbt.put("Queue", queue);
		return nbt;
	}

	/** Three steps placed and paid, as a build leaves them, on top of {@link #project}; the world it stands in is already known, as after a first park. */
	private static NbtCompound build(DreamTableBlockEntity table, BuildProgress progress, int hoppers) {
		NbtCompound nbt = project(table, hoppers);
		progress.start(PLAYER, true, FarmTemplates.get(cane()).signature());
		for (int step = 0; step < 3; step++) {
			progress.recordPlaced(true);
			progress.advance();
		}
		progress.write(nbt);
		nbt.putString("MovedBuildDimension", OVERWORLD);
		return nbt;
	}

	/** Discard's own tail, which takes apart only with a world: it is private, so it is called the way the public discard calls it. */
	private static void discard(TableSession session) throws ReflectiveOperationException {
		Method discard = TableSession.class.getDeclaredMethod("discard", World.class, PlayerEntity.class, boolean.class);
		discard.setAccessible(true);
		discard.invoke(session, null, null, true);
	}

	private static NbtCompound parkedStore(ParkedProjects store) {
		//? if <1.21 {
		/*return store.writeNbt(new NbtCompound());
		*///?} else {
		return store.writeNbt(new NbtCompound(), null);
		//?}
	}

	@Test
	void chosenFarmWithDeliveriesSavesBackAsRead() {
		DreamTableBlockEntity table = TableTestContent.table();
		NbtCompound project = project(table, 64);
		golden(
				//? if <1.21 {
				/*"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{Count:53b,id:\"minecraft:hopper\"}],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				*///?} elif 1.21.1 {
				"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{count:53,id:\"minecraft:hopper\"}],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				//?} else {
				/*"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DataVersion:4671,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{count:53,id:\"minecraft:hopper\"}],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				*///?}
				project);
		assertSavesBackAsRead(table, project);
	}

	@Test
	void choosingAnotherFarmClearsTheProjectAndKeepsTheQueueAndSpeed() {
		DreamTableBlockEntity table = TableTestContent.table();
		TableSession session = loaded(table, build(table, new BuildProgress(), 5));
		golden(
				//? if <1.21.11 {
				"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:3,ClearedLayers:[L;],Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:1.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,5,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:-2436952895899130566L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[],MovedBuildDimension:\"minecraft:overworld\",Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;7L],Phase:\"building\",PlacedSteps:[L;7L],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				//?} else {
				/*"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:3,ClearedLayers:[L;],Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:1.0f,DataVersion:4671,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,5,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:-2436952895899130566L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[],MovedBuildDimension:\"minecraft:overworld\",Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;7L],Phase:\"building\",PlacedSteps:[L;7L],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				*///?}
				saved(session));

		session.setSelectedFarm(FarmOptions.BAMBOO.id(), null);

		NbtCompound after = saved(session);
		golden(
				//? if <1.21.11 {
				"{BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DeliveredItems:[],Deposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[],Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"bamboo\",SwapMaterial:-1,Swaps:[]}",
				//?} else {
				/*"{BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DataVersion:4671,DeliveredItems:[],Deposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[],Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"bamboo\",SwapMaterial:-1,Swaps:[]}",
				*///?}
				after);
		assertEquals(FarmOptions.BAMBOO.id(), session.getSelectedFarm());
		assertSavesBackAsRead(table, after);
		// Without a world the delivered items are not handed anywhere: that call (MaterialDesk.returnAll with the receiver) needs a world.
		assertTrue(session.getMaterials().isEmpty());
		assertTrue(session.swapKey().isEmpty());
	}

	@Test
	void discardEmptiesTheSessionAndForgetsItsOwner() throws ReflectiveOperationException {
		DreamTableBlockEntity table = TableTestContent.table();
		TableSession session = loaded(table, build(table, new BuildProgress(), 64));

		discard(session);

		NbtCompound after = saved(session);
		golden(
				//? if <1.21.11 {
				"{BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DeliveredItems:[],Deposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[],Page:0,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"\",SwapMaterial:-1,Swaps:[]}",
				//?} else {
				/*"{BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DataVersion:4671,DeliveredItems:[],Deposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[],Page:0,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"\",SwapMaterial:-1,Swaps:[]}",
				*///?}
				after);
		assertEquals("", session.getSelectedFarm());
		assertSavesBackAsRead(table, after);
	}

	/** The job a discard hands to the table, built from the same session state the way the discard builds it; the table saves it as this compound. */
	@Test
	void theDismantlingJobOfADiscardedBuildSavesBackAsRead() {
		DreamTableBlockEntity table = TableTestContent.table();
		BuildProgress progress = new BuildProgress();
		TableSession session = loaded(table, build(table, progress, 64));
		FarmTemplate template = FarmTemplates.get(cane());

		FarmDismantler job = new FarmDismantler(PLAYER, session.getSelectedFarm(), template.signature(), FarmBuilder.site(session), session.swaps(),
				progress.placedSteps(), progress.paidSteps(), progress.index());

		NbtCompound written = new NbtCompound();
		job.write(written);
		golden(
				"{AreaSpot:3023656894528L,Farm:\"sugarcane\",FarmSignature:-2436952895899130566L,Host:27487791104064L,Next:2,PaidSteps:[L;7L],PlacedSteps:[L;7L],Player:[I;268435456,0,0,3],Removed:0,Site:{Anchor:3023656894528L,Facing:\"east\",Mirrored:1b,Table:27487791104064L},Standing:[L;],Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				written);
		NbtCompound again = new NbtCompound();
		FarmDismantler.read(written).write(again);
		assertEquals(written, again);
	}

	@Test
	void aProjectIsParkedWithItsDeliveriesAndLeavesTheSessionWithoutThem() {
		DreamTableBlockEntity table = TableTestContent.table();
		TableSession session = loaded(table, project(table, 64));
		assertEquals(TableSession.ParkKind.PROJECT, session.parkKind());

		NbtCompound parked = session.park(null, registries());

		golden(
				//? if <1.21 {
				/*"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{Count:53b,id:\"minecraft:hopper\"}],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				*///?} elif 1.21.1 {
				"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{count:53,id:\"minecraft:hopper\"}],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				//?} else {
				/*"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DataVersion:4671,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{count:53,id:\"minecraft:hopper\"}],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				*///?}
				parked);
		golden(
				//? if <1.21.11 {
				"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DeliveredItems:[],Deposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[]}",
				//?} else {
				/*"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DataVersion:4671,DeliveredItems:[],Deposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[]}",
				*///?}
				saved(session));
		assertSavesBackAsRead(table, parked);
		ParkedProjects store = new ParkedProjects();
		assertTrue(store.park(PLAYER, parked));
		golden(
				//? if <1.21 {
				/*"{Held:[],Players:{10000000-0000-0000-0000-000000000003:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{Count:53b,id:\"minecraft:hopper\"}],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}]}}",
				*///?} elif 1.21.1 {
				"{Held:[],Players:{10000000-0000-0000-0000-000000000003:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{count:53,id:\"minecraft:hopper\"}],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}]}}",
				//?} else {
				/*"{Held:[],Players:{\"10000000-0000-0000-0000-000000000003\":[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},BlocksPerSecond:1050,BuildIndex:0,Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:0.0f,DataVersion:4671,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"south\",FarmSignature:0L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{count:53,id:\"minecraft:hopper\"}],Page:5,PaidSteps:[L;],Phase:\"idle\",PlacedSteps:[L;],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}]}}",
				*///?}
				parkedStore(store));
		List<NbtCompound> restored = new ArrayList<>();
		assertTrue(store.restore(PLAYER, project -> restored.add(project)));
		assertEquals(parked, restored.get(0));
	}

	@Test
	void aStartedBuildIsParkedPausedAtItsSpot() {
		DreamTableBlockEntity table = TableTestContent.table();
		TableSession session = loaded(table, build(table, new BuildProgress(), 64));
		assertEquals(TableSession.ParkKind.BUILD, session.parkKind());

		NbtCompound parked = session.park(null, registries());

		golden(
				//? if <1.21 {
				/*"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:3,ClearedLayers:[L;],Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:1.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:-2436952895899130566L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{Count:53b,id:\"minecraft:hopper\"}],MovedBuildDimension:\"minecraft:overworld\",Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;7L],Phase:\"paused\",PlacedSteps:[L;7L],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				*///?} elif 1.21.1 {
				"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:3,ClearedLayers:[L;],Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:1.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:-2436952895899130566L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{count:53,id:\"minecraft:hopper\"}],MovedBuildDimension:\"minecraft:overworld\",Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;7L],Phase:\"paused\",PlacedSteps:[L;7L],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				//?} else {
				/*"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:3,ClearedLayers:[L;],Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:1.0f,DataVersion:4671,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:-2436952895899130566L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{count:53,id:\"minecraft:hopper\"}],MovedBuildDimension:\"minecraft:overworld\",Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;7L],Phase:\"paused\",PlacedSteps:[L;7L],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}",
				*///?}
				parked);
		golden(
				//? if <1.21.11 {
				"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:3,ClearedLayers:[L;],Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:1.0f,DeliveredItems:[],Deposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:-2436952895899130566L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[],MovedBuildDimension:\"minecraft:overworld\",Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;7L],Phase:\"paused\",PlacedSteps:[L;7L],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[]}",
				//?} else {
				/*"{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:3,ClearedLayers:[L;],Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:1.0f,DataVersion:4671,DeliveredItems:[],Deposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:-2436952895899130566L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[],MovedBuildDimension:\"minecraft:overworld\",Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;7L],Phase:\"paused\",PlacedSteps:[L;7L],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[]}",
				*///?}
				saved(session));
		assertSavesBackAsRead(table, parked);
		ParkedProjects store = new ParkedProjects();
		assertTrue(store.park(PLAYER, parked));
		golden(
				//? if <1.21 {
				/*"{Held:[],Players:{10000000-0000-0000-0000-000000000003:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:3,ClearedLayers:[L;],Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:1.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:-2436952895899130566L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{Count:53b,id:\"minecraft:hopper\"}],MovedBuildDimension:\"minecraft:overworld\",Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;7L],Phase:\"paused\",PlacedSteps:[L;7L],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}]}}",
				*///?} elif 1.21.1 {
				"{Held:[],Players:{10000000-0000-0000-0000-000000000003:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:3,ClearedLayers:[L;],Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:1.0f,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:-2436952895899130566L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{count:53,id:\"minecraft:hopper\"}],MovedBuildDimension:\"minecraft:overworld\",Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;7L],Phase:\"paused\",PlacedSteps:[L;7L],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}]}}",
				//?} else {
				/*"{Held:[],Players:{\"10000000-0000-0000-0000-000000000003\":[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"east\",Mirror:1b,X:10,Y:64,Z:-20},AnchorX:10,AnchorY:64,AnchorZ:-20,BlocksPerSecond:1050,BuildIndex:3,ClearedLayers:[L;],Consumed:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Credit:1.0f,DataVersion:4671,DeliveredItems:[\"minecraft:stone_bricks\",\"minecraft:hopper\",\"minecraft:chest\",\"\",\"\",\"minecraft:white_stained_glass\"],Deposited:[I;40,11,1,0,0,12,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],FarmFacing:\"east\",FarmMirror:1b,FarmSignature:-2436952895899130566L,FinishedRecorded:0b,FreeDeposited:[I;0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],Kept:0,Materials:[{count:53,id:\"minecraft:hopper\"}],MovedBuildDimension:\"minecraft:overworld\",Owner:[I;268435456,0,0,3],Page:5,PaidSteps:[L;7L],Phase:\"paused\",PlacedSteps:[L;7L],Queue:[{Aim:{Dimension:\"minecraft:overworld\",Facing:\"north\",Mirror:0b,X:200,Y:64,Z:0},SelectedFarm:\"bamboo\",Swaps:[]}],Repair:0b,SelectedFarm:\"sugarcane\",SwapMaterial:-1,Swaps:[{From:\"minecraft:glass\",To:\"minecraft:white_stained_glass\"}]}]}}",
				*///?}
				parkedStore(store));
		List<NbtCompound> restored = new ArrayList<>();
		assertTrue(store.restore(PLAYER, project -> restored.add(project)));
		assertEquals(parked, restored.get(0));
	}

	@Test
	void anEmptySessionParksNothing() {
		DreamTableBlockEntity table = TableTestContent.table();
		TableSession session = new TableSession(table, PLAYER);

		assertEquals(TableSession.ParkKind.NOTHING, session.parkKind());
		assertNull(session.park(null, registries()));
	}
}
