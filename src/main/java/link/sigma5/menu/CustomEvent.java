package link.sigma5.menu;

/**
 * Call this event for get custom text
 * @param event defined in customValueEvent
 * @param value
 */
public record CustomEvent(String event, String text, String value) {
}
