package pl.launchly;

import android.app.Application;
import android.os.*;
import android.util.Log;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import java.util.*;
import java.util.concurrent.*;
import pl.launchly.configuration.ConfigurationManager;
import pl.launchly.models.*;
import pl.launchly.receivers.*;
import pl.launchly.repositories.ApplicationRepository;
import pl.launchly.security.SecurityManager;
import pl.launchly.services.*;

public final class Launchly extends Application {
    public final ExecutorService io = Executors.newSingleThreadExecutor();
    public ConfigurationManager config;
    public ApplicationRepository repository;
    public SecurityManager security;
    public KioskManager kiosk;
    public AutoStartManager auto;
    public ApplicationLauncher launcher;
    public boolean ready, scanned, reboot, showedSplash;
    private final Set<Runnable> listeners = new HashSet<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable scan = () -> io.execute(this::scan);

    @Override public void onCreate() {
        super.onCreate();
        config = new ConfigurationManager(this, io, () -> main.post(() ->
                Toast.makeText(this, R.string.config_error, Toast.LENGTH_LONG).show()));
        repository = new ApplicationRepository(this);
        security = new SecurityManager(this);
        kiosk = new KioskManager(this);
        auto = new AutoStartManager(this);
        launcher = new ApplicationLauncher(this);
        io.execute(() -> {
            Config initial = config.load();
            security.initialized();
            main.post(() -> {
                config.current = initial;
                ready = true;
                notifyViews();
            });
        });
        ContextCompat.registerReceiver(this, new PackageChangeReceiver(() -> {
            repository.clearIcons();
            refresh();
        }), PackageChangeReceiver.filter(), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    public void refresh() {
        main.removeCallbacks(scan);
        main.postDelayed(scan, scanned ? 180 : 0);
    }

    private void scan() {
        try {
            Map<String, InstalledApp> apps = repository.scan();
            main.post(() -> {
                repository.installed = apps;
                scanned = true;
                notifyViews();
            });
        } catch (RuntimeException e) {
            Log.e("Launchly", "Scan failed", e);
            main.post(() -> {
                scanned = true;
                notifyViews();
            });
        }
    }

    public void observe(Runnable listener) { listeners.add(listener); }
    public void remove(Runnable listener) { listeners.remove(listener); }

    private void notifyViews() {
        for (Runnable listener : new ArrayList<>(listeners)) listener.run();
    }

    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_UI_HIDDEN) repository.clearIcons();
    }
}
