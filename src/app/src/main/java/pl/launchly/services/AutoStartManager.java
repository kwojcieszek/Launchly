package pl.launchly.services;

import android.os.*;
import java.util.*;
import pl.launchly.Launchly;
import pl.launchly.models.Config;

public final class AutoStartManager {
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Launchly app;
    private Queue<Config.Start> queue = new ArrayDeque<>();
    private final StartPolicy policy = new StartPolicy();
    private boolean visible, scheduled;
    private long due;
    public boolean testRequested;

    public AutoStartManager(Launchly app) {
        this.app = app;
    }

    public void home(boolean fresh) {
        visible = true;
        Config config = app.config.current;
        boolean automatic = policy.consume(config, app.reboot, fresh);
        if (automatic || testRequested) {
            cancel();
            queue = StartPolicy.sequence(config);
            due = 0;
            testRequested = false;
        }
        schedule();
    }

    public void pause() {
        visible = false;
    }

    public void cancel() {
        timer.removeCallbacksAndMessages(null);
        scheduled = false;
        queue.clear();
    }

    private void schedule() {
        if (scheduled || queue.isEmpty()) return;
        if (due == 0) due = SystemClock.uptimeMillis() + queue.element().delay;
        scheduled = true;
        timer.postAtTime(() -> {
            scheduled = false;
            if (!visible && !app.kiosk.owner()) return;
            Config.Start next = queue.remove();
            due = 0;
            app.launcher.launch(next.id);
            // Give the system time to dispatch onPause even when the next delay is zero.
            if (!queue.isEmpty()) {
                due = SystemClock.uptimeMillis() + Math.max(250, queue.element().delay);
                schedule();
            }
        }, due);
    }
}
