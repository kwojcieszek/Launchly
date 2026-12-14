package pl.launchly.models;

import java.util.ArrayList;
import java.util.List;

public final class Config {
    public static final int VERSION = 1;
    public int icon = 64, columns = 4, spacing = 12, textSize = 14, radius = 20;
    public int logoSize = 144, duration = 1500;
    public boolean names = true, clock = true, date = true, status = true;
    public boolean splash = false, onBoot = true, onFirst = false;
    public String theme = "system", foreground = "", background = "", splashColor = "#10221F";
    public String logo = "", wallpaper = "";
    public final List<App> apps = new ArrayList<>();
    public final List<Start> starts = new ArrayList<>();

    public static final class App {
        public final String id;
        public String alias;
        public boolean visible;

        public App(String id, String alias, boolean visible) {
            this.id = id;
            this.alias = alias;
            this.visible = visible;
        }
    }

    public static final class Start {
        public final String id;
        public int delay;
        public boolean enabled;

        public Start(String id, int delay, boolean enabled) {
            this.id = id;
            this.delay = delay;
            this.enabled = enabled;
        }
    }

    public Config copy() {
        Config c = new Config();
        c.icon = icon;
        c.columns = columns;
        c.spacing = spacing;
        c.textSize = textSize;
        c.radius = radius;
        c.logoSize = logoSize;
        c.duration = duration;
        c.names = names;
        c.clock = clock;
        c.date = date;
        c.status = status;
        c.splash = splash;
        c.onBoot = onBoot;
        c.onFirst = onFirst;
        c.theme = theme;
        c.foreground = foreground;
        c.background = background;
        c.splashColor = splashColor;
        c.logo = logo;
        c.wallpaper = wallpaper;
        for (App app : apps) c.apps.add(new App(app.id, app.alias, app.visible));
        for (Start start : starts) c.starts.add(new Start(start.id, start.delay, start.enabled));
        return c;
    }

    public App app(String id) {
        for (App app : apps) if (app.id.equals(id)) return app;
        return null;
    }

    public Start start(String id) {
        for (Start item : starts) if (item.id.equals(id)) return item;
        return null;
    }

    public java.util.Set<String> kioskPackages(String launcher) {
        java.util.Set<String> packages = new java.util.LinkedHashSet<>();
        packages.add(launcher);
        for (App app : apps) if (app.visible) packages.add(app.id);
        for (Start start : starts) if (start.enabled) packages.add(start.id);
        return packages;
    }

    public boolean allowed(String id) {
        App app = app(id);
        Start start = start(id);
        return (app != null && app.visible) || (start != null && start.enabled);
    }
}
