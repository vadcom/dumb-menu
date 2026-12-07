package link.sigma5.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests for the {@link DumbMenu} constructor that takes a parsed map and a {@link MenuStore}. */
class DumbMenuMapTest {

    /** MenuStore over a plain map. */
    private static final class MapStore implements MenuStore {
        final Map<String, String> data = new HashMap<>();

        /** Returns the stored value or the fallback. */
        @Override
        public String get(String key, String fallback) {
            return data.getOrDefault(key, fallback);
        }

        /** Stores a value. */
        @Override
        public void put(String key, String value) {
            data.put(key, value);
        }
    }

    /** Builds a map item with the given key/value pairs. */
    private static Map<String, Object> item(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    /** Builds a root with one persistent option "Mode" (one/two). */
    private static Map<String, Object> root() {
        List<Object> children = new ArrayList<>();
        children.add(item("text", "one"));
        children.add(item("text", "two"));
        List<Object> items = new ArrayList<>();
        items.add(item("type", "option", "text", "Mode", "event", "Mode", "persistence", true, "items", children));
        return item("type", "submenu", "text", "Main", "items", items);
    }

    /** Listener that ignores every event. */
    private static final MenuListener QUIET = event -> { };

    /** A stored value is restored into the option on init. */
    @Test
    void mapConstructorRestoresPersistedOption() {
        MapStore store = new MapStore();
        store.data.put("Mode", "two");
        DumbMenu menu = new DumbMenu(root(), QUIET, store);
        menu.init();
        MenuLevel mode = menu.getCurrentLevel().getActiveItem();
        assertEquals("two", mode.getParam());
    }

    /** Changing the option writes the new value to the store. */
    @Test
    void performActionPersistsOption() {
        MapStore store = new MapStore();
        DumbMenu menu = new DumbMenu(root(), QUIET, store);
        menu.init();
        menu.performAction(MenuAction.Enter);
        assertEquals("two", store.data.get("Mode"));
    }
}
