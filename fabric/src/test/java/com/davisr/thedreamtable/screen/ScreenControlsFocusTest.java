package com.davisr.thedreamtable.screen;

import com.davisr.thedreamtable.GameSetup;
import com.davisr.thedreamtable.screen.page.PageContext;
import com.davisr.thedreamtable.screen.page.TablePage;
import com.davisr.thedreamtable.screen.ui.ControlId;
import com.davisr.thedreamtable.screen.ui.SearchBox;
import com.davisr.thedreamtable.screen.ui.UiControl;
import com.davisr.thedreamtable.screen.ui.Viewport;
import com.davisr.thedreamtable.screen.ui.layout.ScreenGeometry;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static com.davisr.thedreamtable.screen.ui.Theme.BUTTON_HEIGHT;
import static com.davisr.thedreamtable.screen.ui.Theme.CARD_WIDTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Removing a focused page control must clear screen focus so 1.20.1/1.21.1 cannot activate a removed control. */
class ScreenControlsFocusTest {
	@BeforeAll
	static void setUp() {
		GameSetup.bootstrap();
	}

	@Test
	void removingTheFocusedControlMovesFocusToTheFallbackInsteadOfKeepingTheRemovedWidget() throws ReflectiveOperationException {
		Viewport view = new Viewport();
		view.layout(ScreenGeometry.calculate(480, 270, 0, false), DreamTableScreenHandler.PAGE_FARM_CONTROLS, 300);
		StubHost host = new StubHost();
		ScreenControls controls = new ScreenControls(null, view, null, host);
		SearchBox search = new SearchBox(null, "", () -> {
		});
		search.sync(DreamTableScreenHandler.PAGE_FARM_CONTROLS, false, com.davisr.thedreamtable.screen.page.PageRoutes::keepsSearch);
		controls.begin(search, null);

		int x = view.flowX();
		int y = view.cardY(0);
		StubPage page = new StubPage();
		PageContext ui = new PageContext(null, view, null, null);

		// Frame 1: animal chooser is open with animal_0 focused.
		ui.beginControls(DreamTableScreenHandler.PAGE_FARM_CONTROLS, page);
		register(ui, "animal_0", x, y);
		register(ui, "back", x, y + 40);
		controls.syncPageControls(ui, DreamTableScreenHandler.PAGE_FARM_CONTROLS);

		UiControl animalControl = (UiControl) host.getFocused();
		assertEquals(ControlId.of("page." + DreamTableScreenHandler.PAGE_FARM_CONTROLS, "animal_0"), animalControl.id());

		// Frame 2: chooser closed on the same page; animal_0 is removed and mob_less/mob_add replace it.
		ui.beginControls(DreamTableScreenHandler.PAGE_FARM_CONTROLS, page);
		register(ui, "mob_less", x, y);
		register(ui, "mob_add", x, y + 20);
		register(ui, "back", x, y + 40);
		controls.syncPageControls(ui, DreamTableScreenHandler.PAGE_FARM_CONTROLS);

		assertTrue(host.removed.contains(animalControl));
		assertNotSame(animalControl, host.getFocused(), "a removed control must never keep screen focus");
		UiControl nowFocused = (UiControl) host.getFocused();
		assertTrue(host.added.contains(nowFocused));
	}

	private static void register(PageContext context, String key, int x, int y) throws ReflectiveOperationException {
		Method register = PageContext.class.getDeclaredMethod("register", String.class, Text.class, Text.class,
				Text.class, int.class, int.class, int.class, int.class, boolean.class, boolean.class);
		register.setAccessible(true);
		register.invoke(context, key, Text.literal(key), Text.empty(), Text.empty(), x, y, CARD_WIDTH, BUTTON_HEIGHT, false, true);
	}

	/** Simulates 1.20.1/1.21.1 Screen.remove, which leaves Screen.focused pointing at the removed element. */
	private static final class StubHost implements ScreenControls.Host {
		private final List<UiControl> added = new ArrayList<>();
		private final List<UiControl> removed = new ArrayList<>();
		private Element focused;

		@Override
		public void addControl(UiControl control) {
			added.add(control);
		}

		@Override
		public void removeControl(UiControl control) {
			added.remove(control);
			removed.add(control);
		}

		@Override
		public void setFocused(Element element) {
			focused = element;
		}

		@Override
		public Element getFocused() {
			return focused;
		}

		@Override
		public void scrolled() {
		}
	}

	private static final class StubPage implements TablePage {
		@Override
		public void draw(DrawContext context, int mouseX, int mouseY) {
		}

		@Override
		public boolean click(double mouseX, double mouseY) {
			return true;
		}

		@Override
		public int contentHeight() {
			return 0;
		}

		@Override
		public Text subtitle() {
			return Text.empty();
		}
	}
}
