package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.GameSetup;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FarmStorageTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void emptySlotCapsAt64WhileKeepingSmallerLimits() {
		SimpleInventory large = new SimpleInventory(1) {
			@Override
			public int getMaxCountPerStack() {
				return 99;
			}
		};
		assertEquals(64, FarmStorage.slotRoom(large, ItemStack.EMPTY));
		assertEquals(16, FarmStorage.slotRoom(large, new ItemStack(Items.ENDER_PEARL, 4)));

		SimpleInventory small = new SimpleInventory(1) {
			@Override
			public int getMaxCountPerStack() {
				return 16;
			}
		};
		assertEquals(16, FarmStorage.slotRoom(small, ItemStack.EMPTY));
	}
}
