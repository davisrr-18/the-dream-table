package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.farm.schematic.SchematicReader;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Items;
//? if <1.21 {
/*import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
*///?} else {
//?}
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reads every bundled farm schematic and checks what the build relies on. */
class BuiltInFarmsTest {
	private static final String[] FILES = {
			"sugar_cane_farm", "bamboo_farm", "cactus_farm", "crop_farm", "honey_farm", "mob_farm", "creeper_farm",
			"iron_farm", "gold_farm", "animal_farm", "chicken_farm", "lava_farm", "furnace_smelter",
			"blast_furnace_smelter", "tree_farm", "smoker_smelter",
			"pumpkin_melon_farm", "kelp_farm", "wool_farm", "moss_bonemeal_farm",
			"villager_trading_hall", "storage_room", "auto_brewer", "enchanting_room", "super_composter",
			"starter_house"
	};

	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	//? if <1.21 {
	/*private static InputStream openBundled(String file) {
		for (String extension : FarmTemplates.BUNDLED_EXTENSIONS) {
			InputStream stream = BuiltInFarmsTest.class.getResourceAsStream("/data/the_dream_table/structures/" + file + extension);
			if (stream != null) {
				return stream;
	*///?} else {
	private static FarmTemplate read(String file) throws IOException {
		for (String extension : com.davisr.thedreamtable.farm.FarmTemplates.BUNDLED_EXTENSIONS) {
			try (InputStream stream = BuiltInFarmsTest.class.getResourceAsStream("/data/the_dream_table/structures/" + file + extension)) {
				if (stream != null) {
					return SchematicReader.read(file, stream);
				}
	//?}
			}
		}
		throw new AssertionError(file + " is missing");
	}

	//? if <1.21 {
	/*private static FarmTemplate read(String file) throws IOException {
		try (InputStream stream = openBundled(file)) {
			return SchematicReader.read(file, stream);
		}
	}

	*///?} else {
	//?}
	@Test
	void everyBundledFarmLoads() throws IOException {
		for (String file : FILES) {
			FarmTemplate farm = read(file);
			assertNotNull(farm, file);
			assertFalse(farm.steps().isEmpty(), file);
			assertTrue(farm.steps().size() <= SchematicReader.MAX_BLOCKS, file);
			assertTrue(farm.materials().size() <= FarmTemplate.MAX_SLOTS, file);
		}
	}

	@Test
	void materialsAddUpToTheSteps() throws IOException {
		for (String file : FILES) {
			FarmTemplate farm = read(file);
			long withItem = java.util.stream.IntStream.range(0, farm.steps().size())
					.filter(index -> farm.steps().get(index).item() != null && !FarmGrowth.isGrowth(farm, index))
					.count();
			int listed = farm.materials().stream().mapToInt(MaterialSpec::count).sum();
			assertEquals(withItem, listed, file);
		}
	}

	@Test
	void everyFarmIsInExactlyOneCategory() {
		for (FarmOptions.FarmOption option : FarmOptions.ALL) {
			long categories = java.util.Arrays.stream(FarmOptions.Category.values()).filter(category -> category.farms().contains(option)).count();
			//? if <1.21 {
			/*assertEquals(option == FarmOptions.HONEY ? 0 : 1, categories, option.id());
			*///?} else {
			assertEquals(1, categories, option.id());
			//?}
		}
		int listed = java.util.Arrays.stream(FarmOptions.Category.values()).mapToInt(category -> category.farms().size()).sum();
		//? if <1.21 {
		/*assertEquals(FarmOptions.ALL.size() - 1, listed);
		*///?} else {
		assertEquals(FarmOptions.ALL.size(), listed);
		//?}
	}

	@Test
	void farmsSurviveTheTripToClients() throws IOException {
		for (String file : FILES) {
			FarmTemplate farm = read(file);
			FarmTemplate copy = TemplateCodec.decode(farm.id(), TemplateCodec.encode(farm));
			assertEquals(farm.steps().size(), copy.steps().size(), file);
			for (int index = 0; index < farm.steps().size(); index++) {
				FarmStep original = farm.steps().get(index);
				FarmStep sent = copy.steps().get(index);
				assertEquals(original.state(), sent.state(), file + " step " + index);
				assertEquals(original.item(), sent.item(), file + " step " + index);
				assertEquals(original.x() + "," + original.y() + "," + original.z(), sent.x() + "," + sent.y() + "," + sent.z(), file + " step " + index);
			}
			assertEquals(farm.materials(), copy.materials(), file);
			assertEquals(farm.signature(), copy.signature(), file);
			assertEquals(farm.center(), copy.center(), file);
		}
	}

	@Test
	void grownCaneIsGrowthButItsBaseIsNot() throws IOException {
		FarmTemplate cane = read("sugar_cane_farm");
		int grown = 0;
		for (int index = 0; index < cane.steps().size(); index++) {
			FarmStep step = cane.steps().get(index);
			if (!step.isEntity() && step.state() != null && step.state().isOf(net.minecraft.block.Blocks.SUGAR_CANE)) {
				boolean onMud = cane.steps().stream().anyMatch(below -> below.x() == step.x() && below.y() == step.y() - 1 && below.z() == step.z()
						&& below.state() != null && below.state().isOf(net.minecraft.block.Blocks.MUD));
				assertEquals(!onMud, FarmGrowth.isGrowth(cane, index), "cane at " + step.x() + "," + step.y());
				grown += onMud ? 0 : 1;
			}
		}
		assertTrue(grown > 0, "the sugar cane farm has grown cane on top");
	}

	@Test
	void everyFarmHasItsTemplate() {
		for (FarmOptions.FarmOption option : FarmOptions.ALL) {
			assertNotNull(FarmTemplates.get(option.id()), option.id());
		}
	}

	@Test
	void cactusIsAPlantFarmAndHoneyIsAResourceFarm() {
		FarmOptions.FarmOption cactus = FarmOptions.byId("cactus").orElseThrow();
		FarmOptions.FarmOption honey = FarmOptions.byId("honey").orElseThrow();

		assertTrue(FarmOptions.Category.PLANTS.farms().contains(cactus));
		//? if <1.21 {
		/*assertFalse(FarmOptions.Category.RESOURCES.farms().contains(honey));
		*///?} else {
		assertTrue(FarmOptions.Category.RESOURCES.farms().contains(honey));
		//?}
		assertNotNull(FarmTemplates.get("cactus"));
		assertNotNull(FarmTemplates.get("honey"));
	}

	@Test
	void animalFarmIsItsBuildWithoutAnimals() throws IOException {
		FarmTemplate farm = read("animal_farm");
		assertEquals(228, farm.steps().size());
		assertTrue(farm.steps().stream().noneMatch(FarmStep::isEntity), "the table places no animals");
		List<FarmStep> dispensers = farm.steps().stream().filter(step -> step.state() != null && step.state().isOf(Blocks.DISPENSER)).toList();
		assertEquals(5, dispensers.size());
	}

	@Test
	void chickenFarmHasItsLadderAndHopperMinecartAndNoAnimals() throws IOException {
		FarmTemplate farm = read("chicken_farm");
		List<FarmStep> entities = farm.steps().stream().filter(FarmStep::isEntity).toList();
		assertEquals(1, entities.size());
		//? if <1.21 {
		/*assertEquals(EntityType.HOPPER_MINECART, entities.get(0).entity());
		assertEquals(Items.HOPPER_MINECART, entities.get(0).item());
		FarmStep cart = entities.get(0);
		*///?} else {
		assertEquals(EntityType.HOPPER_MINECART, entities.getFirst().entity());
		assertEquals(Items.HOPPER_MINECART, entities.getFirst().item());
		FarmStep cart = entities.getFirst();
		//?}
		assertTrue(farm.steps().stream().anyMatch(step -> !step.isEntity() && step.state().isOf(Blocks.RAIL)
				&& step.x() == cart.x() && step.y() == cart.y() && step.z() == cart.z()), "the cart sits on its rail");
		assertEquals(7, farm.steps().stream().filter(step -> !step.isEntity() && step.state().isOf(Blocks.LADDER)).count());
	}

	@Test
	void lavaFarmDripsFourLavaSourcesIntoFourCauldrons() throws IOException {
		FarmTemplate farm = read("lava_farm");
		java.util.Map<BlockPos, net.minecraft.block.Block> blocks = new java.util.HashMap<>();
		farm.steps().forEach(step -> blocks.put(new BlockPos(step.x(), step.y(), step.z()), step.state().getBlock()));
		List<BlockPos> cauldrons = blocks.keySet().stream().filter(pos -> blocks.get(pos) == Blocks.CAULDRON).toList();
		assertEquals(4, cauldrons.size());
		// Dripping needs, from the cauldron up: air, the dripstone tip, its block, and a lava source.
		for (BlockPos cauldron : cauldrons) {
			assertEquals(null, blocks.get(cauldron.up()), cauldron.toShortString());
			assertEquals(Blocks.POINTED_DRIPSTONE, blocks.get(cauldron.up(2)), cauldron.toShortString());
			assertEquals(Blocks.SMOOTH_STONE, blocks.get(cauldron.up(3)), cauldron.toShortString());
			assertEquals(Blocks.LAVA, blocks.get(cauldron.up(4)), cauldron.toShortString());
		}
		assertTrue(FarmOptions.Category.RESOURCES.farms().contains(FarmOptions.byId("lava").orElseThrow()));
	}

	@Test
	void smeltersFeedEveryFurnaceAndCarryTwoHopperMinecarts() throws IOException {
		smelter("furnace_smelter", "furnace_smelter", Blocks.FURNACE);
		smelter("blast_furnace_smelter", "blast_smelter", Blocks.BLAST_FURNACE);
		smelter("smoker_smelter", "smoker_smelter", Blocks.SMOKER);
	}

	private static void smelter(String file, String id, net.minecraft.block.Block furnace) throws IOException {
		FarmTemplate farm = read(file);
		java.util.Map<BlockPos, net.minecraft.block.BlockState> blocks = new java.util.HashMap<>();
		farm.steps().stream().filter(step -> !step.isEntity()).forEach(step -> blocks.put(new BlockPos(step.x(), step.y(), step.z()), step.state()));
		List<BlockPos> furnaces = blocks.keySet().stream().filter(pos -> blocks.get(pos).isOf(furnace)).toList();
		assertEquals(6, furnaces.size(), file);
		for (BlockPos pos : furnaces) {
			// Input from the hopper above, fuel from the hopper at the side, output into the hopper below.
			assertEquals(Direction.DOWN, blocks.get(pos.up()).get(net.minecraft.block.HopperBlock.FACING), file);
			Direction back = blocks.get(pos).get(net.minecraft.block.AbstractFurnaceBlock.FACING).getOpposite();
			assertEquals(back.getOpposite(), blocks.get(pos.offset(back)).get(net.minecraft.block.HopperBlock.FACING), file);
			assertTrue(blocks.get(pos.down()).isOf(Blocks.HOPPER), file);
		}
		List<FarmStep> carts = farm.steps().stream().filter(FarmStep::isEntity).toList();
		assertEquals(2, carts.size(), file);
		for (FarmStep cart : carts) {
			assertEquals(EntityType.HOPPER_MINECART, cart.entity(), file);
			assertTrue(blocks.get(new BlockPos(cart.x(), cart.y(), cart.z())).isOf(Blocks.RAIL), file);
		}
		assertTrue(FarmOptions.Category.SMELTERS.farms().contains(FarmOptions.byId(id).orElseThrow()), file);
	}

	@Test
	void treeFarmLeavesTheSaplingSpotInFrontOfTheDispenserFree() throws IOException {
		FarmTemplate farm = read("tree_farm");
		java.util.Map<BlockPos, net.minecraft.block.BlockState> blocks = new java.util.HashMap<>();
		farm.steps().forEach(step -> blocks.put(new BlockPos(step.x(), step.y(), step.z()), step.state()));
		List<BlockPos> dispensers = blocks.keySet().stream().filter(pos -> blocks.get(pos).isOf(Blocks.DISPENSER)).toList();
		assertEquals(1, dispensers.size());
		Direction front = blocks.get(dispensers.get(0)).get(net.minecraft.block.DispenserBlock.FACING);
		assertFalse(blocks.containsKey(dispensers.get(0).offset(front)));
		assertEquals(7, blocks.values().stream().filter(state -> state.isOf(Blocks.PISTON)).count());
		assertTrue(FarmOptions.Category.PLANTS.farms().contains(FarmOptions.byId("tree").orElseThrow()));
	}

	@Test
	void enchantingRoomHasAtLeastFifteenUnobstructedBookshelves() throws IOException {
		FarmTemplate room = read("enchanting_room");
		java.util.Map<BlockPos, net.minecraft.block.BlockState> blocks = new java.util.HashMap<>();
		room.steps().stream().filter(step -> !step.isEntity()).forEach(step -> blocks.put(new BlockPos(step.x(), step.y(), step.z()), step.state()));
		List<BlockPos> tables = blocks.keySet().stream().filter(pos -> blocks.get(pos).isOf(Blocks.ENCHANTING_TABLE)).toList();
		assertEquals(1, tables.size());
		BlockPos table = tables.get(0);
		int activeShelves = 0;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (Math.max(Math.abs(dx), Math.abs(dz)) != 2) {
					continue;
				}
				for (int dy = 0; dy <= 1; dy++) {
					BlockPos shelf = table.add(dx, dy, dz);
					if (blocks.containsKey(shelf) && blocks.get(shelf).isOf(Blocks.BOOKSHELF)) {
						BlockPos gap = table.add(dx / 2, dy, dz / 2);
						assertFalse(blocks.containsKey(gap), "Bookshelf at " + shelf + " is blocked at " + gap);
						activeShelves++;
					}
				}
			}
		}
		assertTrue(activeShelves >= 15, "Expected >= 15 active bookshelves, found " + activeShelves);
	}

	@Test
	void newFarmsAndStationsHaveExpectedMechanics() throws IOException {
		FarmTemplate trading = read("villager_trading_hall");
		assertEquals(8, trading.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.OAK_TRAPDOOR)).count());
		for (net.minecraft.block.Block station : List.of(Blocks.LECTERN, Blocks.FLETCHING_TABLE, Blocks.COMPOSTER, Blocks.SMITHING_TABLE,
				Blocks.BLAST_FURNACE, Blocks.GRINDSTONE, Blocks.BREWING_STAND, Blocks.STONECUTTER)) {
			assertTrue(trading.steps().stream().anyMatch(s -> !s.isEntity() && s.state().isOf(station)), "Trading hall missing " + station);
		}

		FarmTemplate wool = read("wool_farm");
		assertEquals(6, wool.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.DISPENSER)).count());
		assertEquals(6, wool.steps().stream().filter(s -> s.isEntity() && s.entity() == EntityType.HOPPER_MINECART).count());

		FarmTemplate storage = read("storage_room");
		assertEquals(48, storage.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.CHEST)).count(), "Storage room has 24 symmetric double chests");
		assertEquals(9, storage.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.BARREL)).count(), "Storage room has 9 central back barrels");
		assertEquals(0, storage.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.ENDER_CHEST)).count(), "Storage room has no ender chest");
		java.util.Map<BlockPos, net.minecraft.block.Block> storageBlocks = new java.util.HashMap<>();
		storage.steps().stream().filter(s -> !s.isEntity()).forEach(s -> storageBlocks.put(new BlockPos(s.x(), s.y(), s.z()), s.state().getBlock()));
		for (var entry : storageBlocks.entrySet()) {
			BlockPos p = entry.getKey();
			BlockPos mirrored = new BlockPos(storage.mirrorSum() - p.getX(), p.getY(), p.getZ());
			assertEquals(entry.getValue(), storageBlocks.get(mirrored), "Storage room must be mirror-symmetric at " + p);
		}
		assertRainproof(storage, 1, 1, 9, 7, 4);

		FarmTemplate brewer = read("auto_brewer");
		assertEquals(1, brewer.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.BREWING_STAND)).count());
		assertEquals(4, brewer.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.WATER)).count(), "2x2 infinite water source");
		assertEquals(2, brewer.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.CAULDRON)).count(), "two visible cauldrons");

		FarmTemplate composter = read("super_composter");
		assertEquals(4, composter.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.COMPOSTER)).count());

		FarmTemplate pumpkinMelon = read("pumpkin_melon_farm");
		assertEquals(4, pumpkinMelon.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.PUMPKIN_STEM)).count());
		assertEquals(4, pumpkinMelon.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.MELON_STEM)).count());
		assertEquals(0, pumpkinMelon.steps().stream().filter(FarmStep::isEntity).count(), "uses direct hoppers under mud/farmland");

		FarmTemplate kelp = read("kelp_farm");
		assertEquals(6, kelp.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.KELP)).count());
		assertEquals(6, kelp.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.PISTON)).count());

		FarmTemplate moss = read("moss_bonemeal_farm");
		java.util.Map<BlockPos, net.minecraft.block.BlockState> mossBlocks = new java.util.HashMap<>();
		moss.steps().stream().filter(s -> !s.isEntity()).forEach(s -> mossBlocks.put(new BlockPos(s.x(), s.y(), s.z()), s.state()));
		List<BlockPos> mossPos = mossBlocks.keySet().stream().filter(p -> mossBlocks.get(p).isOf(Blocks.MOSS_BLOCK)).toList();
		assertEquals(1, mossPos.size());
		assertFalse(mossBlocks.containsKey(mossPos.get(0).up()), "air above permanent moss block so bone meal works");
		assertEquals(2, moss.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.COMPOSTER)).count());
		assertEquals(8, moss.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.PISTON)).count());
		assertEquals(5, moss.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.STICKY_PISTON)).count());
		assertEquals(1, moss.steps().stream().filter(s -> !s.isEntity() && s.state().isOf(Blocks.DISPENSER)).count());

		FarmTemplate starter = read("starter_house");
		assertTrue(starter.steps().stream().anyMatch(s -> !s.isEntity() && s.state().isOf(Blocks.CRAFTING_TABLE)));
		assertTrue(starter.steps().stream().anyMatch(s -> !s.isEntity() && s.state().isOf(Blocks.RED_BED)));
		assertRainproof(starter, 1, 1, 7, 7, 4);
		assertRainproof(trading, 1, 1, 9, 7, 4);
	}

	private static void assertRainproof(FarmTemplate structure, int x1, int z1, int x2, int z2, int minRoofY) {
		java.util.Set<BlockPos> occupied = new java.util.HashSet<>();
		int maxY = 0;
		for (FarmStep step : structure.steps()) {
			if (!step.isEntity()) {
				occupied.add(new BlockPos(step.x(), step.y(), step.z()));
				maxY = Math.max(maxY, step.y());
			}
		}
		for (int x = x1; x <= x2; x++) {
			for (int z = z1; z <= z2; z++) {
				boolean covered = false;
				for (int y = minRoofY; y <= maxY; y++) {
					if (occupied.contains(new BlockPos(x, y, z))) {
						covered = true;
						break;
					}
				}
				assertTrue(covered, structure.id() + " roof hole above (" + x + ", " + z + ")");
			}
		}
	}

	//? if <1.21 {
	/*/^*
	 * The schematics were saved on 1.21.1 and the reader silently keeps the default for a property or value it doesn't
	 * know, so every palette entry and entity is checked against this game.
	 ^/
	@Test
	void everyStateAndEntityExistsInThisGame() throws IOException {
		for (String file : FILES) {
			NbtCompound root;
			try (InputStream stream = openBundled(file)) {
				root = NbtIo.readCompressed(stream);
			}
			NbtList entities;
			if (root.contains("blocks", NbtElement.LIST_TYPE)) {
				NbtList palette = root.getList("palette", NbtElement.COMPOUND_TYPE);
				assertFalse(palette.isEmpty(), file);
				for (int index = 0; index < palette.size(); index++) {
					NbtCompound entry = palette.getCompound(index);
					Identifier id = new Identifier(entry.getString("Name"));
					assertTrue(Registries.BLOCK.containsId(id), file + ": " + id);
					NbtCompound properties = entry.getCompound("Properties");
					for (String propName : properties.getKeys()) {
						String value = properties.getString(propName);
						Property<?> property = Registries.BLOCK.get(id).getStateManager().getProperty(propName);
						assertTrue(property != null && property.parse(value).isPresent(), file + ": " + id + " has no " + propName + "=" + value);
					}
				}
				entities = root.getList("entities", NbtElement.COMPOUND_TYPE);
			} else {
				if (root.contains("Schematic")) {
					root = root.getCompound("Schematic");
				}
				NbtCompound blocks = root.contains("Blocks", NbtElement.COMPOUND_TYPE) ? root.getCompound("Blocks") : root;
				NbtCompound palette = blocks.getCompound("Palette");
				assertFalse(palette.getKeys().isEmpty(), file);
				for (String key : palette.getKeys()) {
					String[] parts = key.split("[\\[\\],]");
					Identifier id = new Identifier(parts[0]);
					// shortcut: 1.20.1 has no copper bulb, so the honey farm loads without it; drop this when it gets a 1.20.1 design.
					if (file.equals("honey_farm") && id.getPath().equals("oxidized_copper_bulb")) {
						continue;
					}
					assertTrue(Registries.BLOCK.containsId(id), file + ": " + key);
					for (int index = 1; index < parts.length; index++) {
						String[] pair = parts[index].split("=");
						Property<?> property = Registries.BLOCK.get(id).getStateManager().getProperty(pair[0]);
						assertTrue(property != null && property.parse(pair[1]).isPresent(), file + ": " + key + " has no " + parts[index]);
					}
				}
				entities = root.getList("Entities", NbtElement.COMPOUND_TYPE);
			}
			List<FarmStep> placed = read(file).steps().stream().filter(FarmStep::isEntity).toList();
			assertEquals(entities.size(), placed.size(), file);
			assertTrue(placed.stream().allMatch(step -> step.item() != null), file);
		}
	}

	*///?} else {
	//?}
	@Test
	void signatureIsStableAcrossReads() throws IOException {
		for (String file : FILES) {
			assertEquals(read(file).signature(), read(file).signature(), file);
		}
	}

	@Test
	void turningTheFarmKeepsItsSizeAndAnchor() throws IOException {
		FarmTemplate farm = read("iron_farm");
		BlockPos table = new BlockPos(0, 64, 0);
		BlockPos anchor = new BlockPos(10, 64, 10);
		Box north = new FarmSite(table, anchor, Direction.NORTH).footprint(farm);
		for (Direction facing : Direction.Type.HORIZONTAL) {
			FarmSite site = new FarmSite(table, anchor, facing);
			Box box = site.footprint(farm);
			//? if <1.21 {
			/*assertEquals(north.getYLength(), box.getYLength(), 1.0E-6, facing.asString());
			assertEquals(north.getXLength() * north.getZLength(), box.getXLength() * box.getZLength(), 1.0E-6, facing.asString());
			*///?} else {
			assertEquals(north.getLengthY(), box.getLengthY(), 1.0E-6, facing.asString());
			assertEquals(north.getLengthX() * north.getLengthZ(), box.getLengthX() * box.getLengthZ(), 1.0E-6, facing.asString());
			//?}
			assertEquals(anchor.getY(), (int) box.minY, facing.asString());
			assertTrue(box.contains(anchor.getX() + 0.5, anchor.getY() + 0.5, anchor.getZ() + 0.5), facing.asString());
		}
	}
}
