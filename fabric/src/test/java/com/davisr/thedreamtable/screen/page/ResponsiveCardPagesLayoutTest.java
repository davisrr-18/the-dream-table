package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.BUTTON_HEIGHT;
import static com.davisr.thedreamtable.screen.ui.Theme.CARD_HEIGHT;
import static com.davisr.thedreamtable.screen.ui.Theme.CARD_WIDTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResponsiveCardPagesLayoutTest {
	private static final List<Class<?>> CARD_PAGES = List.of(SwapPage.class);

	@Test
	void materialsCardsSitUnderThePresetsRow() {
		for (int width : new int[] {416, 420}) {
			Viewport view = new Viewport();
			view.layout(ScreenGeometry.calculate(width, 240, 0, false), 0, 300);
			assertEquals(view.gridCardX(1), MaterialsPage.cardX(view, 1));
			assertEquals(view.gridCardY(1) + MaterialsPage.TOP_ROW, MaterialsPage.cardY(view, 1));
			assertTrue(MaterialsPage.backY(view, 2) > MaterialsPage.cardY(view, 1) + CARD_HEIGHT);
			assertTrue(MaterialsPage.contentHeight(view, 2) >= MaterialsPage.backY(view, 2) - view.contentTop() + BUTTON_HEIGHT);
		}
	}

	@Test
	void cardCollectionsAndBackControlsUseTheSameResponsiveGrid() throws ReflectiveOperationException {
		Viewport compact = new Viewport();
		compact.layout(ScreenGeometry.calculate(416, 240, 0, false), 0, 300);
		Viewport wide = new Viewport();
		wide.layout(ScreenGeometry.calculate(420, 240, 0, false), 0, 300);

		for (Class<?> page : CARD_PAGES) {
			assertEquals(compact.gridCardX(1), invoke(page, "cardX", compact, 1));
			assertEquals(compact.gridCardY(1), invoke(page, "cardY", compact, 1));
			assertEquals(wide.gridCardX(1), invoke(page, "cardX", wide, 1));
			assertEquals(wide.gridCardY(1), invoke(page, "cardY", wide, 1));
			assertTrue(invoke(page, "backY", wide, 2) > invoke(page, "cardY", wide, 1) + CARD_HEIGHT);
			assertTrue(invoke(page, "contentHeight", wide, 2) >= invoke(page, "backY", wide, 2) - wide.contentTop() + BUTTON_HEIGHT,
					page.getSimpleName());
		}
	}

	/** A category page names its category above the cards, so its grid sits one heading lower. */
	@Test
	void categoryCardsSitUnderTheCategoryHeading() {
		for (int width : new int[] {416, 420}) {
			Viewport view = new Viewport();
			view.layout(ScreenGeometry.calculate(width, 240, 0, false), 0, 300);
			assertEquals(view.gridCardX(1), CategoryPage.cardX(view, 1));
			assertEquals(view.gridCardY(1) + SelectionPage.HEADING, CategoryPage.cardY(view, 1));
			assertTrue(CategoryPage.backY(view, 4) > CategoryPage.cardY(view, 3) + CARD_HEIGHT);
			assertTrue(CategoryPage.contentHeight(view, 4) >= CategoryPage.backY(view, 4) - view.contentTop() + BUTTON_HEIGHT);
		}
	}

	private static int invoke(Class<?> page, String methodName, Viewport view, int count) throws ReflectiveOperationException {
		Method method = page.getDeclaredMethod(methodName, Viewport.class, int.class);
		method.setAccessible(true);
		return (int) method.invoke(null, view, count);
	}

	@Test
	void loneCategoryCardSpansBothColumns() {
		Viewport wide = new Viewport();
		wide.layout(ScreenGeometry.calculate(420, 240, 0, false), 0, 300);
		assertEquals(CARD_WIDTH, SelectionPage.cardWidth(wide, 0));
		assertEquals(CARD_WIDTH, SelectionPage.cardWidth(wide, 1));
		assertEquals(wide.flowWidth(), SelectionPage.cardWidth(wide, 2));
		assertEquals(CARD_WIDTH, SelectionPage.cardWidth(wide, 3));
		assertEquals(CARD_WIDTH, SelectionPage.cardWidth(wide, 4));
		assertEquals(wide.flowWidth(), SelectionPage.cardWidth(wide, 5));
		Viewport compact = new Viewport();
		compact.layout(ScreenGeometry.calculate(416, 240, 0, false), 0, 300);
		for (int index = 0; index < 6; index++) {
			assertEquals(CARD_WIDTH, SelectionPage.cardWidth(compact, index));
		}
	}

	@Test
	void loneFarmCardInCategorySpansBothColumns() {
		Viewport wide = new Viewport();
		wide.layout(ScreenGeometry.calculate(420, 240, 0, false), 0, 300);
		assertEquals(CARD_WIDTH, CategoryPage.cardWidth(wide, 0, 3));
		assertEquals(CARD_WIDTH, CategoryPage.cardWidth(wide, 1, 3));
		assertEquals(wide.flowWidth(), CategoryPage.cardWidth(wide, 2, 3));
		assertEquals(CARD_WIDTH, CategoryPage.cardWidth(wide, 3, 4));

		Viewport compact = new Viewport();
		compact.layout(ScreenGeometry.calculate(416, 240, 0, false), 0, 300);
		assertEquals(CARD_WIDTH, CategoryPage.cardWidth(compact, 2, 3));
	}
}
