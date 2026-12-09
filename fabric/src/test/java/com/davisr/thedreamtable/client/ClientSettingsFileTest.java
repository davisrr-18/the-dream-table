package com.davisr.thedreamtable.client;

import com.davisr.thedreamtable.screen.ui.Theme;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Players' own preferences file follows them between worlds, so its name must not change. */
class ClientSettingsFileTest {
	@AfterEach
	void resetDarkTheme(@TempDir Path dir) throws IOException {
		Path empty = dir.resolve("empty.properties");
		Files.writeString(empty, "");
		ClientSettings.load(empty);
		Theme.apply(false);
	}

	@Test
	void clientSettingsFileNameIsFrozen() {
		assertEquals("the_dream_table-client.properties", ClientSettings.FILE);
	}

	@Test
	void feedbackSwitchKeyIsFrozen() {
		assertEquals("feedback_enabled", ClientSettings.FEEDBACK);
	}

	@Test
	void feedbackIsOnUntilTheFileTurnsItOff() {
		assertTrue(ClientSettings.readFeedbackEnabled(new Properties()));
		Properties off = new Properties();
		off.setProperty(ClientSettings.FEEDBACK, "false");
		assertFalse(ClientSettings.readFeedbackEnabled(off));
	}

	@Test
	void darkThemeKeyIsFrozenAndDefaultsToFalse() {
		assertEquals("dark_theme", ClientSettings.DARK_THEME);
		assertFalse(ClientSettings.readDarkTheme(new Properties()));
		Properties on = new Properties();
		on.setProperty(ClientSettings.DARK_THEME, "true");
		assertTrue(ClientSettings.readDarkTheme(on));
	}

	@Test
	void darkThemeIsSavedAndReadBack(@TempDir Path dir) throws IOException {
		Path seed = dir.resolve("seed.properties");
		Properties properties = new Properties();
		properties.setProperty(ClientSettings.DARK_THEME, "true");
		try (Writer writer = Files.newBufferedWriter(seed)) {
			properties.store(writer, null);
		}
		ClientSettings.load(seed);
		assertTrue(ClientSettings.darkTheme());
		assertTrue(Theme.isDark());

		Path saved = dir.resolve(ClientSettings.FILE);
		ClientSettings.save(saved);

		Path missingKey = dir.resolve("missing_key.properties");
		Files.writeString(missingKey, "");
		ClientSettings.load(missingKey);
		assertFalse(ClientSettings.darkTheme());
		assertFalse(Theme.isDark());

		ClientSettings.load(saved);
		assertTrue(ClientSettings.darkTheme());
		assertTrue(Theme.isDark());
	}
}
