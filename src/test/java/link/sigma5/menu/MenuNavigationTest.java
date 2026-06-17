package link.sigma5.menu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises {@link DumbMenu} navigation: item cycling, submenu push/pop,
 * action and leave events, and option cycling.
 */
class MenuNavigationTest {

    private static final String MENU_YAML = """
            text: Main
            type: submenu
            leave: exit
            items:
              - text: Start
                event: run
              - text: Settings
                type: submenu
                leave: backFromSettings
                items:
                  - text: A
                  - text: B
              - text: Option
                type: option
                items:
                  - text: Low
                  - text: High
              - text: Quit
                event: exit
            """;

    /** Records every event the menu emits so tests can assert on them. */
    private final List<MenuEvent> events = new ArrayList<>();
    private final MenuListener listener = events::add;

    private DumbMenu menu;

    @BeforeEach
    void setUp() {
        // Isolated, scratch preferences node so the test never touches real user settings.
        Preferences prefs = Preferences.userRoot().node("dumb-menu-test/navigation");
        menu = new DumbMenu(new StringReader(MENU_YAML), listener, prefs);
        menu.init();
        events.clear();
    }

    private String activeText() {
        return menu.getCurrentLevel().getActiveItem().getText();
    }

    @Test
    void nextAndPreviousMoveBetweenItems() {
        assertEquals("Start", activeText());

        menu.performAction(MenuAction.Next);
        assertEquals("Settings", activeText());

        menu.performAction(MenuAction.Previous);
        assertEquals("Start", activeText());
    }

    @Test
    void previousFromFirstItemWrapsToLast() {
        assertEquals("Start", activeText());

        menu.performAction(MenuAction.Previous);
        assertEquals("Quit", activeText());

        menu.performAction(MenuAction.Next);
        assertEquals("Start", activeText());
    }

    @Test
    void enterOnSubmenuPushesLevelAndBackPopsItFiringLeaveEvent() {
        menu.performAction(MenuAction.Next); // -> Settings
        menu.performAction(MenuAction.Enter); // enter Settings submenu

        assertEquals("A", activeText());
        assertEquals(2, menu.getCurrentLevel().getItemCount());

        menu.performAction(MenuAction.Back); // leave Settings

        assertEquals("Settings", activeText());
        assertEquals(1, events.size());
        assertEquals("backFromSettings", events.get(0).event());
    }

    @Test
    void enterOnActionItemFiresEvent() {
        assertEquals("Start", activeText());

        menu.performAction(MenuAction.Enter); // Start -> event "run"

        assertEquals(1, events.size());
        assertEquals("run", events.get(0).event());
        // Action selection does not change the current level.
        assertEquals("Start", activeText());
    }

    @Test
    void enterOnOptionCyclesValueAndFiresEvent() {
        menu.performAction(MenuAction.Next); // Settings
        menu.performAction(MenuAction.Next); // Option

        assertEquals("Option", activeText());
        assertEquals("Low", menu.getCurrentLevel().getActiveItem().getParam());

        menu.performAction(MenuAction.Enter); // cycle to next option
        assertEquals("High", menu.getCurrentLevel().getActiveItem().getParam());

        assertEquals(1, events.size());
        MenuEvent event = events.get(0);
        assertEquals("Option", event.event());
        assertEquals("High", event.param());

        menu.performAction(MenuAction.Enter); // wraps back to first option
        assertEquals("Low", menu.getCurrentLevel().getActiveItem().getParam());
    }

    @Test
    void scrollActionsCycleOptionsWithoutAffectingNonSelectableItems() {
        // On the "Start" action item, scrolling is a no-op (no event).
        menu.performAction(MenuAction.ScrollNext);
        assertTrue(events.isEmpty());

        menu.performAction(MenuAction.Next); // Settings
        menu.performAction(MenuAction.Next); // Option
        menu.performAction(MenuAction.ScrollNext);

        assertEquals(1, events.size());
        assertEquals("Option", events.get(0).event());
        assertEquals("High", events.get(0).param());
    }
}
