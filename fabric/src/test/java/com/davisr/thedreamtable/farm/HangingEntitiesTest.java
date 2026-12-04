package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.schematic.SchematicReader;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class HangingEntitiesTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void vanillaSpongeAndLitematicaReadFacingAndVariantWithoutLeakingItems() {
		NbtCompound vanilla = vanillaWithHanging();
		FarmTemplate vanillaFarm = SchematicReader.fromRoot("test:vanilla", vanilla, true).template();
		assertNotNull(vanillaFarm);
		assertHangingSteps(vanillaFarm);

		NbtCompound spongeV2 = spongeV2WithHanging();
		FarmTemplate spongeV2Farm = SchematicReader.fromRoot("test:sponge2", spongeV2, true).template();
		assertNotNull(spongeV2Farm);
		assertHangingSteps(spongeV2Farm);

		NbtCompound spongeV3 = spongeV3WithHanging();
		FarmTemplate spongeV3Farm = SchematicReader.fromRoot("test:sponge3", spongeV3, true).template();
		assertNotNull(spongeV3Farm);
		assertHangingSteps(spongeV3Farm);

		NbtCompound litematic = litematicaWithHanging();
		FarmTemplate litematicFarm = SchematicReader.fromRoot("test:litematic", litematic, true).template();
		assertNotNull(litematicFarm);
		assertHangingSteps(litematicFarm);
	}

	@Test
	void missingOrInvalidHangingDataBehavesAsBefore() {
		NbtCompound root = new NbtCompound();
		NbtList palette = new NbtList();
		palette.add(NbtHelper.fromBlockState(Blocks.STONE.getDefaultState()));
		root.put("palette", palette);
		NbtList blocks = new NbtList();
		NbtCompound block = new NbtCompound();
		block.put("pos", ints(0, 0, 0));
		block.putInt("state", 0);
		blocks.add(block);
		root.put("blocks", blocks);

		NbtList entities = new NbtList();
		NbtCompound badFrame = new NbtCompound();
		badFrame.putString("id", "minecraft:item_frame");
		badFrame.putByte("Facing", (byte) 99);
		entities.add(vanillaEntity(0, 1, 0, badFrame));

		NbtCompound badPainting = new NbtCompound();
		badPainting.putString("id", "minecraft:painting");
		badPainting.putByte("facing", (byte) 7);
		badPainting.putString("variant", "not a valid id!!!");
		entities.add(vanillaEntity(1, 1, 0, badPainting));
		root.put("entities", entities);

		FarmTemplate farm = SchematicReader.fromRoot("test:invalid", root, true).template();
		assertNotNull(farm);
		List<FarmStep> entitySteps = farm.steps().stream().filter(FarmStep::isEntity).toList();
		assertEquals(2, entitySteps.size());
		assertNull(entitySteps.get(0).entityFacing());
		assertNull(entitySteps.get(1).entityFacing());
		assertNull(entitySteps.get(1).entityVariant());
	}

	@Test
	void templateCodecRoundtripsOptionalDataAndKeepsSignatureUnchanged() {
		FarmStep plainFrame = FarmStep.entity(0, 1, 0, EntityType.ITEM_FRAME, false).withItem(Items.ITEM_FRAME);
		FarmStep plainPainting = FarmStep.entity(1, 1, 0, EntityType.PAINTING, false).withItem(Items.PAINTING);
		FarmTemplate plain = FarmTemplate.of("test:sig", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				plainFrame,
				plainPainting
		));

		FarmTemplate withData = FarmTemplate.of("test:sig", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				plainFrame.withHanging(Direction.EAST, null),
				plainPainting.withHanging(Direction.WEST, "minecraft:courbet")
		));

		assertEquals(plain.signature(), withData.signature());

		FarmTemplate decodedNet = TemplateCodec.decode("test:sig", TemplateCodec.encode(withData, false));
		assertEquals(Direction.EAST, decodedNet.steps().get(1).entityFacing());
		assertNull(decodedNet.steps().get(1).entityVariant());
		assertEquals(Direction.WEST, decodedNet.steps().get(2).entityFacing());
		assertEquals("minecraft:courbet", decodedNet.steps().get(2).entityVariant());

		FarmTemplate decodedWorld = TemplateCodec.decode("test:sig", TemplateCodec.encode(withData, true));
		assertEquals(Direction.EAST, decodedWorld.steps().get(1).entityFacing());
		assertEquals("minecraft:courbet", decodedWorld.steps().get(2).entityVariant());

		// Old layout without Facing/Variant decodes with null.
		NbtCompound legacy = TemplateCodec.encode(plain, true);
		FarmTemplate decodedLegacy = TemplateCodec.decode("test:sig", legacy);
		assertNull(decodedLegacy.steps().get(1).entityFacing());
		assertNull(decodedLegacy.steps().get(2).entityVariant());
	}

	@Test
	void floorAndCeilingFramesStayVerticalAndMultiBlockPaintingsLandOnSameCells() {
		for (Direction farmFacing : List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)) {
			for (boolean mirrored : List.of(false, true)) {
				assertEquals(Direction.UP, FarmGeometry.orient(Direction.UP, farmFacing, mirrored));
				assertEquals(Direction.DOWN, FarmGeometry.orient(Direction.DOWN, farmFacing, mirrored));
			}
		}

		// 2x2 painting at template blocks (0, 1, 0)..(1, 2, 0) facing SOUTH: Pos floors to (1, 2, 0).
		FarmStep painting = FarmStep.entity(1, 2, 0, EntityType.PAINTING, false)
				.withHanging(Direction.SOUTH, "minecraft:match")
				.withItem(Items.PAINTING);
		FarmTemplate template = FarmTemplate.of("test:painting", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				FarmStep.block(1, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				painting
		));
		FarmSite southPlain = new FarmSite(BlockPos.ORIGIN, new BlockPos(10, 64, 10), Direction.SOUTH, false);
		FarmSite southMirrored = new FarmSite(BlockPos.ORIGIN, new BlockPos(10, 64, 10), Direction.SOUTH, true);
		FarmSite northPlain = new FarmSite(BlockPos.ORIGIN, new BlockPos(10, 64, 10), Direction.NORTH, false);

		// center of template is (0, 0, 0), mirrorSum is 1.
		// South plain: anchor (10,64,10) -> blocks x=10..11, y=65..66, z=10 -> attachPos (10, 65, 10).
		assertEquals(new BlockPos(10, 65, 10), HangingEntities.attachPos(template, southPlain, painting, 2, 2));
		// South mirrored: blocks x=10..11, y=65..66, z=10 -> attachPos MUST still be (10, 65, 10).
		assertEquals(new BlockPos(10, 65, 10), HangingEntities.attachPos(template, southMirrored, painting, 2, 2));
		// North plain (180 deg): facing NORTH, blocks x=9..10, y=65..66, z=10 -> attachPos for NORTH is max-X (10, 65, 10).
		assertEquals(new BlockPos(10, 65, 10), HangingEntities.attachPos(template, northPlain, painting, 2, 2));
	}

	@Test
	void repairSurveyAndPresenceMatchFacingVariantAndSameCellFrames() {
		FarmStep frameNorth = FarmStep.entity(0, 1, 0, EntityType.ITEM_FRAME, false)
				.withHanging(Direction.NORTH, null).withItem(Items.ITEM_FRAME);
		FarmStep frameEast = FarmStep.entity(0, 1, 0, EntityType.ITEM_FRAME, false)
				.withHanging(Direction.EAST, null).withItem(Items.ITEM_FRAME);
		FarmStep painting = FarmStep.entity(1, 1, 0, EntityType.PAINTING, false)
				.withHanging(Direction.SOUTH, "minecraft:kebab").withItem(Items.PAINTING);
		FarmTemplate template = FarmTemplate.of("test:repair", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				frameNorth,
				frameEast,
				painting
		));
		FarmSite site = new FarmSite(BlockPos.ORIGIN, new BlockPos(10, 64, 10), Direction.SOUTH, false);
		List<FarmSpawns.PaidEntityStep> rawSteps = FarmSpawns.paidEntitySteps(template, site);
		// Two frames in the same cell with different facings are NOT deduplicated.
		assertEquals(3, rawSteps.size());

		List<FarmSpawns.PaidEntityStep> steps = rawSteps.stream()
				.map(s -> new FarmSpawns.PaidEntityStep(s.index(), s.pos(), s.step(), s.duplicates(),
						s.pos(), site.orient(s.step().entityFacing()), s.step().entityVariant()))
				.toList();
		Box box = site.footprint(template).expand(FarmSpawns.ENTITY_SEARCH_MARGIN);
		BlockPos framePos = steps.get(0).pos();
		BlockPos paintPos = steps.get(2).pos();

		FarmSpawns.EntitySurvey wrongFacingAndVariant = FarmSpawns.surveyEntities(steps, box, p -> true, null, List.of(
				new FarmSpawns.LoadedEntity<>("f1", EntityType.ITEM_FRAME, Vec3d.ofCenter(framePos), null, 0,
						framePos, Direction.SOUTH, null),
				new FarmSpawns.LoadedEntity<>("p1", EntityType.PAINTING, Vec3d.ofCenter(paintPos), null, 0,
						paintPos, Direction.SOUTH, "minecraft:aztec")
		));
		assertEquals(FarmSpawns.Result.FAILED, wrongFacingAndVariant.ofStep(1));
		assertEquals(FarmSpawns.Result.FAILED, wrongFacingAndVariant.ofStep(2));
		assertEquals(FarmSpawns.Result.FAILED, wrongFacingAndVariant.ofStep(3));

		FarmSpawns.EntitySurvey matched = FarmSpawns.surveyEntities(steps, box, p -> true, null, List.of(
				new FarmSpawns.LoadedEntity<>("f1", EntityType.ITEM_FRAME, Vec3d.ofCenter(framePos), null, 0,
						framePos, Direction.NORTH, null),
				new FarmSpawns.LoadedEntity<>("f2", EntityType.ITEM_FRAME, Vec3d.ofCenter(framePos), null, 0,
						framePos, Direction.EAST, null),
				new FarmSpawns.LoadedEntity<>("p1", EntityType.PAINTING, Vec3d.ofCenter(paintPos), null, 0,
						paintPos, Direction.SOUTH, "minecraft:kebab")
		));
		assertEquals(FarmSpawns.Result.PRESENT, matched.ofStep(1));
		assertEquals(FarmSpawns.Result.PRESENT, matched.ofStep(2));
		assertEquals(FarmSpawns.Result.PRESENT, matched.ofStep(3));

		FarmAreas.Presence presence = FarmAreas.presence(template, site, Map.of(), p -> true, p -> true,
				p -> Blocks.STONE.getDefaultState(), (p, s) -> FarmSpawns.Result.FAILED);
		assertEquals(Map.of(Items.ITEM_FRAME, 2, Items.PAINTING, 1), presence.needs());
	}

	@Test
	void vanillaPaintingsUsePosCentreOverHangingBlockPos() {
		NbtCompound root = new NbtCompound();
		NbtList palette = new NbtList();
		palette.add(NbtHelper.fromBlockState(Blocks.STONE.getDefaultState()));
		root.put("palette", palette);
		NbtList blocks = new NbtList();
		NbtCompound block = new NbtCompound();
		block.put("pos", ints(0, 0, 0));
		block.putInt("state", 0);
		blocks.add(block);
		root.put("blocks", blocks);

		NbtList entities = new NbtList();
		// 2x2 painting facing SOUTH (horizontal 0): hanging blockPos=(0,1,0), centre pos=(1.0, 2.0, 0.03125).
		NbtCompound south2x2 = new NbtCompound();
		south2x2.put("blockPos", ints(0, 1, 0));
		south2x2.put("pos", doubles(1.0, 2.0, 0.03125));
		south2x2.put("nbt", paintingNbt(0, "minecraft:match"));
		entities.add(south2x2);

		// 1x2 painting facing WEST (horizontal 1): hanging blockPos=(0,1,0), centre pos=(0.96875, 2.0, 0.5).
		NbtCompound west1x2 = new NbtCompound();
		west1x2.put("blockPos", ints(0, 1, 0));
		west1x2.put("pos", doubles(0.96875, 2.0, 0.5));
		west1x2.put("nbt", paintingNbt(1, "minecraft:graham"));
		entities.add(west1x2);
		root.put("entities", entities);

		FarmTemplate farm = SchematicReader.fromRoot("test:vanilla_painting_pos", root, true).template();
		assertNotNull(farm);
		List<FarmStep> paintings = farm.steps().stream().filter(FarmStep::isEntity).toList();
		assertEquals(2, paintings.size());

		// Both steps store floored centre, and attachPos recovers (0, 1, 0) in plain south placement.
		FarmSite plain = new FarmSite(BlockPos.ORIGIN, BlockPos.ORIGIN, Direction.SOUTH, false);
		FarmStep s2x2 = paintings.stream().filter(s -> s.entityFacing() == Direction.SOUTH).findFirst().orElseThrow();
		assertEquals(1, s2x2.x());
		assertEquals(2, s2x2.y());
		assertEquals(0, s2x2.z());
		assertEquals(new BlockPos(0, 1, 0), HangingEntities.attachPos(farm, plain, s2x2, 2, 2));

		FarmStep s1x2 = paintings.stream().filter(s -> s.entityFacing() == Direction.WEST).findFirst().orElseThrow();
		assertEquals(0, s1x2.x());
		assertEquals(2, s1x2.y());
		assertEquals(0, s1x2.z());
		assertEquals(new BlockPos(0, 1, 0), HangingEntities.attachPos(farm, plain, s1x2, 1, 2));
	}

	@Test
	void paintingDropsVariantWithoutValidHorizontalFacingAndMatchesUnregisteredAsNone() {
		// In schematic: valid variant with missing/invalid facing -> variant is dropped too.
		NbtCompound root = new NbtCompound();
		NbtList palette = new NbtList();
		palette.add(NbtHelper.fromBlockState(Blocks.STONE.getDefaultState()));
		root.put("palette", palette);
		NbtList blocks = new NbtList();
		NbtCompound block = new NbtCompound();
		block.put("pos", ints(0, 0, 0));
		block.putInt("state", 0);
		blocks.add(block);
		root.put("blocks", blocks);
		NbtCompound noFacing = new NbtCompound();
		noFacing.putString("id", "minecraft:painting");
		noFacing.putString("variant", "minecraft:courbet");
		NbtList entities = new NbtList();
		entities.add(vanillaEntity(0, 1, 0, noFacing));
		root.put("entities", entities);

		FarmTemplate fromSchematic = SchematicReader.fromRoot("test:no_facing", root, true).template();
		assertNotNull(fromSchematic);
		FarmStep p = fromSchematic.steps().get(1);
		assertNull(p.entityFacing());
		assertNull(p.entityVariant());

		// In saved layout: vertical facing ("up") on a painting -> treated as no facing, and variant is dropped.
		FarmTemplate savedVertical = FarmTemplate.of("test:vert_painting", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				FarmStep.entity(0, 1, 0, EntityType.PAINTING, false).withHanging(Direction.UP, "minecraft:courbet").withItem(Items.PAINTING)
		));
		FarmTemplate decodedVertical = TemplateCodec.decode("test:vert_painting", TemplateCodec.encode(savedVertical, true));
		assertNull(decodedVertical.steps().get(1).entityFacing());
		assertNull(decodedVertical.steps().get(1).entityVariant());

		// Unregistered variant resolved as null matches spawned default painting ("minecraft:kebab").
		FarmStep unregistered = FarmStep.entity(0, 1, 0, EntityType.PAINTING, false)
				.withHanging(Direction.SOUTH, "gone_mod:custom_art").withItem(Items.PAINTING);
		FarmTemplate unregTemplate = FarmTemplate.of("test:unreg", List.of(
				FarmStep.block(0, 0, 0, Blocks.STONE.getDefaultState(), Items.STONE),
				unregistered
		));
		FarmSite site = new FarmSite(BlockPos.ORIGIN, new BlockPos(10, 64, 10), Direction.SOUTH, false);
		List<FarmSpawns.PaidEntityStep> steps = FarmSpawns.paidEntitySteps(unregTemplate, site).stream()
				.map(s -> new FarmSpawns.PaidEntityStep(s.index(), s.pos(), s.step(), s.duplicates(),
						s.pos(), Direction.SOUTH, null))
				.toList();
		BlockPos pos = steps.get(0).pos();
		FarmSpawns.EntitySurvey survey = FarmSpawns.surveyEntities(
				steps, site.footprint(unregTemplate).expand(FarmSpawns.ENTITY_SEARCH_MARGIN), pos1 -> true, null,
				List.of(new FarmSpawns.LoadedEntity<>("p1", EntityType.PAINTING, Vec3d.ofCenter(pos), null, 0,
						pos, Direction.SOUTH, "minecraft:kebab")));
		assertEquals(FarmSpawns.Result.PRESENT, survey.ofStep(1));
	}

	private static void assertHangingSteps(FarmTemplate farm) {
		List<FarmStep> entities = farm.steps().stream().filter(FarmStep::isEntity).toList();
		assertEquals(3, entities.size());

		assertEquals(EntityType.ITEM_FRAME, entities.get(0).entity());
		assertEquals(Direction.UP, entities.get(0).entityFacing());
		assertEquals(Items.ITEM_FRAME, entities.get(0).item());

		assertEquals(EntityType.GLOW_ITEM_FRAME, entities.get(1).entity());
		assertEquals(Direction.WEST, entities.get(1).entityFacing());
		assertEquals(Items.GLOW_ITEM_FRAME, entities.get(1).item());

		assertEquals(EntityType.PAINTING, entities.get(2).entity());
		assertEquals(Direction.EAST, entities.get(2).entityFacing());
		assertEquals("minecraft:courbet", entities.get(2).entityVariant());
		assertEquals(Items.PAINTING, entities.get(2).item());
	}

	private static NbtCompound vanillaWithHanging() {
		NbtCompound root = new NbtCompound();
		NbtList palette = new NbtList();
		palette.add(NbtHelper.fromBlockState(Blocks.STONE.getDefaultState()));
		root.put("palette", palette);
		NbtList blocks = new NbtList();
		NbtCompound block = new NbtCompound();
		block.put("pos", ints(0, 0, 0));
		block.putInt("state", 0);
		blocks.add(block);
		root.put("blocks", blocks);

		NbtList entities = new NbtList();
		entities.add(vanillaEntity(0, 1, 0, frameNbt("minecraft:item_frame", 1)));
		entities.add(vanillaEntity(1, 1, 0, frameNbt("minecraft:glow_item_frame", 4)));
		entities.add(vanillaEntity(2, 1, 0, paintingNbt(3, "minecraft:courbet")));
		root.put("entities", entities);
		return root;
	}

	private static NbtCompound spongeV2WithHanging() {
		NbtCompound root = new NbtCompound();
		root.putInt("Width", 3);
		root.putInt("Height", 2);
		root.putInt("Length", 1);
		NbtCompound palette = new NbtCompound();
		palette.putInt("minecraft:stone", 0);
		root.put("Palette", palette);
		root.putByteArray("BlockData", new byte[]{0, 0, 0, 0, 0, 0});
		NbtList entities = new NbtList();
		entities.add(spongeV2Entity(0, 1, 0, frameNbt("minecraft:item_frame", 1)));
		entities.add(spongeV2Entity(1, 1, 0, frameNbt("minecraft:glow_item_frame", 4)));
		entities.add(spongeV2Entity(2, 1, 0, paintingNbt(3, "minecraft:courbet")));
		root.put("Entities", entities);
		return root;
	}

	private static NbtCompound spongeV3WithHanging() {
		NbtCompound root = new NbtCompound();
		root.putInt("Width", 3);
		root.putInt("Height", 2);
		root.putInt("Length", 1);
		NbtCompound blocks = new NbtCompound();
		NbtCompound palette = new NbtCompound();
		palette.putInt("minecraft:stone", 0);
		blocks.put("Palette", palette);
		blocks.putByteArray("Data", new byte[]{0, 0, 0, 0, 0, 0});
		root.put("Blocks", blocks);
		NbtList entities = new NbtList();
		entities.add(spongeV3Entity(0, 1, 0, "minecraft:item_frame", frameNbt("minecraft:item_frame", 1)));
		entities.add(spongeV3Entity(1, 1, 0, "minecraft:glow_item_frame", frameNbt("minecraft:glow_item_frame", 4)));
		entities.add(spongeV3Entity(2, 1, 0, "minecraft:painting", paintingNbt(3, "minecraft:courbet")));
		root.put("Entities", entities);
		return root;
	}

	private static NbtCompound litematicaWithHanging() {
		NbtCompound root = new NbtCompound();
		NbtCompound regions = new NbtCompound();
		NbtCompound region = new NbtCompound();
		NbtCompound pos = new NbtCompound();
		pos.putInt("x", 0);
		pos.putInt("y", 0);
		pos.putInt("z", 0);
		region.put("Position", pos);
		NbtCompound size = new NbtCompound();
		size.putInt("x", 3);
		size.putInt("y", 2);
		size.putInt("z", 1);
		region.put("Size", size);
		NbtList palette = new NbtList();
		palette.add(NbtHelper.fromBlockState(Blocks.STONE.getDefaultState()));
		region.put("BlockStatePalette", palette);
		region.putLongArray("BlockStates", new long[]{0L});
		NbtList entities = new NbtList();
		entities.add(spongeV2Entity(0, 1, 0, frameNbt("minecraft:item_frame", 1)));
		entities.add(spongeV2Entity(1, 1, 0, frameNbt("minecraft:glow_item_frame", 4)));
		entities.add(spongeV2Entity(2, 1, 0, paintingNbt(3, "minecraft:courbet")));
		region.put("Entities", entities);
		regions.put("Main", region);
		root.put("Regions", regions);
		return root;
	}

	private static NbtCompound frameNbt(String id, int facing) {
		NbtCompound nbt = new NbtCompound();
		nbt.putString("id", id);
		nbt.putByte("Facing", (byte) facing);
		NbtCompound item = new NbtCompound();
		item.putString("id", "minecraft:diamond_block");
		item.putByte("Count", (byte) 1);
		nbt.put("Item", item);
		nbt.putByte("ItemRotation", (byte) 3);
		nbt.putString("CustomName", "\"Free Diamond\"");
		nbt.put("Tags", tagsList());
		return nbt;
	}

	private static NbtCompound paintingNbt(int horizontalFacing, String variant) {
		NbtCompound nbt = new NbtCompound();
		nbt.putString("id", "minecraft:painting");
		nbt.putByte("facing", (byte) horizontalFacing);
		nbt.putString("variant", variant);
		nbt.putString("CustomName", "\"Secret\"");
		return nbt;
	}

	private static NbtList tagsList() {
		NbtList list = new NbtList();
		list.add(NbtString.of("secret_tag"));
		return list;
	}

	private static NbtCompound vanillaEntity(int x, int y, int z, NbtCompound nbt) {
		NbtCompound entry = new NbtCompound();
		entry.put("blockPos", ints(x, y, z));
		entry.put("pos", doubles(x + 0.5, y + 0.5, z + 0.5));
		entry.put("nbt", nbt);
		return entry;
	}

	private static NbtCompound spongeV2Entity(int x, int y, int z, NbtCompound nbt) {
		NbtCompound entry = nbt.copy();
		entry.put("Pos", doubles(x + 0.5, y + 0.5, z + 0.5));
		return entry;
	}

	private static NbtCompound spongeV3Entity(int x, int y, int z, String id, NbtCompound data) {
		NbtCompound entry = new NbtCompound();
		entry.putString("Id", id);
		entry.put("Pos", doubles(x + 0.5, y + 0.5, z + 0.5));
		entry.put("Data", data);
		return entry;
	}

	private static NbtList ints(int x, int y, int z) {
		NbtList list = new NbtList();
		list.add(NbtInt.of(x));
		list.add(NbtInt.of(y));
		list.add(NbtInt.of(z));
		return list;
	}

	private static NbtList doubles(double x, double y, double z) {
		NbtList list = new NbtList();
		list.add(NbtDouble.of(x));
		list.add(NbtDouble.of(y));
		list.add(NbtDouble.of(z));
		return list;
	}
}
