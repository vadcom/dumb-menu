package link.sigma5.menu;

import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.Objects;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import java.util.Map;
import java.util.prefs.Preferences;

/**
 * DumbMenu is a simple menu system that can be used to create a menu system from a yaml file.
 */
public class DumbMenu {
    public enum DrawMode {AllLevels, LastLevel}

    Deque<MenuLevel> levels = new ArrayDeque<>();
    MenuLevel mainLevel;
    MenuListener listener;
    DrawMode drawMode = DrawMode.LastLevel;

    private final MenuStore store;

    /**
     * Create a new DumbMenu from a YAML file.
     * @param resource resource file    (e.g. "menu.yaml")
     * @param listener  listener for menu events
     * @throws IOException if the resource file is not found
     */
    public DumbMenu(String resource, MenuListener listener, Preferences prefsPreferences) throws IOException {
        this(new InputStreamReader(Objects.requireNonNull(ClassLoader.getSystemClassLoader().getResourceAsStream(resource))), listener, prefsPreferences);
    }

    /**
     * Create a new DumbMenu from a YAML file.
     * @param inStream input stream
     * @param listener listener for menu events
     */
    public DumbMenu(Reader inStream, MenuListener listener, Preferences prefsPreferences) {
        this(loadYaml(inStream), listener, MenuStore.of(prefsPreferences));
    }

    /**
     * Create a new DumbMenu from an already parsed menu description.
     * @param root menu description (the map a YAML file would parse to)
     * @param listener listener for menu events
     * @param store where persisted option values are kept
     */
    public DumbMenu(Map<String, Object> root, MenuListener listener, MenuStore store) {
        this.mainLevel = MenuLevel.create(root, listener);
        this.listener = listener;
        this.store = store;
        levels.addFirst(mainLevel);
    }

    /** Parses the YAML menu description. */
    private static Map<String, Object> loadYaml(Reader inStream) {
        return new Yaml().load(inStream);
    }

    public void init() {
        traversOptions(mainLevel);
    }

    private void traversOptions(MenuLevel menuLevel) {
        for (MenuLevel item : menuLevel.getItems()) {
            if (item.isSelectable()) {
                if (item.isPersistence()) {
                    item.setParam(store.get(item.event, item.getParam()));
                }
                listener.onEvent(new MenuEvent(item.event, item.getParam(), item));
            } else if (MenuType.submenu.equals(item.type)) {
                traversOptions(item);
            }
        }
    }

    public void performAction(MenuAction menuAction) {
        var activeLevel = levels.getFirst();
        var activeItem = activeLevel.getActiveItem();
        switch (menuAction) {
            case Enter -> {
                switch (activeItem.type) {

                    case action -> {
                        listener.onEvent(new MenuEvent(activeItem.event, "", activeItem));
                    }
                    case submenu -> {
                        activeItem.resetActive();
                        levels.addFirst(activeItem);
                    }
                    case option, value -> {
                        activeItem.next();
                        store.put(activeItem.event, activeItem.getParam());
                        listener.onEvent(new MenuEvent(activeItem.event, activeItem.getParam(),activeItem));
                    }
                }
            }
            case Back -> {
                MenuLevel menuLevel = levels.removeFirst();
                if (menuLevel.leave != null) {
                    listener.onEvent(new MenuEvent(menuLevel.leave));
                }
            }
            case Next -> activeLevel.next();
            case Previous -> activeLevel.previous();
            case ScrollNext -> {
                if (activeItem.type.equals(MenuType.option) || activeItem.type.equals(MenuType.value)) {
                    activeItem.next();
                    store.put(activeItem.event, activeItem.getParam());
                    listener.onEvent(new MenuEvent(activeItem.event, activeItem.getParam(),activeItem));
                }
            }
            case ScrollPrevious -> {
                if (activeItem.type.equals(MenuType.option) || activeItem.type.equals(MenuType.value)) {
                    activeItem.previous();
                    store.put(activeItem.event, activeItem.getParam());
                    listener.onEvent(new MenuEvent(activeItem.event, activeItem.getParam(),activeItem));
                }
            }
        }

    }

    public void drawMenu(Consumer<MenuLevel> drawer) {
        if (DrawMode.AllLevels.equals(drawMode)) {
            levels.forEach(drawer);
        } else {
            drawer.accept(levels.getFirst());
        }
    }

    /**
     * The top of the menu, whatever level is open now. Its {@link MenuLevel#getItems()}
     * lead to every item, so an application can read the menu it was given: for
     * example the fields it put into the items' "data" blocks.
     *
     * @return the root level of the menu
     */
    public MenuLevel getRoot() {
        return mainLevel;
    }

    public MenuLevel getCurrentLevel() {
        return levels.peek();
    }

    public DrawMode getDrawMode() {
        return drawMode;
    }

    public void setDrawMode(DrawMode drawMode) {
        this.drawMode = drawMode;
    }
}
