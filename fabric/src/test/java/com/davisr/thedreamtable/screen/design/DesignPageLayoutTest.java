package com.davisr.thedreamtable.screen.design;

import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesignPageLayoutTest {
	/** From the smallest side menu window to a large one. */
	private static final float[] SCALES = {0.565F, 0.7F, 0.85F, 1.0F, 1.3F};
	private static final int PLAYER_SLOTS = 36;

	@Test
	void partsStayInTheBodyWithoutOverlapping() {
		check("farms", 9, index -> FarmsView.tile(index, true));
		check("utilities", 3, index -> FarmsView.tile(index, false));
		check("farm list", 4, FarmsView::listRow);
		check("work list", 7, WorkView::row);
		check("queue", 5, QueueView::row);
		check("requirements", FarmTemplate.MAX_SLOTS, RequirementsView::card);
		check("materials", 8, MaterialsView::row);
		check("replace", 12, ReplaceView::tile);
		check("speed", 3, SpeedView::card);
		check("filters", 4, BuildsView::chip);
		check("builds", 9, BuildsView::tile);
		check("schematics", 9, SchematicsView::tile);
		for (int place = 0; place < 9; place++) {
			assertTrue(BuildsView.tile(place).right() < BuildsView.PANEL_X, "a build tile reaches the panel");
			assertTrue(FarmsView.tile(place, true).x() > FarmsView.listRow(0).right(), "a farm tile reaches the list");
		}
		assertTrue(SpeedView.track().y() > SpeedView.card(2).bottom());
		assertTrue(SpeedView.leaveButton().y() > SpeedView.track().bottom());
	}

	@Test
	void aBodyPartScrolledUnderTheHeaderTakesNoClick() {
		Viewport view = new Viewport();
		view.layout(ScreenGeometry.calculate(640, 360, 0, false).designPage(), 0, 2000);
		UiRect scrolled = new UiRect(view.contentLeft() + 4, view.contentTop() - 30, 60, 20);
		assertFalse(DesignPage.hits(view, scrolled, true, scrolled.x() + 1, scrolled.y() + 1));
		assertTrue(DesignPage.hits(view, scrolled, false, scrolled.x() + 1, scrolled.y() + 1), "a header part stays clickable");
		UiRect shown = new UiRect(scrolled.x(), view.contentTop() + 4, 60, 20);
		assertTrue(DesignPage.hits(view, shown, true, shown.x() + 1, shown.y() + 1));
	}

	@Test
	void inventorySlotsNeverOverlapAndSitInTheirCells() {
		for (float scale : SCALES) {
			for (int materials : new int[] {1, 7, FarmTemplate.MAX_SLOTS}) {
				List<UiRect> slots = new ArrayList<>();
				for (int position = 0; position < materials; position++) {
					slots.add(slot(RequirementsView.iconBox(position), scale));
					assertTrue(inside(slots.getLast(), pixels(RequirementsView.card(position), scale)), "a material slot leaves its card at " + scale);
				}
				for (int index = 0; index < PLAYER_SLOTS; index++) {
					UiRect cell = RequirementsView.cell(index, materials, scale);
					assertTrue(cell.y() > RequirementsView.card(materials - 1).bottom(), "the inventory reaches the cards");
					assertTrue(cell.right() <= DesignPage.RIGHT, "the inventory leaves the body at " + scale);
					assertTrue(cell.bottom() < RequirementsView.buttonsY(materials, scale), "the inventory reaches the buttons");
					slots.add(slot(cell, scale));
				}
				// A slot takes clicks one pixel around its 16.
				for (int first = 0; first < slots.size(); first++) {
					for (int second = first + 1; second < slots.size(); second++) {
						UiRect a = slots.get(first);
						UiRect b = slots.get(second);
						assertTrue(Math.abs(a.x() - b.x()) >= 18 || Math.abs(a.y() - b.y()) >= 18, "slots " + first + " and " + second + " touch at " + scale);
					}
				}
			}
		}
	}

	private static UiRect slot(UiRect design, float scale) {
		return new UiRect(RequirementsView.slot(design.x(), design.width(), scale), RequirementsView.slot(design.y(), design.height(), scale), 16, 16);
	}

	private static UiRect pixels(UiRect design, float scale) {
		return new UiRect(Math.round(design.x() * scale), Math.round(design.y() * scale), Math.round(design.width() * scale),
				Math.round(design.height() * scale));
	}

	private static boolean inside(UiRect inner, UiRect outer) {
		return inner.x() >= outer.x() && inner.y() >= outer.y() && inner.right() <= outer.right() && inner.bottom() <= outer.bottom();
	}

	private static void check(String name, int count, IntFunction<UiRect> part) {
		for (int index = 0; index < count; index++) {
			UiRect rect = part.apply(index);
			assertTrue(rect.x() >= DesignPage.LEFT && rect.right() <= DesignPage.RIGHT && rect.y() >= DesignPage.BODY_Y, name + " " + index + " leaves the body");
			for (int other = 0; other < index; other++) {
				UiRect b = part.apply(other);
				assertTrue(rect.right() <= b.x() || b.right() <= rect.x() || rect.bottom() <= b.y() || b.bottom() <= rect.y(),
						name + " " + index + " overlaps " + other);
			}
		}
	}
}
