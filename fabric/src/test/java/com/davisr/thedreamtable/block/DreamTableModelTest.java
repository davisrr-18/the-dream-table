package com.davisr.thedreamtable.block;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The game only logs a broken model or texture, so the table's models are checked here. */
class DreamTableModelTest {
	private static final String ASSETS = "/assets/the_dream_table/";
	private static final Set<Float> ANGLES = Set.of(-45.0F, -22.5F, 0.0F, 22.5F, 45.0F);

	private static InputStream open(String path) {
		InputStream stream = DreamTableModelTest.class.getResourceAsStream(ASSETS + path);
		assertNotNull(stream, path + " is missing");
		return stream;
	}

	@Test
	void modelsUseOwnTexturesWithinTheFormatLimits() throws IOException {
		checkModel("models/block/dream_table.json");
		checkModel("models/item/dream_table.json");
	}

	private static void checkModel(String path) throws IOException {
		JsonObject model;
		try (InputStream stream = open(path)) {
			model = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
		}
		JsonObject textures = model.getAsJsonObject("textures");
		for (String key : textures.keySet()) {
			String value = textures.get(key).getAsString();
			if (value.startsWith("#")) {
				assertTrue(textures.has(value.substring(1)), value);
				continue;
			}
			assertTrue(value.startsWith("the_dream_table:"), "not an own texture: " + value);
			checkTexture("textures/" + value.substring("the_dream_table:".length()) + ".png");
		}
		// Fabric takes the layer from code; NeoForge and Forge take it from the model.
		assertEquals("minecraft:cutout", model.get("render_type").getAsString());
		for (JsonElement entry : model.getAsJsonArray("elements")) {
			JsonObject element = entry.getAsJsonObject();
			for (String corner : new String[] {"from", "to"}) {
				for (JsonElement number : element.getAsJsonArray(corner)) {
					assertTrue(number.getAsFloat() >= -16 && number.getAsFloat() <= 32, element.toString());
				}
			}
			if (element.has("rotation")) {
				assertTrue(ANGLES.contains(element.getAsJsonObject("rotation").get("angle").getAsFloat()), element.toString());
			}
			for (var face : element.getAsJsonObject("faces").entrySet()) {
				assertTrue(textures.has(face.getValue().getAsJsonObject().get("texture").getAsString().substring(1)), element.toString());
			}
		}
	}

	/** A taller texture is a strip of square frames, and the game reads it as animated only with its mcmeta file. */
	private static void checkTexture(String path) throws IOException {
		try (InputStream stream = open(path)) {
			BufferedImage image = ImageIO.read(stream);
			assertEquals(0, image.getHeight() % image.getWidth(), path);
			if (image.getHeight() > image.getWidth()) {
				open(path + ".mcmeta").close();
			}
		}
	}
}
