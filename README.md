# dumb-menu

If you're seeking a menu for your pet project, you'll find it right here.

## Installation

The library is available on [Maven Central](https://central.sonatype.com/artifact/link.sigma5/dumb-menu). It requires Java 17 or newer.

Maven:

```xml
<dependency>
    <groupId>link.sigma5</groupId>
    <artifactId>dumb-menu</artifactId>
    <version>1.4.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'link.sigma5:dumb-menu:1.4.0'
```

## Yaml file format

The menu is defined in a YAML file. The file is composed of a list of items. 
Each item has a text and an event. 
The event is raised when the user selects the item.

Also you can define values, text events and value events. 

```yaml
text: Text to display before the menu
value: Text to display after the menu text (optional)
leave: Event raised when the user leaves the menu
type: Type of the menu (action, submenu, option, value, custom)
items:
  - text: Text for the item
    event: Event raised when the user selects the item
    textEvent: Event raised before show menu text
    valueEvent: Event raised before show menu value
  - text: Text for the item
    event: Event raised when the user selects the item
    textEvent: Event raised before show menu text
    valueEvent: Event raised before show menu value
```

Look at the [example menu](examples/resource/SimpleMenu.yaml) file for more details.

Set persistence to Yes to save option or value.

```yaml
persistence: Yes
```

## Usage

Create a YAML file with a menu description and put it to resources.  
Implement interface MenuListener and provide it to the constructor of DumbMenu. 

```
    DumbMenu menu = new DumbMenu("SimpleMenu.yaml", this, Preferences.userNodeForPackage(SimpleMenu.class));
    menu.init();
```

Implement the menu show depends on your framework and platform. 
Translate navigation using the function 
```
    performAction(MenuAction menuAction)
```

The library will provide the events according to the YAML file.

### Without YAML or Preferences

Since 1.4.0 a menu can also be created from an already parsed description and a custom storage.
This is useful on platforms where a YAML resource or `java.util.prefs` is not available.

The description is the same structure a YAML file would parse to: a `Map<String, Object>` with the keys described above.
Persisted options and values are read and written through the `MenuStore` interface, 
which you can implement over any key-value storage.

```java
    Map<String, Object> root = Map.of(
            "text", "Main menu",
            "items", List.of(
                    Map.of("text", "Start", "event", "start"),
                    Map.of("text", "Exit", "event", "exit")));

    Map<String, String> settings = new HashMap<>();
    MenuStore store = new MenuStore() {
        @Override
        public String get(String key, String fallback) {
            return settings.getOrDefault(key, fallback);
        }

        @Override
        public void put(String key, String value) {
            settings.put(key, value);
        }
    };

    DumbMenu menu = new DumbMenu(root, this, store);
    menu.init();
```

Values in the map must have the types YAML would produce: for example `persistence` is the boolean `true`, not the string `"Yes"`.

To keep using a `Preferences` node as the storage, wrap it with `MenuStore.of(preferences)`.

Look at the [sample application](examples/src/link/sigma5/menu/SimpleMenu.java)