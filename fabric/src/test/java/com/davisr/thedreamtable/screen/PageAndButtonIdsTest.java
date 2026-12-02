package com.davisr.thedreamtable.screen;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Two pages or two fixed buttons sharing an id would make a click open the wrong thing, so every id is told apart. */
class PageAndButtonIdsTest {
	private static Map<Integer, String> ids(String prefix) throws IllegalAccessException {
		Map<Integer, String> seen = new HashMap<>();
		for (Field field : DreamTableScreenHandler.class.getFields()) {
			if (field.getName().startsWith(prefix) && field.getType() == int.class && Modifier.isStatic(field.getModifiers())) {
				String other = seen.put(field.getInt(null), field.getName());
				assertEquals(null, other, field.getName() + " shares its id with " + other);
			}
		}
		return seen;
	}

	@Test
	void everyPageHasItsOwnId() throws IllegalAccessException {
		assertTrue(ids("PAGE_").size() > 10);
	}

	@Test
	void everyFixedButtonHasItsOwnId() throws IllegalAccessException {
		assertTrue(ids("BUTTON_").size() > 40);
	}
}
