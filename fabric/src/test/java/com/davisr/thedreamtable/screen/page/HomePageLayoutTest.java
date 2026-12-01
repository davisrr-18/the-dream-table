package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The home page's clickable parts sit in their panels, apart from each other, and inside the page's clip. */
class HomePageLayoutTest {
	/** The page names game entities, so the registries must exist before its class loads. */
	@BeforeAll
	static void bootstrap() {
		GameSetup.bootstrap();
	}

	private static List<UiRect> parts() {
		List<UiRect> parts = new ArrayList<>(List.of(HomePage.FARMS, HomePage.UTILITIES, HomePage.queueButton(0), HomePage.queueButton(1)));
		for (int index = 0; index < 4; index++) {
			parts.add(HomePage.action(index));
		}
		for (int index = 0; index < HomePage.QUEUE_ROWS; index++) {
			parts.add(HomePage.queueRow(index));
		}
		return parts;
	}

	@Test
	void partsStayInTheirPanelsWithoutOverlapping() {
		List<UiRect> panels = List.of(HomePage.PROJECT, HomePage.ACTIONS, HomePage.CHOOSE, HomePage.QUEUE);
		List<UiRect> parts = parts();
		for (UiRect part : parts) {
			assertTrue(panels.stream().anyMatch(panel -> panel.contains(part)), part.toString());
			for (UiRect other : parts) {
				boolean apart = part == other || part.right() <= other.x() || other.right() <= part.x()
						|| part.bottom() <= other.y() || other.bottom() <= part.y();
				assertTrue(apart, part + " overlaps " + other);
			}
		}
	}

	@Test
	void everyPartCanBeClickedAtEveryMenuSize() {
		for (int[] screen : new int[][] {{480, 270}, {576, 320}, {640, 360}, {854, 480}, {1920, 1080}}) {
			ScreenGeometry geometry = ScreenGeometry.calculate(screen[0], screen[1], 0, false).home();
			com.davisr.thedreamtable.screen.ui.Viewport view = new com.davisr.thedreamtable.screen.ui.Viewport();
			view.layout(geometry, 0, 0);
			for (UiRect part : parts()) {
				UiRect bounds = geometry.menu().rect(part.x(), part.y(), part.width(), part.height());
				assertTrue(view.visible(bounds), part + " on " + screen[0] + "x" + screen[1]);
			}
		}
	}
}
