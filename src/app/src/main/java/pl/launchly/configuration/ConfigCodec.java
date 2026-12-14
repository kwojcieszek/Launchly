package pl.launchly.configuration;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.StringReader;
import java.io.IOException;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import pl.launchly.models.Config;
import pl.launchly.models.HomeTemplate;

/** Local files refer to immutable private images. Portable files carry their content. */
public final class ConfigCodec {
    public interface Images {
        byte[] read(String key) throws Exception;
        String store(byte[] bytes, boolean logo) throws Exception;
    }

    private static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();
    private static final int MAX_ENTRIES = 2000;

    public String encode(Config c, Images images) throws Exception {
        JsonObject root = JSON.toJsonTree(c).getAsJsonObject();
        root.addProperty("version", Config.VERSION);
        if (images != null) {
            for (String name : new String[]{"logo", "wallpaper"}) {
                String key = root.get(name).getAsString();
                if (!key.isEmpty()) root.addProperty(name, Base64.getEncoder().encodeToString(images.read(key)));
            }
        }
        return JSON.toJson(root);
    }

    public Config decode(String source, Images images) throws Exception {
        // Bound tree size before allocating it, and reject ambiguous duplicate keys.
        try (JsonReader reader = JSON.newJsonReader(new StringReader(source))) {
            inspect(reader, 0, new int[]{50000});
            require(reader.peek() == JsonToken.END_DOCUMENT);
        }
        JsonObject o = JSON.fromJson(source, JsonObject.class);
        require(o != null && o.has("version"));
        int version = number(o, "version", 0, 1, Config.VERSION);
        Config c = new Config();
        if (version >= 2) c.template = HomeTemplate.fromKey(string(o, "template", c.template)).key;
        c.icon = number(o, "icon", c.icon, 32, 128);
        c.columns = number(o, "columns", c.columns, 1, 12);
        c.spacing = number(o, "spacing", c.spacing, 0, 48);
        c.textSize = number(o, "textSize", c.textSize, 10, 32);
        c.radius = number(o, "radius", c.radius, 0, 48);
        c.logoSize = number(o, "logoSize", c.logoSize, 32, 320);
        c.duration = number(o, "duration", c.duration, 100, 15000);
        c.names = bool(o, "names", c.names);
        c.clock = bool(o, "clock", c.clock);
        c.date = bool(o, "date", c.date);
        c.status = bool(o, "status", c.status);
        c.splash = bool(o, "splash", c.splash);
        c.onBoot = bool(o, "onBoot", c.onBoot);
        c.onFirst = bool(o, "onFirst", c.onFirst);
        c.theme = string(o, "theme", c.theme);
        require(java.util.Arrays.asList("system", "light", "dark").contains(c.theme));
        c.foreground = color(o, "foreground", "");
        c.background = color(o, "background", "");
        c.splashColor = color(o, "splashColor", c.splashColor);
        for (JsonElement element : array(o, "apps")) {
            JsonObject row = element.getAsJsonObject();
            String id = packageName(row);
            String alias = string(row, "alias", "").trim();
            require(c.app(id) == null && alias.length() <= 80 && !alias.matches("(?s).*\\p{Cntrl}.*"));
            boolean visible = bool(row, "visible", false);
            boolean dock = version >= 2 && bool(row, "dock", false);
            require(!dock || visible);
            c.apps.add(new Config.App(id, alias, visible, dock));
        }
        for (JsonElement element : array(o, "starts")) {
            JsonObject row = element.getAsJsonObject();
            String id = packageName(row);
            require(c.start(id) == null);
            c.starts.add(new Config.Start(id, number(row, "delay", 0, 0, 3600000),
                    bool(row, "enabled", false)));
        }
        c.logo = image(string(o, "logo", ""), true, images);
        c.wallpaper = image(string(o, "wallpaper", ""), false, images);
        return c;
    }

    private static void inspect(JsonReader reader, int depth, int[] budget) throws IOException {
        require(depth <= 6 && --budget[0] >= 0);
        switch (reader.peek()) {
            case BEGIN_OBJECT:
                reader.beginObject();
                Set<String> names = new HashSet<>();
                while (reader.hasNext()) {
                    String name = reader.nextName();
                    require(name.length() <= 128 && names.size() < 64 && names.add(name));
                    inspect(reader, depth + 1, budget);
                }
                reader.endObject();
                break;
            case BEGIN_ARRAY:
                reader.beginArray();
                int count = 0;
                while (reader.hasNext()) {
                    require(++count <= MAX_ENTRIES);
                    inspect(reader, depth + 1, budget);
                }
                reader.endArray();
                break;
            default:
                reader.skipValue();
        }
    }

    private static String image(String value, boolean logo, Images images) throws Exception {
        if (value.isEmpty()) return "";
        if (images != null) return images.store(Base64.getDecoder().decode(value), logo);
        require(value.matches("[0-9a-f]{64}"));
        return value;
    }

    private static JsonArray array(JsonObject o, String key) {
        JsonArray rows = o.has(key) ? o.getAsJsonArray(key) : new JsonArray();
        require(rows.size() <= MAX_ENTRIES);
        return rows;
    }

    private static String packageName(JsonObject row) {
        String id = string(row, "id", "");
        require(id.length() <= 255 && !id.equals("pl.launchly")
                && id.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)*"));
        return id;
    }

    private static String color(JsonObject o, String key, String fallback) {
        String value = string(o, key, fallback);
        require((fallback.isEmpty() && value.isEmpty()) || value.matches("#[0-9A-Fa-f]{6}"));
        return value;
    }

    private static String string(JsonObject o, String key, String fallback) {
        if (!o.has(key)) return fallback;
        JsonPrimitive p = o.getAsJsonPrimitive(key);
        require(p.isString());
        return p.getAsString();
    }

    private static boolean bool(JsonObject o, String key, boolean fallback) {
        if (!o.has(key)) return fallback;
        JsonPrimitive p = o.getAsJsonPrimitive(key);
        require(p.isBoolean());
        return p.getAsBoolean();
    }

    private static int number(JsonObject o, String key, int fallback, int min, int max) {
        if (!o.has(key)) return fallback;
        JsonPrimitive p = o.getAsJsonPrimitive(key);
        require(p.isNumber());
        int n = p.getAsBigDecimal().intValueExact();
        require(n >= min && n <= max);
        return n;
    }

    private static void require(boolean valid) {
        if (!valid) throw new IllegalArgumentException("Invalid configuration");
    }
}
