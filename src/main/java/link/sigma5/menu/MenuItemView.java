package link.sigma5.menu;

import java.util.Optional;

/**
 * Represents a menu item view
 * @param active    true if the item is active
 * @param text    text to display
 * @param value   value to display (optional)
 * @param level   the item this is the view of; null in a view the application built
 *                itself with the three-argument constructor
 */
public record MenuItemView(boolean active, String text, String value, MenuLevel level) {

    /**
     * A view that names no item, as this record was before 1.5.0.
     *
     * @param active true if the item is active
     * @param text   text to display
     * @param value  value to display (optional)
     */
    public MenuItemView(boolean active, String text, String value) {
        this(active, text, value, null);
    }

    /**
     * Reads one field of the "data" block of the item this is the view of: what the
     * application put there to draw the item with, such as an icon or a hint.
     *
     * @param key the field's name
     * @return the field's text, as {@link MenuLevel#data(String)} gives it; empty when the
     *         item has no such field, or when the view names no item
     */
    public Optional<String> data(String key) {
        return level == null ? Optional.empty() : level.data(key);
    }
}
