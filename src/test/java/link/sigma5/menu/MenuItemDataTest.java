package link.sigma5.menu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An item may carry fields of the application's own in a {@code data} block.
 * The menu keeps them as they are and hands them back wherever the item
 * shows up: in the events, in the views to draw and in the tree itself.
 */
class MenuItemDataTest {

    private static final String MENU_YAML = """
            text: Main
            type: submenu
            items:
              - text: Levels
                type: submenu
                leave: leftLevels
                items:
                  - text: Hopscotch
                    event: pickSet
                    valueEvent: lock
                    data:
                      set: warp
                      stars: 3
                      boss: Yes
                      tags:
                        - new
                        - hard
                  - text: Plain
              - text: Volume
                type: value
                from: 0
                to: 10
                default: 5
                data:
                  unit: percent
            """;

    /** Every event the menu raised. */
    private final List<MenuEvent> events = new ArrayList<>();
    /** Every request for an item's value the menu made. */
    private final List<CustomEvent> valueRequests = new ArrayList<>();

    /** Records what the menu tells the application. */
    private final MenuListener listener = new MenuListener() {
        /** Keeps the event. */
        @Override
        public void onEvent(MenuEvent event) {
            events.add(event);
        }

        /** Keeps the request and answers with the item's own value. */
        @Override
        public String onValueEvent(CustomEvent event) {
            valueRequests.add(event);
            return event.value();
        }
    };

    private DumbMenu menu;

    /** A store that forgets: no test here is about persistence. */
    private static MenuStore noStore() {
        Map<String, String> kept = new HashMap<>();
        return new MenuStore() {
            /** Returns the stored value or the fallback. */
            @Override
            public String get(String key, String fallback) {
                return kept.getOrDefault(key, fallback);
            }

            /** Stores a value. */
            @Override
            public void put(String key, String value) {
                kept.put(key, value);
            }
        };
    }

    /**
     * Builds a menu from YAML text.
     *
     * @param yaml the menu description
     * @return the menu, not yet initialised
     */
    private DumbMenu menuOf(String yaml) {
        Map<String, Object> root = new Yaml().load(yaml);
        return new DumbMenu(root, listener, noStore());
    }

    @BeforeEach
    void setUp() {
        menu = menuOf(MENU_YAML);
        menu.init();
        events.clear();
    }

    /** The "Levels" submenu of the test menu. */
    private MenuLevel levels() {
        return menu.getRoot().getItems().get(0);
    }

    /** The item of the test menu that carries a data block. */
    private MenuLevel hopscotch() {
        return levels().getItems().get(0);
    }

    @Test
    void anItemKeepsItsDataAsItWasWritten() {
        Map<String, Object> data = hopscotch().getData();

        assertEquals(Map.of("set", "warp", "stars", 3, "boss", true, "tags", List.of("new", "hard")), data);
    }

    @Test
    void anItemWithoutADataBlockHasNoData() {
        MenuLevel plain = levels().getItems().get(1);

        assertEquals(Map.of(), plain.getData());
        assertEquals(Optional.empty(), plain.data("set"));
    }

    @Test
    void aFieldIsReadAsText() {
        assertEquals(Optional.of("warp"), hopscotch().data("set"));
        assertEquals(Optional.of("3"), hopscotch().data("stars"), "a number is given as its text");
        assertEquals(Optional.of("true"), hopscotch().data("boss"), "a YAML boolean is given as its text");
    }

    @Test
    void aMissingFieldIsEmpty() {
        assertEquals(Optional.empty(), hopscotch().data("colour"));
    }

    /** A list has no one text: the application reads it from {@link MenuLevel#getData()}. */
    @Test
    void aFieldThatIsAListIsNotGivenAsText() {
        assertEquals(Optional.empty(), hopscotch().data("tags"));
    }

    @Test
    void theDataOfAnItemCannotBeChanged() {
        Map<String, Object> data = hopscotch().getData();

        assertThrows(UnsupportedOperationException.class, () -> data.put("set", "other"));
    }

    @Test
    void selectingAnItemHandsItsDataToTheListener() {
        menu.performAction(MenuAction.Enter); // into Levels

        menu.performAction(MenuAction.Enter); // Hopscotch

        assertEquals(1, events.size());
        assertEquals("pickSet", events.get(0).event());
        assertEquals(Optional.of("warp"), events.get(0).data("set"));
    }

    /** A leave event comes from no item: asking it for data must not fail. */
    @Test
    void anEventWithoutAnItemHasNoData() {
        menu.performAction(MenuAction.Enter); // into Levels

        menu.performAction(MenuAction.Back);

        assertEquals("leftLevels", events.get(0).event());
        assertNull(events.get(0).level());
        assertEquals(Optional.empty(), events.get(0).data("set"));
    }

    @Test
    void aValueRequestNamesItsItem() {
        levels().getItemsText();

        assertEquals(1, valueRequests.size());
        assertSame(hopscotch(), valueRequests.get(0).level());
        assertEquals(Optional.of("warp"), valueRequests.get(0).data("set"));
    }

    @Test
    void aTextRequestNamesItsItem() {
        List<CustomEvent> textRequests = new ArrayList<>();
        MenuListener asked = new MenuListener() {
            /** Ignores the event. */
            @Override
            public void onEvent(MenuEvent event) {
            }

            /** Keeps the request and answers with the item's own text. */
            @Override
            public String onTextEvent(CustomEvent event) {
                textRequests.add(event);
                return event.text();
            }
        };
        Map<String, Object> root = new Yaml().load("""
                text: Main
                items:
                  - text: Player
                    textEvent: playerName
                    data:
                      slot: 2
                """);
        DumbMenu named = new DumbMenu(root, asked, noStore());

        named.getRoot().getItemsText();

        assertEquals(Optional.of("2"), textRequests.get(0).data("slot"));
    }

    @Test
    void anItemViewNamesItsItem() {
        MenuItemView view = levels().getItemsText().get(0);

        assertSame(hopscotch(), view.level());
        assertEquals(Optional.of("warp"), view.data("set"));
    }

    @Test
    void theViewOfAValueItemNamesItsItemToo() {
        MenuItemView volume = menu.getRoot().getItemsText().get(1);

        assertEquals("5", volume.value());
        assertEquals(Optional.of("percent"), volume.data("unit"));
    }

    @Test
    void theTreeCanBeWalkedFromTheRoot() {
        List<String> texts = levels().getItems().stream()
                .map(MenuLevel::getText)
                .toList();

        assertEquals("Main", menu.getRoot().getText());
        assertEquals(List.of("Hopscotch", "Plain"), texts);
    }

    @Test
    void anItemTellsItsEvent() {
        assertEquals("pickSet", hopscotch().getEvent());
        assertEquals("Plain", levels().getItems().get(1).getEvent(), "an item without an event raises its text");
    }

    @Test
    void theItemsOfALevelCannotBeChangedFromOutside() {
        List<MenuLevel> items = levels().getItems();

        assertThrows(UnsupportedOperationException.class, () -> items.remove(0));
    }

    /** {@code data: warp} is a slip for a block with one field: say so, naming the item. */
    @Test
    void dataThatIsNotABlockIsRefusedByItemName() {
        String yaml = """
                text: Main
                items:
                  - text: Hopscotch
                    data: warp
                """;

        IllegalArgumentException refusal = assertThrows(IllegalArgumentException.class, () -> menuOf(yaml));

        assertTrue(refusal.getMessage().contains("Hopscotch"), refusal.getMessage());
    }

    /** An application that built these records itself before they named an item still compiles and runs. */
    @Test
    void recordsMadeWithoutAnItemHaveNoData() {
        CustomEvent request = new CustomEvent("lock", "Hopscotch", "");
        MenuItemView view = new MenuItemView(true, "Hopscotch", "");

        assertNull(request.level());
        assertEquals(Optional.empty(), request.data("set"));
        assertNull(view.level());
        assertEquals(Optional.empty(), view.data("set"));
    }
}
