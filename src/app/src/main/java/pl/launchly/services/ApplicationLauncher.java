package pl.launchly.services;

import android.app.ActivityOptions;
import android.content.*;
import android.util.Log;
import android.widget.Toast;
import pl.launchly.*;
import pl.launchly.models.InstalledApp;

public final class ApplicationLauncher {
    private final Launchly app;

    public ApplicationLauncher(Launchly app) {
        this.app = app;
    }

    public void launch(String id) {
        InstalledApp target = app.repository.installed.get(id);
        if (!app.config.current.allowed(id)) return;
        try {
            if (target == null || target.component == null) throw new ActivityNotFoundException();
            Intent intent = Intent.makeMainActivity(target.component)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            ActivityOptions options = ActivityOptions.makeBasic();
            if (app.kiosk.enabled()) options.setLockTaskEnabled(true);
            app.startActivity(intent, options.toBundle());
            Log.i("Launchly", "Start requested: " + id);
        } catch (RuntimeException e) {
            Log.w("Launchly", "Unable to launch: " + id, e);
            Toast.makeText(app, pl.launchly.utils.Languages.wrap(app).getString(R.string.missing, id), Toast.LENGTH_LONG).show();
            app.refresh();
        }
    }
}
