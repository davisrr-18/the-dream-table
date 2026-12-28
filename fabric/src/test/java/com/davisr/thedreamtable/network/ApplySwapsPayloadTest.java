package com.davisr.thedreamtable.network;

import com.davisr.thedreamtable.GameSetup;
import io.netty.buffer.Unpooled;
//? if <1.21 {
/*import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
//?}
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApplySwapsPayloadTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void applySwapsRoundTripsThroughCodec() {
		ApplySwapsPayload sent = new ApplySwapsPayload(new BlockPos(12, 64, -8),
				Map.of("minecraft:oak_planks", "minecraft:spruce_planks"), true);
		RegistryByteBuf buf = new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
		ApplySwapsPayload.CODEC.encode(buf, sent);
		ApplySwapsPayload received = ApplySwapsPayload.CODEC.decode(buf);
		assertEquals(sent, received);
	}

	@Test
	void manageSchematicRoundTripsThroughCodec() {
		ManageSchematicPayload sent = new ManageSchematicPayload("nbt:houses_cottage", ManageSchematicPayload.Action.RENAME, "cozy_cabin");
		RegistryByteBuf buf = new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
		ManageSchematicPayload.CODEC.encode(buf, sent);
		ManageSchematicPayload received = ManageSchematicPayload.CODEC.decode(buf);
		assertEquals(sent, received);
	}
}
