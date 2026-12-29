package link.sigma5.menu;

import java.util.Optional;

/**
 * Call this event for get custom text
 * @param event defined in customValueEvent
 * @param text  the item's own text
 * @param value the item's own value
 * @param level the item the text or the value is asked for; null in an event the
 *              application built itself with the three-argument constructor
 */
public record CustomEvent(String event, String text, String value, MenuLevel level) {

    /**
     * An event that names no item, as this record was before 1.5.0.
     *
     * @param event defined in customValueEvent
     * @param text  the item's own text
     * @param value the item's own value
     */
    public CustomEvent(String event, String text, String value) {
        this(event, text, value, null);
    }

    /**
     * Reads one field of the "data" block of the item the text or the value is asked for.
     *
     * @param key the field's name
     * @return the field's text, as {@link MenuLevel#data(String)} gives it; empty when the
     *         item has no such field, or when the event names no item
     */
    public Optional<String> data(String key) {
        return level == null ? Optional.empty() : level.data(key);
    }
}
