package link.sigma5.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * It contains one level of menu
 */
public class MenuLevel {
    MenuType type; // How to draw submenu items
    String text;
    String value; // By default it's menu option value
    String event; // By default it's menu text
    String leave; // By default it's menu text
    String valueEvent; // call this event to get custom text for the menu item
    String textEvent; // call this event to get custom text for the menu item
    boolean persistence; // True if we need to save this value
    private final Map<String, Object> data; // The application's own fields: the item's "data" block
    protected final MenuListener listener;

    List<MenuLevel> items;
    int activeItemIndex;

    public static MenuLevel create(Map<String, Object> map,MenuListener listener) {
        Object stringType = map.get("type");
        MenuType type = stringType == null ? MenuType.action : MenuType.valueOf((String) stringType);
        return switch (type) {
            case value ->  new MenuLevelValue(map,listener);
            default -> new MenuLevel( map,listener);
        };
    }

    public boolean isSelectable() {
        return type.equals(MenuType.option) || type.equals(MenuType.value);
    }

    protected MenuLevel(Map<String, Object> map,MenuListener listener) {
        this.listener=listener;
        Object stringType = map.get("type");
        this.type = stringType == null ? MenuType.action : MenuType.valueOf((String) stringType);
        this.text = (String) map.get("text");
        this.data = readData(map.get("data"), this.text);
        String valueString = (String) map.get("value");
        this.value = valueString==null?"":valueString;
        String eventParam = (String) map.get("event");
        this.event = eventParam==null?this.text:eventParam;
        this.valueEvent = (String) map.get("valueEvent");
        this.textEvent = (String) map.get("textEvent");
        this.leave = (String) map.get("leave");
        this.persistence = map.get("persistence")!=null? (Boolean) map.get("persistence"):false;
        Object active = map.get("active");
        if (active!=null) {
            this.activeItemIndex = (Integer) active;
        } else {
            this.activeItemIndex = 0;
        }
        items = new ArrayList<>();
        Object itemsList = map.get("items");
        if (itemsList instanceof List list) {
            for (Map<String, Object> item : (List<Map<String, Object>>) list) {
                items.add(MenuLevel.create(item,listener));
            }
        }
    }

    /**
     * Copies an item's "data" block: the fields the application put there for itself.
     *
     * @param block    what the item's description holds under "data", or null for none
     * @param itemText the item's text, to name it in the refusal
     * @return the fields by name, in the order they were written; empty for no block
     * @throws IllegalArgumentException if "data" is there but is not a block of fields
     */
    private static Map<String, Object> readData(Object block, String itemText) {
        if (block == null) return Map.of();
        if (!(block instanceof Map<?, ?> fields)) {
            throw new IllegalArgumentException("The \"data\" of menu item \"" + itemText
                    + "\" must be a block of fields, but is: " + block);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        fields.forEach((key, value) -> data.put(String.valueOf(key), value));
        return Collections.unmodifiableMap(data);
    }

    /**
     * The application's own fields of this item: its "data" block, kept as it was
     * written. The menu does not read them; it only hands them back.
     *
     * @return the fields by name, in the order they were written; empty when the item
     *         has no "data" block. The map cannot be changed; a field's value is what
     *         the description held (text, a number, a boolean, a list or a nested block)
     */
    public Map<String, Object> getData() {
        return data;
    }

    /**
     * Reads one field of this item's "data" block as text.
     *
     * @param key the field's name
     * @return the field's text: a string as it is, a number or a boolean as
     *         {@link String#valueOf(Object)} writes it; empty when the item has no such
     *         field, or when the field is a list or a nested block (read those from
     *         {@link #getData()})
     */
    public Optional<String> data(String key) {
        Object field = data.get(key);
        if (field == null || field instanceof Map || field instanceof Iterable) return Optional.empty();
        return Optional.of(String.valueOf(field));
    }

    /**
     * Names the event of this item.
     *
     * @return the event this item raises when it is selected: its "event", or its text
     *         when the description gives none
     */
    public String getEvent() {
        return event;
    }

    public MenuLevel getActiveItem() {
        return activeItemIndex<items.size()?items.get(activeItemIndex):null;
    }

    public int getItemCount() {
        return items.size();
    }

    public List<MenuItemView> getItemsText() {
        return items.stream()
                .map(menuLevel -> menuLevel.getItemView(menuLevel.equals(getActiveItem())))
                .toList();
    }

    public void next() {
        activeItemIndex++;
        if (activeItemIndex >=items.size()) activeItemIndex =0;
    }

    public void previous() {
        activeItemIndex--;
        if (activeItemIndex <0) activeItemIndex =items.size()-1;
    }

    public void resetActive() {
        activeItemIndex =0;
    }

    public void setParam(String param) {
        items.stream()
                .filter(menuLevel -> menuLevel.event.equals(param))
                .findFirst()
                .ifPresent(menuLevel -> activeItemIndex = items.indexOf(menuLevel));
    }

    public String getText() {
        return textEvent ==null?text: listener.onTextEvent(new CustomEvent(textEvent,text,value,this));
    }

    public MenuItemView getItemView(boolean active) {
        return new MenuItemView(active, getText(), type.equals(MenuType.option)? getOptionText() :getValue(), this);
    }

    private String getOptionText() {
        return items.get(activeItemIndex).value.isBlank()
                ?items.get(activeItemIndex).getText()
                :items.get(activeItemIndex).getValue();
    }

    /**
     * The items of this level, each a level itself: with {@link DumbMenu#getRoot()}
     * the whole menu can be walked.
     *
     * @return the items in the order they are shown; the list cannot be changed
     */
    public List<MenuLevel> getItems() {
        return Collections.unmodifiableList(items);
    }

    String getParam() {
        return getActiveItem()==null?"":getActiveItem().event;
    }

    public boolean isPersistence() {
        return persistence;
    }

    public void setPersistence(boolean persistence) {
        this.persistence = persistence;
    }

    public String getValue() {
        return valueEvent ==null?value: listener.onValueEvent(new CustomEvent(valueEvent,text,value,this));
    }

    public void setValue(String value) {
        this.value = value;
    }
}
