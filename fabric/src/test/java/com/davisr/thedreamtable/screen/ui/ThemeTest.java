package com.davisr.thedreamtable.screen.ui;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.screen.page.AlertText;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeTest {
	@AfterEach
	void resetTheme() {
		Theme.apply(false);
	}

	@Test
	void bothPalettesDefineEveryEntryAsOpaqueColor() throws Exception {
		for (Theme.Palette palette : new Theme.Palette[]{Theme.LIGHT, Theme.DARK}) {
			for (RecordComponent component : Theme.Palette.class.getRecordComponents()) {
				int color = (int) component.getAccessor().invoke(palette);
				assertEquals(0xFF000000, color & 0xFF000000, component.getName() + " must be opaque ARGB");
			}
		}
	}

	@Test
	void lightPaletteMatchesPreviousConstantsExactly() {
		Theme.apply(false);
		assertFalse(Theme.isDark());
		assertEquals(0xFF2B6DA7, Theme.HEADER_COLOR);
		assertEquals(0xFFF4ECDF, Theme.PANEL);
		assertEquals(0xFFFFFAF0, Theme.PANEL_HIGHLIGHT);
		assertEquals(0xFFE6DCC9, Theme.PANEL_RIGHT_SHADE);
		assertEquals(0xFFC8BBA3, Theme.PANEL_RIGHT_EDGE);
		assertEquals(0xFFC9BDA8, Theme.PANEL_BOTTOM_SHADE);
		assertEquals(0xFF948877, Theme.PANEL_BOTTOM_EDGE);
		assertEquals(0xFFE3D8C6, Theme.PANEL_INNER_BORDER);
		assertEquals(0xFFF5EFE4, Theme.CARD_FILL);
		assertEquals(0xFFFBF8F1, Theme.CARD_FILL_HOVER);
		assertEquals(0xFFEEE7DA, Theme.CARD_FILL_SELECTED);
		assertEquals(0xFFDDD3C0, Theme.CARD_SHADE);
		assertEquals(0xFFFFFFFF, Theme.CARD_HIGHLIGHT);
		assertEquals(0xFFF3EEE4, Theme.SLOT_FILL);
		assertEquals(0xFFFFFFFF, Theme.SLIDER_KNOB_LIGHT);
		assertEquals(0xFF7C8794, Theme.DISABLED_OUTER);
		assertEquals(0xFFA9B3BE, Theme.DISABLED_MIDDLE);
		assertEquals(0xFFE4DDCF, Theme.DISABLED_FILL);
		assertEquals(0xFFD3CBBB, Theme.DISABLED_SHADE);
		assertEquals(0xFFEFE9DD, Theme.DISABLED_HIGHLIGHT);
		assertEquals(0xFF2B6DA7, Theme.ACCENT);
		assertEquals(0xFF2B6DA7, Theme.ACCENT_FILL);
		assertEquals(0xFFC9DDEE, Theme.SUBTITLE);
		assertEquals(0xFF14213D, Theme.NAME);
		assertEquals(0xFF5F6E7E, Theme.HINT);
		assertEquals(0xFF8A94A0, Theme.MUTED);
		assertEquals(0xFF2E8B57, Theme.SUCCESS);
		assertEquals(0xFFB53B35, Theme.ERROR);
		assertEquals(0xFF04203F, Theme.TRACK_EDGE);
		assertEquals(0xFF0B3560, Theme.TRACK_FILL);
		assertEquals(0xFF0F4478, Theme.TRACK_HIGHLIGHT);
	}

	@Test
	void darkPaletteMeetsWcagContrastOnAllSurfaces() {
		Theme.apply(true);
		assertTrue(Theme.isDark());
		int[] surfaces = {Theme.CARD_FILL, Theme.CARD_FILL_HOVER, Theme.CARD_FILL_SELECTED, Theme.PANEL};
		for (int surface : surfaces) {
			assertContrast(Theme.NAME, surface, 4.5, "dark NAME");
			assertContrast(Theme.HINT, surface, 4.5, "dark HINT");
		}
		assertContrast(Theme.SUCCESS, Theme.CARD_FILL, 4.5, "dark SUCCESS");
		assertContrast(Theme.ERROR, Theme.CARD_FILL, 4.5, "dark ERROR");
		assertContrast(Theme.TITLE, Theme.ACCENT_FILL, 4.5, "dark TITLE on ACCENT_FILL");
		assertContrast(Theme.TITLE, Theme.DESTRUCTIVE_FILL, 4.5, "dark TITLE on DESTRUCTIVE_FILL");
	}

	@Test
	void lightPaletteContrastStaysWithinFrozenBaseline() {
		Theme.apply(false);
		int[] surfaces = {Theme.CARD_FILL, Theme.CARD_FILL_HOVER, Theme.CARD_FILL_SELECTED, Theme.PANEL};
		for (int surface : surfaces) {
			assertContrast(Theme.NAME, surface, 4.5, "light NAME");
		}
		assertContrast(Theme.HINT, Theme.CARD_FILL, 4.5, "light HINT on CARD_FILL");
		assertContrast(Theme.HINT, Theme.CARD_FILL_HOVER, 4.5, "light HINT on CARD_FILL_HOVER");
		// Frozen byte-identical legacy light constants sit slightly below 4.5:1 (4.47, 4.25 and 3.71).
		assertContrast(Theme.HINT, Theme.PANEL, 4.4, "light HINT on PANEL");
		assertContrast(Theme.HINT, Theme.CARD_FILL_SELECTED, 4.2, "light HINT on CARD_FILL_SELECTED");
		assertContrast(Theme.SUCCESS, Theme.CARD_FILL, 3.7, "light SUCCESS on CARD_FILL");
		assertContrast(Theme.ERROR, Theme.CARD_FILL, 4.5, "light ERROR on CARD_FILL");
	}

	@Test
	void alertTextFollowsActiveThemeWithoutCaching() {
		GameSetup.bootstrap();
		Theme.apply(false);
		assertEquals(Theme.LIGHT.error() & 0xFFFFFF, AlertText.line("BLOCKS_MISSING", 1).getStyle().getColor().getRgb());
		Theme.apply(true);
		assertEquals(Theme.DARK.error() & 0xFFFFFF, AlertText.line("BLOCKS_MISSING", 1).getStyle().getColor().getRgb());
	}

	private static void assertContrast(int fg, int bg, double minRatio, String label) {
		double ratio = contrast(fg, bg);
		assertTrue(ratio >= minRatio, () -> String.format("%s contrast %.2f < %.2f (fg=#%06X bg=#%06X)",
				label, ratio, minRatio, fg & 0xFFFFFF, bg & 0xFFFFFF));
	}

	private static double contrast(int fg, int bg) {
		double l1 = luminance(fg);
		double l2 = luminance(bg);
		return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
	}

	private static double luminance(int argb) {
		return 0.2126 * channel((argb >> 16) & 0xFF)
				+ 0.7152 * channel((argb >> 8) & 0xFF)
				+ 0.0722 * channel(argb & 0xFF);
	}

	private static double channel(int c) {
		double s = c / 255.0;
		return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
	}
}
