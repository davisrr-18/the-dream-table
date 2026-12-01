package com.davisr.thedreamtable.screen.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rounded corners' curve, and the font files the menu names. */
class RoundedTest {
	@Test
	void aCornerCurvesFromTheFlatEdgeToTheStraightSide() {
		float previous = Float.MAX_VALUE;
		for (int row = 0; row < 24; row++) {
			float inset = Rounded.inset(24, row);
			assertTrue(inset >= 0 && inset < 24 && inset < previous, "row " + row);
			previous = inset;
		}
		assertTrue(Rounded.inset(24, 0) > 18);
		assertTrue(Rounded.inset(24, 23) < 0.1F);
		assertEquals(0x80FFFFFF, Rounded.faded(0xFFFFFFFF, 0.5F));
		assertEquals(0x00123456, Rounded.faded(0x30123456, -1));
	}

	@Test
	void everyFontNamesAShippedFileAndFallsBackToTheGames() throws IOException {
		List<String> names = new ArrayList<>(List.of("inter", "inter_bold"));
		for (Canvas.Face face : Canvas.Face.values()) {
			names.add(face.font().getPath());
		}
		for (String name : names) {
			try (var stream = RoundedTest.class.getResourceAsStream("/assets/the_dream_table/font/" + name + ".json")) {
				assertNotNull(stream, name);
				var providers = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("providers");
				for (JsonElement provider : providers) {
					var object = provider.getAsJsonObject();
					if (object.get("type").getAsString().equals("ttf")) {
						String file = object.get("file").getAsString().replace("the_dream_table:", "");
						assertNotNull(RoundedTest.class.getResource("/assets/the_dream_table/font/" + file), file);
					}
				}
				assertEquals("minecraft:default", providers.get(providers.size() - 1).getAsJsonObject().get("id").getAsString());
			}
		}
		assertNotNull(RoundedTest.class.getResource("/assets/the_dream_table/font/inter_license.txt"));
	}
}
