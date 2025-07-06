# dumb-menu

If you're seeking a menu for your pet project, you'll find it right here.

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

Look at the [sample application](examples/src/link/sigma5/menu/SimpleMenu.java)