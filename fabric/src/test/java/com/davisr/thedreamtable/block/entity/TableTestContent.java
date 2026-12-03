package com.davisr.thedreamtable.block.entity;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.platform.Content;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.registry.ModBlocks;
//? if <1.21.11 {
//?} else {
/*import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
*///?}
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemGroup;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.function.Supplier;

/**
 * The platform's content seam for tests that need a real {@link DreamTableBlockEntity}: its type is made the way the Fabric adapter makes
 * it. The table has no world, so nothing it does reaches the game.
 */
final class TableTestContent implements Content {
	private TableTestContent() {
	}

	/** A table at a fixed spot. Call from {@code @BeforeAll}: the registries and the seam must exist before the block entity type is made. */
	static DreamTableBlockEntity table() {
		GameSetup.bootstrap();
		Platform.install(null, null, null, null, null, null, new TableTestContent());
		return new DreamTableBlockEntity(new BlockPos(100, 64, 100), ModBlocks.DREAM_TABLE.get().getDefaultState());
	}

	@Override
	public <R, T extends R> Supplier<T> register(RegistryKey<? extends Registry<R>> registry, Identifier id, Supplier<T> factory) {
		return new Supplier<T>() {
			private T value;

			@Override
			public T get() {
				if (value == null) {
					value = factory.get();
				}
				return value;
			}
		};
	}

	@Override
	public void addToCreativeTab(RegistryKey<ItemGroup> tab, Supplier<? extends ItemConvertible> item) {
	}

	@Override
	public <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityFactory<T> factory, Block... blocks) {
		//? if <1.21.11 {
		return BlockEntityType.Builder.create(factory::create, blocks).build(null);
		//?} else {
		/*return FabricBlockEntityTypeBuilder.<T>create(factory::create, blocks).build();
		*///?}
	}
}
