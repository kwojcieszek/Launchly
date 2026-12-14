package pl.launchly.models;

import android.content.ComponentName;

public final class InstalledApp {
    public final String id, name, version;
    public final ComponentName component;

    public InstalledApp(String id, String name, String version, ComponentName component) {
        this.id = id;
        this.name = name;
        this.version = version;
        this.component = component;
    }

    public String label(Config config) {
        Config.App app = config.app(id);
        return app == null || app.alias.isEmpty() ? name : app.alias;
    }
}
