package link.sigma5.menu;

import java.util.prefs.Preferences;

/**
 * Where the menu keeps persisted option values. Small enough to implement over any
 * key-value storage, including ones without java.util.prefs.
 */
public interface MenuStore {

    /**
     * Reads a stored value.
     * @param key option event name
     * @param fallback value returned when nothing is stored
     * @return the stored value or the fallback
     */
    String get(String key, String fallback);

    /**
     * Stores a value.
     * @param key option event name
     * @param value value to keep
     */
    void put(String key, String value);

    /**
     * Wraps a Preferences node as a store.
     * @param prefs node to read and write
     * @return a store over that node
     */
    static MenuStore of(Preferences prefs) {
        return new MenuStore() {
            /** Reads from the node. */
            @Override
            public String get(String key, String fallback) {
                return prefs.get(key, fallback);
            }

            /** Writes to the node. */
            @Override
            public void put(String key, String value) {
                prefs.put(key, value);
            }
        };
    }
}
