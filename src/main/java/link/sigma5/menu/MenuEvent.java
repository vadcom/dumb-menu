package link.sigma5.menu;

import java.util.Optional;

/**
 * Menu event
 * @param event event name
 * @param param event parameter (optional)
 * @param level menu level
 *              For example, if the event is "select", param is the selected item
 */
public record MenuEvent(String event, String param, MenuLevel level) {

    public MenuEvent (String event) {
        this(event,"",null);
    }

    /**
     * Reads one field of the "data" block of the item this event comes from.
     *
     * @param key the field's name
     * @return the field's text, as {@link MenuLevel#data(String)} gives it; empty when the
     *         item has no such field, or when the event comes from no item (a leave event)
     */
    public Optional<String> data(String key) {
        return level == null ? Optional.empty() : level.data(key);
    }
}
