package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.farm.capture.CaptureName;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Named material swap presets saved on the client in {@code config/the_dream_table-presets.properties}, so a player's
 * favorite palettes follow them across worlds and servers.
 */
public final class SwapPresets {
	static final String FILE = "the_dream_table-presets.properties";
	public static final int MAX_PRESETS = 12;

	public record Preset(String name, Map<String, String> swaps) {
		public Map<Item, Item> resolve() {
			Map<Item, Item> resolved = new LinkedHashMap<>();
			for (Map.Entry<String, String> entry : swaps.entrySet()) {
				Identifier from = Identifier.tryParse(entry.getKey());
				Identifier to = Identifier.tryParse(entry.getValue());
				if (from == null || to == null || !Registries.ITEM.containsId(from) || !Registries.ITEM.containsId(to)) {
					continue;
				}
				Item fromItem = Registries.ITEM.get(from);
				Item toItem = Registries.ITEM.get(to);
				if (fromItem != Items.AIR && toItem != Items.AIR) {
					resolved.put(fromItem, toItem);
				}
			}
			return resolved;
		}
	}

	private static final Map<String, Map<String, String>> PRESETS = new LinkedHashMap<>();

	private SwapPresets() {
	}

	public static synchronized List<Preset> list() {
		List<Preset> out = new ArrayList<>();
		for (Map.Entry<String, Map<String, String>> entry : PRESETS.entrySet()) {
			out.add(new Preset(entry.getKey(), Map.copyOf(entry.getValue())));
		}
		return out;
	}

	/** Saves or replaces a named preset from active item swaps; returns false when the name or swaps are unusable or full. */
	public static synchronized boolean save(String rawName, Map<Item, Item> swaps) {
		return save(path(), rawName, swaps);
	}

	static synchronized boolean save(Path file, String rawName, Map<Item, Item> swaps) {
		String name = CaptureName.sanitize(rawName);
		if (name == null || swaps == null || swaps.isEmpty()) {
			return false;
		}
		if (!PRESETS.containsKey(name) && PRESETS.size() >= MAX_PRESETS) {
			return false;
		}
		Map<String, String> pairs = new LinkedHashMap<>();
		for (Map.Entry<Item, Item> entry : swaps.entrySet()) {
			if (entry.getKey() != null && entry.getValue() != null && entry.getKey() != entry.getValue()) {
				pairs.put(Registries.ITEM.getId(entry.getKey()).toString(), Registries.ITEM.getId(entry.getValue()).toString());
			}
		}
		if (pairs.isEmpty()) {
			return false;
		}
		PRESETS.put(name, pairs);
		write(file);
		return true;
	}

	public static synchronized boolean delete(String name) {
		return delete(path(), name);
	}

	static synchronized boolean delete(Path file, String name) {
		if (name == null || PRESETS.remove(name) == null) {
			return false;
		}
		write(file);
		return true;
	}

	public static synchronized void load() {
		load(path());
	}

	static synchronized void load(Path file) {
		PRESETS.clear();
		if (!Files.isRegularFile(file)) {
			return;
		}
		Properties properties = new Properties();
		try (Reader reader = Files.newBufferedReader(file)) {
			properties.load(reader);
			List<String> names = new ArrayList<>(properties.stringPropertyNames());
			names.sort(String::compareTo);
			for (String rawName : names) {
				if (PRESETS.size() >= MAX_PRESETS) {
					break;
				}
				String name = CaptureName.sanitize(rawName);
				if (name == null) {
					continue;
				}
				Map<String, String> pairs = decode(properties.getProperty(rawName, ""));
				if (!pairs.isEmpty()) {
					PRESETS.put(name, pairs);
				}
			}
		} catch (IOException | IllegalArgumentException exception) {
			TheDreamTableMod.LOGGER.warn("Could not read {}", file, exception);
		}
	}

	private static void write(Path file) {
		Properties properties = new Properties();
		for (Map.Entry<String, Map<String, String>> entry : PRESETS.entrySet()) {
			properties.setProperty(entry.getKey(), encode(entry.getValue()));
		}
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file)) {
				properties.store(writer, "The Dream Table saved material swap presets");
			}
		} catch (IOException exception) {
			TheDreamTableMod.LOGGER.warn("Could not write {}", file, exception);
		}
	}

	static String encode(Map<String, String> pairs) {
		StringBuilder out = new StringBuilder();
		for (Map.Entry<String, String> entry : pairs.entrySet()) {
			if (!out.isEmpty()) {
				out.append(';');
			}
			out.append(entry.getKey()).append('=').append(entry.getValue());
		}
		return out.toString();
	}

	static Map<String, String> decode(String raw) {
		Map<String, String> out = new LinkedHashMap<>();
		if (raw == null || raw.isBlank()) {
			return out;
		}
		for (String part : raw.split(";")) {
			int eq = part.indexOf('=');
			if (eq <= 0 || eq >= part.length() - 1) {
				continue;
			}
			String from = part.substring(0, eq).trim();
			String to = part.substring(eq + 1).trim();
			if (!from.isEmpty() && !to.isEmpty()) {
				out.put(from, to);
			}
		}
		return out;
	}

	private static Path path() {
		return Platform.paths().configDir().resolve(FILE);
	}
}
