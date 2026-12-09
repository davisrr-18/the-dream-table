package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.ui.Theme;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** This player's own preferences, in {@code config/the_dream_table-client.properties}. They follow the player to every world and server. */
public final class ClientSettings {
	static final String FILE = "the_dream_table-client.properties";
	private static final String SHOW_OTHER_FARMS = "show_other_farms";
	private static final String SHOW_TRACKED_FARM = "show_tracked_farm";
	private static final String DELIVER_NEARBY = "deliver_from_nearby";
	private static final String HOLOGRAM_LEVEL = "hologram_level";
	static final String FEEDBACK = "feedback_enabled";
	static final String DARK_THEME = "dark_theme";

	private static boolean showOtherFarms;
	private static boolean showTrackedFarm = true;
	private static boolean deliverFromNearby = true;
	private static boolean feedbackEnabled = true;
	private static boolean darkTheme;
	private static int hologramLevel;

	private ClientSettings() {
	}

	public static boolean showOtherFarms() {
		return showOtherFarms;
	}

	public static void setShowOtherFarms(boolean shown) {
		showOtherFarms = shown;
		save();
	}

	public static boolean showTrackedFarm() {
		return showTrackedFarm;
	}

	public static void setShowTrackedFarm(boolean shown) {
		showTrackedFarm = shown;
		save();
	}

	/** Whether this player wants the "Deliver from Nearby" button; the server's own setting still decides if it works. */
	public static boolean deliverFromNearby() {
		return deliverFromNearby;
	}

	public static void setDeliverFromNearby(boolean enabled) {
		deliverFromNearby = enabled;
		save();
	}

	/** How much of the hologram shows: 0 the whole farm, 1 the outline only, 2 only the aimed block. The Hologram key steps through the same value. */
	public static int hologramLevel() {
		return hologramLevel;
	}

	public static void setHologramLevel(int level) {
		hologramLevel = Math.floorMod(level, 3);
		save();
	}

	/** Whether the Settings page shows the feedback form; off, it shows only what is sent and nothing can be sent. */
	public static boolean feedbackEnabled() {
		return feedbackEnabled;
	}

	public static void setFeedbackEnabled(boolean enabled) {
		feedbackEnabled = enabled;
		save();
	}

	/** Whether the table menu uses the dark slate palette instead of the default light palette. */
	public static boolean darkTheme() {
		return darkTheme;
	}

	public static void setDarkTheme(boolean dark) {
		darkTheme = dark;
		Theme.apply(dark);
		save();
	}

	static boolean readFeedbackEnabled(Properties properties) {
		return Boolean.parseBoolean(properties.getProperty(FEEDBACK, "true"));
	}

	static boolean readDarkTheme(Properties properties) {
		return Boolean.parseBoolean(properties.getProperty(DARK_THEME, "false"));
	}

	public static void load() {
		load(path());
	}

	static void load(Path path) {
		if (!Files.isRegularFile(path)) {
			Theme.apply(darkTheme);
			return;
		}
		Properties properties = new Properties();
		try (Reader reader = Files.newBufferedReader(path)) {
			properties.load(reader);
			showOtherFarms = Boolean.parseBoolean(properties.getProperty(SHOW_OTHER_FARMS, "false"));
			showTrackedFarm = Boolean.parseBoolean(properties.getProperty(SHOW_TRACKED_FARM, "true"));
			deliverFromNearby = Boolean.parseBoolean(properties.getProperty(DELIVER_NEARBY, "true"));
			feedbackEnabled = readFeedbackEnabled(properties);
			darkTheme = readDarkTheme(properties);
			hologramLevel = Math.floorMod(parseLevel(properties.getProperty(HOLOGRAM_LEVEL)), 3);
		} catch (IOException exception) {
			TheDreamTableMod.LOGGER.warn("Could not read {}", path, exception);
		}
		Theme.apply(darkTheme);
	}

	private static int parseLevel(String value) {
		try {
			return value == null ? 0 : Integer.parseInt(value.trim());
		} catch (NumberFormatException exception) {
			return 0;
		}
	}

	private static void save() {
		save(path());
	}

	static void save(Path path) {
		Properties properties = new Properties();
		properties.setProperty(SHOW_OTHER_FARMS, Boolean.toString(showOtherFarms));
		properties.setProperty(SHOW_TRACKED_FARM, Boolean.toString(showTrackedFarm));
		properties.setProperty(DELIVER_NEARBY, Boolean.toString(deliverFromNearby));
		properties.setProperty(FEEDBACK, Boolean.toString(feedbackEnabled));
		properties.setProperty(DARK_THEME, Boolean.toString(darkTheme));
		properties.setProperty(HOLOGRAM_LEVEL, Integer.toString(hologramLevel));
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				properties.store(writer, "The Dream Table client settings");
			}
		} catch (IOException exception) {
			TheDreamTableMod.LOGGER.warn("Could not write {}", path, exception);
		}
	}

	private static Path path() {
		return Platform.paths().configDir().resolve(FILE);
	}
}
