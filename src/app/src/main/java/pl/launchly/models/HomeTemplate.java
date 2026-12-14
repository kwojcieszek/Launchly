package pl.launchly.models;

import java.util.Map;

public enum HomeTemplate {
    SENIOR("senior", 2, 76, 22, 14, 26),
    CLASSIC("classic", 4, 64, 14, 12, 20),
    COMPACT("compact", 5, 48, 13, 6, 14);

    public enum Shortcut { CONTACTS, CAMERA, PHOTOS, CALENDAR, PHONE, SMS }

    public final String key;
    private final int columns, icon, text, gap, radius;

    HomeTemplate(String key, int columns, int icon, int text, int gap, int radius) {
        this.key = key;
        this.columns = columns;
        this.icon = icon;
        this.text = text;
        this.gap = gap;
        this.radius = radius;
    }

    public static HomeTemplate fromKey(String value) {
        for (HomeTemplate template : values()) if (template.key.equals(value)) return template;
        throw new IllegalArgumentException("Invalid template");
    }

    public void apply(Config c, Map<Shortcut, String> shortcuts) {
        c.template = key;
        c.columns = columns;
        c.icon = icon;
        c.textSize = text;
        c.spacing = gap;
        c.radius = radius;
        c.names = c.clock = c.date = true;
        c.foreground = c.background = c.wallpaper = "";
        if (this == COMPACT) {
            for (Config.App item : c.apps) item.dock = false;
        }
        if (this != SENIOR) return;

        int position = 0;
        for (Shortcut role : Shortcut.values()) {
            String id = shortcuts.get(role);
            if (id == null) continue;
            Config.App item = c.app(id);
            if (item == null) item = new Config.App(id, "", true);
            else c.apps.remove(item);
            item.visible = true;
            item.dock = role == Shortcut.PHONE || role == Shortcut.SMS;
            c.apps.add(position++, item);
        }
    }
}
