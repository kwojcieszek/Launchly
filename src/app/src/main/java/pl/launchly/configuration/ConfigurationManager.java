package pl.launchly.configuration;

import android.content.Context;
import android.net.Uri;
import android.util.AtomicFile;
import android.util.Log;
import java.io.*;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import pl.launchly.models.Config;
import pl.launchly.services.LogoManager;
import pl.launchly.utils.Files;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class ConfigurationManager {
    private final ConfigCodec codec = new ConfigCodec();
    private final AtomicFile file;
    private final Context context;
    private final Executor io;
    public final LogoManager images;
    private final Runnable error;
    // Only the main thread edits current. The worker receives detached snapshots.
    public Config current = new Config();

    public ConfigurationManager(Context context, Executor io, Runnable error) {
        this.context = context;
        this.io = io;
        this.error = error;
        images = new LogoManager(context);
        file = new AtomicFile(new File(context.getFilesDir(), "config.json"));
    }

    public boolean exists() { return file.getBaseFile().exists(); }

    public Config load() {
        try {
            if (file.getBaseFile().exists()) {
                Config config = codec.decode(new String(Files.read(file.openRead(), 3000000), UTF_8), null);
                images.prune(config.logo, config.wallpaper);
                return config;
            }
        } catch (Exception e) {
            Log.e("Launchly", "Cannot read configuration", e);
            error.run();
        }
        return new Config();
    }

    public void save() {
        Config snapshot = current.copy();
        io.execute(() -> {
            try {
                persist(snapshot);
            } catch (Exception e) {
                Log.e("Launchly", "Write failed", e);
                error.run();
            }
        });
    }

    private void persist(Config snapshot) throws Exception {
        Files.write(file, codec.encode(snapshot, null).getBytes(UTF_8));
    }

    public Config readDocument(Uri uri) throws Exception {
        byte[] data = Files.read(context.getContentResolver().openInputStream(uri), 15000000);
        return codec.decode(new String(data, UTF_8), images);
    }

    public void writeDocument(Uri uri, Config snapshot) throws Exception {
        byte[] data = codec.encode(snapshot, images).getBytes(UTF_8);
        try (OutputStream out = context.getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) throw new IOException("No output");
            out.write(data);
        }
    }

    public void replace(Config next, Consumer<Boolean> result) {
        io.execute(() -> {
            try {
                persist(next);
                images.prune(next.logo, next.wallpaper);
                context.getMainExecutor().execute(() -> {
                    current = next;
                    result.accept(true);
                });
            } catch (Exception e) {
                Log.e("Launchly", "Replacement failed", e);
                context.getMainExecutor().execute(() -> result.accept(false));
            }
        });
    }
}
